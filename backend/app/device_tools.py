"""
OMERTA ROOTFORGE BACKEND — device_tools.py

Real process execution against real CLI tools. Every function here shells out
to a genuine binary and parses genuine output. Nothing in this module is
simulated — if a tool isn't installed, the corresponding feature reports
"unavailable" instead of faking a result.

Tools expected to be present in the Termux (or Linux/macOS) environment this
runs on:
  - android-tools (adb, fastboot)        pkg install android-tools
  - mtkclient (mtk)                      pip install mtkclient  (or clone+run)
  - edl (bkerler/edl)                    pip install -e . from the edl repo
  - heimdall                             pkg install heimdall / apt install heimdall-flash
"""
from __future__ import annotations

import asyncio
import shutil
import time
from dataclasses import dataclass, field
from typing import AsyncIterator, List, Optional

from app.config import (
    ADB_BIN,
    COMMAND_TIMEOUT_SECONDS,
    EDL_BIN,
    FASTBOOT_BIN,
    HEIMDALL_BIN,
    MTKCLIENT_BIN,
)
from app.models import DeviceInfo, DeviceMode


def binary_available(name: str) -> bool:
    return shutil.which(name) is not None


@dataclass
class CommandResult:
    exit_code: int
    stdout: str
    stderr: str
    duration_seconds: float


async def run_command(args: List[str], timeout: Optional[int] = None) -> CommandResult:
    """Run a real subprocess and capture real output. No fabricated results."""
    start = time.monotonic()
    timeout = timeout or COMMAND_TIMEOUT_SECONDS
    try:
        proc = await asyncio.create_subprocess_exec(
            *args,
            stdout=asyncio.subprocess.PIPE,
            stderr=asyncio.subprocess.PIPE,
        )
        try:
            stdout_b, stderr_b = await asyncio.wait_for(proc.communicate(), timeout=timeout)
        except asyncio.TimeoutError:
            proc.kill()
            await proc.communicate()
            return CommandResult(-1, "", f"Command timed out after {timeout}s", time.monotonic() - start)
        return CommandResult(
            exit_code=proc.returncode if proc.returncode is not None else -1,
            stdout=stdout_b.decode(errors="replace"),
            stderr=stderr_b.decode(errors="replace"),
            duration_seconds=time.monotonic() - start,
        )
    except FileNotFoundError:
        return CommandResult(-1, "", f"Binary not found: {args[0]}", time.monotonic() - start)


async def stream_command(args: List[str]) -> AsyncIterator[str]:
    """Run a real subprocess and yield real stdout/stderr lines as they arrive.
    Used to drive the live console the app displays during a flash job."""
    try:
        proc = await asyncio.create_subprocess_exec(
            *args,
            stdout=asyncio.subprocess.PIPE,
            stderr=asyncio.subprocess.STDOUT,
        )
    except FileNotFoundError:
        yield f"[error] binary not found: {args[0]}"
        yield "[exit] process exited with code 127"
        return

    assert proc.stdout is not None
    while True:
        line = await proc.stdout.readline()
        if not line:
            break
        yield line.decode(errors="replace").rstrip("\n")
    await proc.wait()
    yield f"[exit] process exited with code {proc.returncode}"


# ---------------------------------------------------------------------------
# Device discovery — real adb/fastboot enumeration
# ---------------------------------------------------------------------------

async def adb_devices() -> List[DeviceInfo]:
    if not binary_available(ADB_BIN):
        return []
    result = await run_command([ADB_BIN, "devices", "-l"])
    devices: List[DeviceInfo] = []
    for line in result.stdout.splitlines():
        line = line.strip()
        if not line or line.startswith("List of devices"):
            continue
        parts = line.split()
        if len(parts) < 2:
            continue
        serial, state = parts[0], parts[1]
        if state != "device":
            # unauthorized / offline devices still get listed so the app can prompt the user
            devices.append(DeviceInfo(serial=serial, mode=DeviceMode.ADB, raw=line))
            continue
        info = await _adb_getprop_info(serial)
        info.raw = line
        devices.append(info)
    return devices


