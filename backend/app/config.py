"""
OMERTA ROOTFORGE BACKEND — Configuration
Silence Is The Only Unbreakable Code

All values come from environment variables (.env). Nothing sensitive is
hardcoded. See .env.example for the full list of options.
"""
import os
from pathlib import Path

from dotenv import load_dotenv

load_dotenv()

BASE_DIR = Path(__file__).resolve().parent.parent
DATA_DIR = BASE_DIR / "data"
STORAGE_DIR = Path(os.getenv("OMERTA_STORAGE_DIR", str(BASE_DIR / "storage")))
FIRMWARE_DIR = STORAGE_DIR / "firmware"
JOBS_DIR = STORAGE_DIR / "jobs"
DB_PATH = STORAGE_DIR / "rootforge.db"

for d in (STORAGE_DIR, FIRMWARE_DIR, JOBS_DIR, DATA_DIR):
    d.mkdir(parents=True, exist_ok=True)

# Network
HOST = os.getenv("OMERTA_HOST", "0.0.0.0")
PORT = int(os.getenv("OMERTA_PORT", "8642"))

# Auth — a real token the app must send, generated locally, never shipped in the APK.
# Set OMERTA_API_TOKEN in .env. If unset, a random one is generated on first boot
# and printed to the console / written to storage/api_token.txt so you can copy it
# into the app's Settings > Backend Connection screen.
API_TOKEN_FILE = STORAGE_DIR / "api_token.txt"


def get_or_create_api_token() -> str:
    env_token = os.getenv("OMERTA_API_TOKEN")
    if env_token:
        return env_token
    if API_TOKEN_FILE.exists():
        return API_TOKEN_FILE.read_text().strip()
    import secrets

    token = "omerta_" + secrets.token_urlsafe(32)
    API_TOKEN_FILE.write_text(token)
    return token


API_TOKEN = get_or_create_api_token()

# Tool binaries — resolved via `which` at call time by device_tools.py, these are
# just the expected command names as installed in Termux (pkg install android-tools,
# pip install mtkclient, https://github.com/bkerler/edl for edl).
ADB_BIN = os.getenv("OMERTA_ADB_BIN", "adb")
FASTBOOT_BIN = os.getenv("OMERTA_FASTBOOT_BIN", "fastboot")
MTKCLIENT_BIN = os.getenv("OMERTA_MTKCLIENT_BIN", "mtk")
EDL_BIN = os.getenv("OMERTA_EDL_BIN", "edl")
HEIMDALL_BIN = os.getenv("OMERTA_HEIMDALL_BIN", "heimdall")

COMMAND_TIMEOUT_SECONDS = int(os.getenv("OMERTA_COMMAND_TIMEOUT", "600"))
