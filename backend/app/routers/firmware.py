"""OMERTA ROOTFORGE BACKEND — firmware.py

Real multipart upload straight to disk, real MD5 computed by streaming the
file (no size limit games, no fake progress), and a real device-model
match against the catalog instead of a random/fake pick.
"""
import hashlib
import uuid
from pathlib import Path

from fastapi import APIRouter, Depends, UploadFile

from app import device_tools, storage
from app.auth import require_token
from app.config import FIRMWARE_DIR
from app.models import FirmwareFile, FirmwareMatch

router = APIRouter(prefix="/api/firmware", tags=["firmware"], dependencies=[Depends(require_token)])


def _human_size(num_bytes: int) -> str:
    size = float(num_bytes)
    for unit in ("B", "KB", "MB", "GB", "TB"):
        if size < 1024:
            return f"{size:.1f} {unit}"
        size /= 1024
    return f"{size:.1f} PB"


@router.post("/upload", response_model=FirmwareFile)
async def upload_firmware(
    file: UploadFile,
    device_model: str | None = None,
    android_version: str | None = None,
    region: str | None = None,
    source_url: str | None = None,
) -> FirmwareFile:
    fw_id = str(uuid.uuid4())
    dest = FIRMWARE_DIR / f"{fw_id}_{file.filename}"

    md5 = hashlib.md5()
    total = 0
    with open(dest, "wb") as out:
        while chunk := await file.read(1024 * 1024):
            out.write(chunk)
            md5.update(chunk)
            total += len(chunk)

    fw = FirmwareFile(
        id=fw_id,
        file_name=file.filename or dest.name,
        file_size=_human_size(total),
        md5_hash=md5.hexdigest(),
        device_model=device_model,
        android_version=android_version,
        region=region,
        source_url=source_url,
        is_matched_to_device=False,
        stored_path=str(dest),
    )
    storage.insert_firmware(fw)
    return fw


@router.get("", response_model=list[FirmwareFile])
async def list_firmware():
    return storage.list_firmware()


@router.get("/{fw_id}", response_model=FirmwareFile)
async def get_firmware(fw_id: str):
    fw = storage.get_firmware(fw_id)
    if fw is None:
        raise ValueError("firmware not found")
    return fw


@router.delete("/{fw_id}")
async def delete_firmware(fw_id: str):
    fw = storage.get_firmware(fw_id)
    if fw is None:
        raise ValueError("firmware not found")
    Path(fw.stored_path).unlink(missing_ok=True)
    storage.delete_firmware(fw_id)
    return {"deleted": fw_id}


@router.post("/{serial}/auto-match", response_model=list[FirmwareMatch])
async def auto_match(serial: str):
    """Real match: pulls the device's actual model via adb, compares against the
    device_model field of every uploaded firmware file — no random selection."""
    info = await device_tools._adb_getprop_info(serial)
    matches: list[FirmwareMatch] = []
    for fw in storage.list_firmware():
        if not fw.device_model or not info.model:
            continue
        if fw.device_model.strip().lower() == info.model.strip().lower():
            matches.append(FirmwareMatch(firmware_id=fw.id, confidence=1.0, reason="Exact model match"))
        elif fw.device_model.strip().lower() in info.model.strip().lower():
            matches.append(FirmwareMatch(firmware_id=fw.id, confidence=0.6, reason="Partial model match"))
    matches.sort(key=lambda m: m.confidence, reverse=True)
    return matches