async def _adb_shell(serial: str, shell_cmd: str) -> str:
    result = await run_command([ADB_BIN, "-s", serial, "shell", shell_cmd])
    return result.stdout.strip()


async def _adb_getprop_info(serial: str) -> DeviceInfo:
    manufacturer = await _adb_shell(serial, "getprop ro.product.manufacturer")
    model = await _adb_shell(serial, "getprop ro.product.model")
    codename = await _adb_shell(serial, "getprop ro.product.device")
    android_version = await _adb_shell(serial, "getprop ro.build.version.release")
    sdk = await _adb_shell(serial, "getprop ro.build.version.sdk")
    build_number = await _adb_shell(serial, "getprop ro.build.display.id")
    bootloader = await _adb_shell(serial, "getprop ro.bootloader")
    kernel = await _adb_shell(serial, "uname -r")
    abi = await _adb_shell(serial, "getprop ro.product.cpu.abi")
    unlocked_raw = await _adb_shell(serial, "getprop ro.boot.flash.locked")
    battery_raw = await _adb_shell(serial, "dumpsys battery | grep level")

    api_level = int(sdk) if sdk.isdigit() else None
    bootloader_unlocked = (unlocked_raw == "0") if unlocked_raw in ("0", "1") else None
    battery_level = None
    if "level:" in battery_raw:
        try:
            battery_level = int(battery_raw.split("level:")[1].strip())
        except ValueError:
            pass

    return DeviceInfo(
        serial=serial,
        mode=DeviceMode.ADB,
        manufacturer=manufacturer or None,
        model=model or None,
        device_codename=codename or None,
        android_version=android_version or None,
        api_level=api_level,
        build_number=build_number or None,
        bootloader=bootloader or None,
        bootloader_unlocked=bootloader_unlocked,
        kernel_version=kernel or None,
        cpu_architecture=abi or None,
        battery_level=battery_level,
    )


async def fastboot_devices() -> List[DeviceInfo]:
    if not binary_available(FASTBOOT_BIN):
        return []
    result = await run_command([FASTBOOT_BIN, "devices"])
    devices: List[DeviceInfo] = []
    for line in result.stdout.splitlines():
        line = line.strip()
        if not line:
            continue
        parts = line.split()
        serial = parts[0]
        var_result = await run_command([FASTBOOT_BIN, "-s", serial, "getvar", "product"])
        product = None
        for l in (var_result.stdout + var_result.stderr).splitlines():
            if l.startswith("product:"):
                product = l.split("product:", 1)[1].strip()
        unlocked_result = await run_command([FASTBOOT_BIN, "-s", serial, "getvar", "unlocked"])
        unlocked = None
        for l in (unlocked_result.stdout + unlocked_result.stderr).splitlines():
            if l.startswith("unlocked:"):
                val = l.split("unlocked:", 1)[1].strip()
                unlocked = val == "yes"
        devices.append(
            DeviceInfo(
                serial=serial,
                mode=DeviceMode.FASTBOOT,
                model=product,
                bootloader_unlocked=unlocked,
                raw=line,
            )
        )
    return devices


async def edl_devices() -> List[DeviceInfo]:
    """Qualcomm EDL (9008) devices show up as a USB device, not through a `devices`
    subcommand — edl/qdl tools operate against whatever's plugged in. We report
    availability via lsusb VID 05C6 rather than fabricating a device entry."""
    lsusb = shutil.which("lsusb")
    if not lsusb:
        return []
    result = await run_command([lsusb])
    devices = []
    for line in result.stdout.splitlines():
        if "05c6" in line.lower():
            devices.append(DeviceInfo(serial="edl-usb", mode=DeviceMode.EDL, raw=line))
    return devices


