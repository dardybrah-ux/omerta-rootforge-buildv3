"""
OMERTA ROOTFORGE BACKEND — flash.py

Real flash job execution. A job is a real subprocess invocation of a real
tool (fastboot/adb/heimdall/mtkclient/edl) against a real slot/partition and
a real firmware file already uploaded to this backend. Progress is streamed
to the app over a WebSocket as the real process emits real output — there is
no scripted/animated fallback path.
"""
import asyncio
import uuid
from datetime import datetime, timezone
from pathlib import Path
from typing import Dict, List

from fastapi import APIRouter, Depends, WebSocket, WebSocketDisconnect

from app import device_tools, storage
from app.auth import require_token
from app.config import ADB_BIN, EDL_BIN, FASTBOOT_BIN, HEIMDALL_BIN, JOBS_DIR, MTKCLIENT_BIN
from app.models import FlashJob, FlashJobRequest, FlashToolType, JobStatus, FlashTool

router = APIRouter(prefix="/api/flash", tags=["flash"], dependencies=[Depends(require_token)])

# In-memory registry of active broadcast queues, one per job, so multiple
# WebSocket clients (e.g. app + a debug terminal) can watch the same job live.
_job_subscribers: Dict[str, List[asyncio.Queue]] = {}


def _now() -> str:
    return datetime.now(timezone.utc).isoformat()


def _build_command(req: FlashJobRequest, file_path: str) -> List[str]:
    """Translate the request into the real CLI invocation for the chosen tool."""
    if req.tool == FlashToolType.FASTBOOT:
        return [FASTBOOT_BIN, "-s", req.serial, "flash", req.slot, file_path, *req.extra_args]
    if req.tool == FlashToolType.HEIMDALL:
        return [HEIMDALL_BIN, "flash", f"--{req.slot.upper()}", file_path, *req.extra_args]
    if req.tool == FlashToolType.ADB:
        # e.g. sideload
        return [ADB_BIN, "-s", req.serial, "sideload", file_path, *req.extra_args]
    if req.tool == FlashToolType.MTKCLIENT:
        return [MTKCLIENT_BIN, "w", req.slot, file_path, *req.extra_args]
    if req.tool == FlashToolType.EDL:
        return [EDL_BIN, "w", req.slot, file_path, *req.extra_args]
    if req.tool == FlashToolType.TWRP:
        # TWRP images are booted, not flashed as data, unless flashing to `recovery`
        return [FASTBOOT_BIN, "-s", req.serial, "flash", "recovery", file_path, *req.extra_args]
    # ODIN / SP_FLASH_TOOL / QFIL / MSM_DOWNLOAD require their own desktop GUI tools and
    # cannot be scripted headlessly from Termux — surface that honestly instead of faking it.
    raise ValueError(
        f"{req.tool.value} requires its vendor GUI tool on a desktop and cannot be run "
        f"headlessly from this backend. Use the in-app guide for manual steps instead."
    )


@router.post("/jobs", response_model=FlashJob)
async def create_job(req: FlashJobRequest) -> FlashJob:
    job_id = str(uuid.uuid4())
    now = _now()

    file_path = req.file_path
    if req.firmware_id:
        fw = storage.get_firmware(req.firmware_id)
        if fw is None:
            raise ValueError(f"No firmware with id {req.firmware_id}")
        file_path = fw.stored_path
    if not file_path or not Path(file_path).exists():
        raise ValueError("file_path does not exist on the backend host — upload firmware first")

    job = FlashJob(id=job_id, request=req, status=JobStatus.QUEUED, created_at=now, updated_at=now)
    log_path = str(JOBS_DIR / f"{job_id}.log")
    storage.insert_job(job, log_path)

    asyncio.create_task(_run_job(job_id, req, file_path, log_path))
    return job


