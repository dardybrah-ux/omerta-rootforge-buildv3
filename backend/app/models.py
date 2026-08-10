"""OMERTA ROOTFORGE BACKEND — API data models."""
from __future__ import annotations

from enum import Enum
from typing import List, Optional

from pydantic import BaseModel, Field


# ---------------------------------------------------------------------------
# Devices
# ---------------------------------------------------------------------------

class DeviceMode(str, Enum):
    ADB = "adb"
    FASTBOOT = "fastboot"
    EDL = "edl"
    MTK_BROM = "mtk_brom"
    MTK_PRELOADER = "mtk_preloader"
    UNKNOWN = "unknown"


class DeviceInfo(BaseModel):
    serial: str
    mode: DeviceMode
    manufacturer: Optional[str] = None
    model: Optional[str] = None
    device_codename: Optional[str] = None
    android_version: Optional[str] = None
    api_level: Optional[int] = None
    build_number: Optional[str] = None
    bootloader: Optional[str] = None
    bootloader_unlocked: Optional[bool] = None
    kernel_version: Optional[str] = None
    cpu_architecture: Optional[str] = None
    battery_level: Optional[int] = None
    raw: Optional[str] = None  # raw tool output this was parsed from


class DeviceListResponse(BaseModel):
    devices: List[DeviceInfo]
    adb_available: bool
    fastboot_available: bool
    mtkclient_available: bool
    edl_available: bool
    heimdall_available: bool


# ---------------------------------------------------------------------------
# Root / system status check (real, device-executed)
# ---------------------------------------------------------------------------

class RootCheckResult(BaseModel):
    serial: str
    is_rooted: bool
    root_method: Optional[str] = None  # "magisk", "supersu", "kernelsu", "unknown", None
    magisk_version: Optional[str] = None
    magisk_modules: int = 0
    selinux_status: Optional[str] = None  # from `getenforce`
    dm_verity_disabled: Optional[bool] = None
    has_twrp: Optional[bool] = None
    has_xposed: Optional[bool] = None
    custom_rom_name: Optional[str] = None
    play_integrity_hint: Optional[str] = None  # heuristic only — real verdict needs Play Integrity API
    raw_checks: dict = Field(default_factory=dict)


# ---------------------------------------------------------------------------
# Flash jobs
# ---------------------------------------------------------------------------

class FlashToolType(str, Enum):
    ODIN = "odin"
    HEIMDALL = "heimdall"
    FASTBOOT = "fastboot"
    TWRP = "twrp"
    ADB = "adb"
    SP_FLASH_TOOL = "sp_flash_tool"
    QFIL = "qfil"
    MSM_DOWNLOAD = "msm_download"
    MTKCLIENT = "mtkclient"
    EDL = "edl"


class FlashJobRequest(BaseModel):
    serial: str
    tool: FlashToolType
    slot: str  # e.g. "boot", "recovery", "system", "AP" (partition/slot name)
    firmware_id: Optional[str] = None  # references an uploaded FirmwareFile
    file_path: Optional[str] = None  # or a direct path already on the backend host
    extra_args: List[str] = Field(default_factory=list)


class JobStatus(str, Enum):
    QUEUED = "queued"
    RUNNING = "running"
    SUCCESS = "success"
    FAILED = "failed"
    CANCELLED = "cancelled"


class FlashJob(BaseModel):
    id: str
    request: FlashJobRequest
    status: JobStatus
    created_at: str
    updated_at: str
    exit_code: Optional[int] = None
    log_tail: List[str] = Field(default_factory=list)


# ---------------------------------------------------------------------------
# Firmware catalog
# ---------------------------------------------------------------------------

class FirmwareFile(BaseModel):
    id: str
    file_name: str
    file_size: str
    md5_hash: str
    device_model: Optional[str] = None
    android_version: Optional[str] = None
    region: Optional[str] = None
    source_url: Optional[str] = None
    is_matched_to_device: bool = False
    stored_path: str


class FirmwareMatchRequest(BaseModel):
    serial: str


class FirmwareMatch(BaseModel):
    firmware_id: str
    confidence: float
    reason: str


# ---------------------------------------------------------------------------
# Guides & Mods (content catalogs, now server-driven and editable)
# ---------------------------------------------------------------------------

class GuideStep(BaseModel):
    order: int
    instruction: str
    command: Optional[str] = None
    warning: Optional[str] = None


class GuideItem(BaseModel):
    id: str
    title: str
    manufacturer: str
    category: str
    risk_level: str
    estimated_time: str
    description: str
    steps: List[GuideStep] = Field(default_factory=list)


class ModItem(BaseModel):
    id: str
    title: str
    category: str
    risk_level: str
    description: str
    requires_root: bool
    requires_bootloader_unlock: bool


class FlashTool(BaseModel):
    id: str
    name: str
    description: str
    tool_type: FlashToolType
    icon: str
    supported_devices: str
    is_available: bool = False  # populated live from binary detection


class FlashSlot(BaseModel):
    id: str
    label: str
    partition: str
    description: str
    required: bool = False