async def mtk_devices() -> List[DeviceInfo]:
    """MediaTek BROM/Preloader devices likewise aren't listed by a clean `devices`
    command in mtkclient; report presence via lsusb VID 0E8D."""
    lsusb = shutil.which("lsusb")
    if not lsusb:
        return []
    result = await run_command([lsusb])
    devices = []
    for line in result.stdout.splitlines():
        if "0e8d" in line.lower():
            devices.append(DeviceInfo(serial="mtk-usb", mode=DeviceMode.MTK_BROM, raw=line))
    return devices


# ---------------------------------------------------------------------------
# Root / system status — real on-device checks over adb
# ---------------------------------------------------------------------------

async def run_root_check(serial: str) -> dict:
    raw = {}

    su_check = await run_command([ADB_BIN, "-s", serial, "shell", "su -c id"])
    raw["su_id"] = (su_check.stdout + su_check.stderr).strip()
    is_rooted_su = "uid=0" in su_check.stdout

    magisk_path = await run_command(
        [ADB_BIN, "-s", serial, "shell", "pm path com.topjohnwu.magisk"]
    )
    raw["magisk_pm_path"] = magisk_path.stdout.strip()
    has_magisk_app = "package:" in magisk_path.stdout

    magisk_version = await run_command([ADB_BIN, "-s", serial, "shell", "magisk -v"])
    raw["magisk_version"] = magisk_version.stdout.strip()

    magisk_modules = await run_command(
        [ADB_BIN, "-s", serial, "shell", "ls /data/adb/modules 2>/dev/null | wc -l"]
    )
    raw["magisk_modules"] = magisk_modules.stdout.strip()
    try:
        module_count = int(magisk_modules.stdout.strip() or "0")
    except ValueError:
        module_count = 0

    selinux = await run_command([ADB_BIN, "-s", serial, "shell", "getenforce"])
    raw["selinux"] = selinux.stdout.strip()

    dm_verity = await run_command(
        [ADB_BIN, "-s", serial, "shell", "getprop ro.boot.veritymode"]
    )
    raw["dm_verity_mode"] = dm_verity.stdout.strip()

    twrp_check = await run_command(
        [ADB_BIN, "-s", serial, "shell", "getprop ro.twrp.boot"]
    )
    raw["twrp_boot_prop"] = twrp_check.stdout.strip()

    xposed_check = await run_command(
        [ADB_BIN, "-s", serial, "shell", "pm path de.robv.android.xposed.installer"]
    )
    raw["xposed_pm_path"] = xposed_check.stdout.strip()

    rom_fingerprint = await run_command(
        [ADB_BIN, "-s", serial, "shell", "getprop ro.build.display.id"]
    )
    raw["build_fingerprint"] = rom_fingerprint.stdout.strip()

    tags_check = await run_command([ADB_BIN, "-s", serial, "shell", "getprop ro.build.tags"])
    raw["build_tags"] = tags_check.stdout.strip()
    test_keys = "test-keys" in tags_check.stdout

    is_rooted = is_rooted_su or has_magisk_app

    root_method = None
    if has_magisk_app or "magisk" in magisk_version.stdout.lower():
        root_method = "magisk"
    elif is_rooted_su:
        root_method = "su_binary"

    return {
        "is_rooted": is_rooted,
        "root_method": root_method,
        "magisk_version": magisk_version.stdout.strip() or None,
        "magisk_modules": module_count,
        "selinux_status": selinux.stdout.strip() or None,
        "dm_verity_disabled": (dm_verity.stdout.strip() in ("disabledByPreference", "eio", ""))
        if dm_verity.stdout.strip()
        else None,
        "has_twrp": bool(twrp_check.stdout.strip()),
        "has_xposed": "package:" in xposed_check.stdout,
        "custom_rom_name": None,  # left to firmware/build-fingerprint heuristics in the app UI
        "play_integrity_hint": "likely_fails_hardware_attestation" if test_keys else "unknown",
        "raw_checks": raw,
    }
