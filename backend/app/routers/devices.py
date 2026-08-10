from fastapi import APIRouter, Depends

from app import device_tools
from app.auth import require_token
from app.config import ADB_BIN, EDL_BIN, FASTBOOT_BIN, HEIMDALL_BIN, MTKCLIENT_BIN
from app.device_tools import binary_available
from app.models import DeviceListResponse, RootCheckResult

router = APIRouter(prefix="/api/devices", tags=["devices"], dependencies=[Depends(require_token)])


@router.get("", response_model=DeviceListResponse)
async def list_devices() -> DeviceListResponse:
    """Real, live enumeration — adb + fastboot devices, plus EDL/MTK USB presence."""
    adb, fastboot, edl, mtk = await _gather_all()
    return DeviceListResponse(
        devices=adb + fastboot + edl + mtk,
        adb_available=binary_available(ADB_BIN),
        fastboot_available=binary_available(FASTBOOT_BIN),
        mtkclient_available=binary_available(MTKCLIENT_BIN),
        edl_available=binary_available(EDL_BIN),
        heimdall_available=binary_available(HEIMDALL_BIN),
    )


async def _gather_all():
    import asyncio

    adb, fastboot, edl, mtk = await asyncio.gather(
        device_tools.adb_devices(),
        device_tools.fastboot_devices(),
        device_tools.edl_devices(),
        device_tools.mtk_devices(),
    )
    return adb, fastboot, edl, mtk


@router.post("/{serial}/root-check", response_model=RootCheckResult)
async def root_check(serial: str) -> RootCheckResult:
    """Runs real adb shell commands against the connected device — no fabricated status."""
    result = await device_tools.run_root_check(serial)
    return RootCheckResult(serial=serial, **result)


@router.post("/{serial}/reboot/{target}")
async def reboot_device(serial: str, target: str):
    """target: 'system' | 'bootloader' | 'recovery' | 'edl'"""
    valid = {"system", "bootloader", "recovery", "edl"}
    if target not in valid:
        return {"error": f"target must be one of {sorted(valid)}"}
    args = [ADB_BIN, "-s", serial, "reboot"]
    if target != "system":
        args.append(target)
    result = await device_tools.run_command(args)
    return {"exit_code": result.exit_code, "stdout": result.stdout, "stderr": result.stderr}
