"""OMERTA ROOTFORGE BACKEND — persistence layer (SQLite + JSON catalogs)."""
from __future__ import annotations

import json
import sqlite3
from contextlib import contextmanager
from pathlib import Path
from typing import Iterator, List, Optional

from app.config import DATA_DIR, DB_PATH
from app.models import FirmwareFile, FlashJob, GuideItem, ModItem


def init_db() -> None:
    with _connect() as conn:
        conn.execute(
            """
            CREATE TABLE IF NOT EXISTS firmware (
                id TEXT PRIMARY KEY,
                file_name TEXT NOT NULL,
                file_size TEXT NOT NULL,
                md5_hash TEXT NOT NULL,
                device_model TEXT,
                android_version TEXT,
                region TEXT,
                source_url TEXT,
                is_matched_to_device INTEGER NOT NULL DEFAULT 0,
                stored_path TEXT NOT NULL
            )
            """
        )
        conn.execute(
            """
            CREATE TABLE IF NOT EXISTS flash_jobs (
                id TEXT PRIMARY KEY,
                request_json TEXT NOT NULL,
                status TEXT NOT NULL,
                created_at TEXT NOT NULL,
                updated_at TEXT NOT NULL,
                exit_code INTEGER,
                log_path TEXT NOT NULL
            )
            """
        )
        conn.commit()


@contextmanager
def _connect() -> Iterator[sqlite3.Connection]:
    conn = sqlite3.connect(DB_PATH)
    conn.row_factory = sqlite3.Row
    try:
        yield conn
    finally:
        conn.close()


# ---------------------------------------------------------------------------
# Firmware catalog (real CRUD, real files on disk)
# ---------------------------------------------------------------------------

def insert_firmware(fw: FirmwareFile) -> None:
    with _connect() as conn:
        conn.execute(
            """INSERT INTO firmware
               (id, file_name, file_size, md5_hash, device_model, android_version,
                region, source_url, is_matched_to_device, stored_path)
               VALUES (?,?,?,?,?,?,?,?,?,?)""",
            (
                fw.id, fw.file_name, fw.file_size, fw.md5_hash, fw.device_model,
                fw.android_version, fw.region, fw.source_url,
                int(fw.is_matched_to_device), fw.stored_path,
            ),
        )
        conn.commit()


def list_firmware() -> List[FirmwareFile]:
    with _connect() as conn:
        rows = conn.execute("SELECT * FROM firmware ORDER BY rowid DESC").fetchall()
    return [_row_to_firmware(r) for r in rows]


def get_firmware(fw_id: str) -> Optional[FirmwareFile]:
    with _connect() as conn:
        row = conn.execute("SELECT * FROM firmware WHERE id = ?", (fw_id,)).fetchone()
    return _row_to_firmware(row) if row else None


def delete_firmware(fw_id: str) -> bool:
    with _connect() as conn:
        cur = conn.execute("DELETE FROM firmware WHERE id = ?", (fw_id,))
        conn.commit()
        return cur.rowcount > 0


def _row_to_firmware(row: sqlite3.Row) -> FirmwareFile:
    return FirmwareFile(
        id=row["id"], file_name=row["file_name"], file_size=row["file_size"],
        md5_hash=row["md5_hash"], device_model=row["device_model"],
        android_version=row["android_version"], region=row["region"],
        source_url=row["source_url"], is_matched_to_device=bool(row["is_matched_to_device"]),
        stored_path=row["stored_path"],
    )


# ---------------------------------------------------------------------------
# Flash jobs
# ---------------------------------------------------------------------------

def insert_job(job: FlashJob, log_path: str) -> None:
    with _connect() as conn:
        conn.execute(
            """INSERT INTO flash_jobs (id, request_json, status, created_at, updated_at, exit_code, log_path)
               VALUES (?,?,?,?,?,?,?)""",
            (job.id, job.request.model_dump_json(), job.status.value, job.created_at,
             job.updated_at, job.exit_code, log_path),
        )
        conn.commit()


def update_job_status(job_id: str, status: str, updated_at: str, exit_code: Optional[int] = None) -> None:
    with _connect() as conn:
        conn.execute(
            "UPDATE flash_jobs SET status = ?, updated_at = ?, exit_code = ? WHERE id = ?",
            (status, updated_at, exit_code, job_id),
        )
        conn.commit()


def get_job_row(job_id: str) -> Optional[sqlite3.Row]:
    with _connect() as conn:
        return conn.execute("SELECT * FROM flash_jobs WHERE id = ?", (job_id,)).fetchone()


def list_job_rows() -> List[sqlite3.Row]:
    with _connect() as conn:
        return conn.execute("SELECT * FROM flash_jobs ORDER BY rowid DESC").fetchall()


# ---------------------------------------------------------------------------
# Guides & Mods — JSON catalogs, editable on the backend without an app rebuild
# ---------------------------------------------------------------------------

def _json_path(name: str) -> Path:
    return DATA_DIR / name


def load_guides() -> List[GuideItem]:
    path = _json_path("guides.json")
    if not path.exists():
        return []
    return [GuideItem(**g) for g in json.loads(path.read_text())]


def save_guides(guides: List[GuideItem]) -> None:
    _json_path("guides.json").write_text(
        json.dumps([g.model_dump() for g in guides], indent=2)
    )


def load_mods() -> List[ModItem]:
    path = _json_path("mods.json")
    if not path.exists():
        return []
    return [ModItem(**m) for m in json.loads(path.read_text())]


def save_mods(mods: List[ModItem]) -> None:
    _json_path("mods.json").write_text(
        json.dumps([m.model_dump() for m in mods], indent=2)
    )


def load_flash_tools() -> list:
    path = _json_path("flash_tools.json")
    if not path.exists():
        return []
    return json.loads(path.read_text())


def load_flash_slots() -> dict:
    path = _json_path("flash_slots.json")
    if not path.exists():
        return {}
    return json.loads(path.read_text())