async def _run_job(job_id: str, req: FlashJobRequest, file_path: str, log_path: str) -> None:
    storage.update_job_status(job_id, JobStatus.RUNNING.value, _now())
    _broadcast(job_id, f"[job {job_id}] starting {req.tool.value} flash of slot '{req.slot}'")

    try:
        args = _build_command(req, file_path)
    except ValueError as e:
        _broadcast(job_id, f"[error] {e}")
        with open(log_path, "a") as log_f:
            log_f.write(f"[error] {e}\n")
        storage.update_job_status(job_id, JobStatus.FAILED.value, _now(), exit_code=-1)
        _broadcast(job_id, "[done]")
        return

    _broadcast(job_id, f"$ {' '.join(args)}")
    exit_code = -1  # only cleared to a real value by an actual [exit] line — never defaults to success
    with open(log_path, "a") as log_f:
        async for line in device_tools.stream_command(args):
            log_f.write(line + "\n")
            log_f.flush()
            _broadcast(job_id, line)
            if line.startswith("[exit] process exited with code"):
                try:
                    exit_code = int(line.rsplit("code", 1)[1].strip())
                except ValueError:
                    exit_code = -1

    final_status = JobStatus.SUCCESS if exit_code == 0 else JobStatus.FAILED
    storage.update_job_status(job_id, final_status.value, _now(), exit_code=exit_code)
    _broadcast(job_id, "[done]")


def _broadcast(job_id: str, line: str) -> None:
    for q in _job_subscribers.get(job_id, []):
        q.put_nowait(line)


@router.get("/jobs/{job_id}", response_model=FlashJob)
async def get_job(job_id: str) -> FlashJob:
    row = storage.get_job_row(job_id)
    if row is None:
        raise ValueError("job not found")
    log_path = Path(row["log_path"])
    log_tail = log_path.read_text().splitlines()[-50:] if log_path.exists() else []
    return FlashJob(
        id=row["id"],
        request=FlashJobRequest.model_validate_json(row["request_json"]),
        status=JobStatus(row["status"]),
        created_at=row["created_at"],
        updated_at=row["updated_at"],
        exit_code=row["exit_code"],
        log_tail=log_tail,
    )


@router.get("/jobs")
async def list_jobs():
    rows = storage.list_job_rows()
    return [
        {
            "id": r["id"], "status": r["status"], "created_at": r["created_at"],
            "updated_at": r["updated_at"], "exit_code": r["exit_code"],
        }
        for r in rows
    ]


@router.get("/tools")
async def list_tools():
    """Flash tool catalog with live availability (binary detected on this host or not)."""
    from app.config import ADB_BIN, EDL_BIN, FASTBOOT_BIN, HEIMDALL_BIN, MTKCLIENT_BIN

    bin_map = {
        "fastboot": FASTBOOT_BIN, "adb": ADB_BIN, "heimdall": HEIMDALL_BIN,
        "mtkclient": MTKCLIENT_BIN, "edl": EDL_BIN,
    }
    tools = storage.load_flash_tools()
    out = []
    for t in tools:
        bin_name = bin_map.get(t["tool_type"])
        available = device_tools.binary_available(bin_name) if bin_name else False
        out.append(FlashTool(**t, is_available=available))
    return out


@router.get("/slots/{tool_type}")
async def get_slots(tool_type: str):
    slots = storage.load_flash_slots()
    return slots.get(tool_type, [])


@router.websocket("/ws/{job_id}")
async def job_console_ws(websocket: WebSocket, job_id: str):
    """Live console stream for the app's Flash screen — real subprocess output only."""
    await websocket.accept()
    token = websocket.query_params.get("token")
    from app.config import API_TOKEN
    if token != API_TOKEN:
        await websocket.close(code=4401)
        return

    queue: asyncio.Queue = asyncio.Queue()
    _job_subscribers.setdefault(job_id, []).append(queue)
    try:
        # replay existing log tail first so late subscribers see history
        row = storage.get_job_row(job_id)
        if row:
            log_path = Path(row["log_path"])
            if log_path.exists():
                for line in log_path.read_text().splitlines()[-200:]:
                    await websocket.send_text(line)
        while True:
            line = await queue.get()
            await websocket.send_text(line)
            if line == "[done]":
                break
    except WebSocketDisconnect:
        pass
    finally:
        _job_subscribers.get(job_id, []).remove(queue)
