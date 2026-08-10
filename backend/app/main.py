"""
OMERTA ROOTFORGE BACKEND
Silence Is The Only Unbreakable Code

Real device backend for OMERTA ROOTFORGE: adb/fastboot/mtkclient/edl/heimdall
execution, live console streaming, firmware storage + matching, and an
editable guides/mods content catalog. Designed to run in Termux alongside
the other OMERTA FLASHFORGE-lineage tools.
"""
import logging
from contextlib import asynccontextmanager

from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware

from app.config import API_TOKEN, HOST, PORT
from app.routers import content, devices, firmware, flash
from app.storage import init_db

logging.basicConfig(level=logging.INFO, format="%(asctime)s [%(levelname)s] %(message)s")
log = logging.getLogger("omerta.rootforge")


@asynccontextmanager
async def lifespan(_: FastAPI):
    init_db()
    log.info("OMERTA ROOTFORGE BACKEND starting on %s:%s", HOST, PORT)
    log.info("API token (paste into app Settings > Backend Connection): %s", API_TOKEN)
    yield


app = FastAPI(
    title="OMERTA ROOTFORGE BACKEND",
    version="1.0.0",
    description="Real device backend for OMERTA ROOTFORGE — Silence Is The Only Unbreakable Code",
    lifespan=lifespan,
)

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],  # local/LAN tool; tighten if you expose it beyond your own network
    allow_methods=["*"],
    allow_headers=["*"],
)

app.include_router(devices.router)
app.include_router(flash.router)
app.include_router(firmware.router)
app.include_router(content.router)


@app.get("/health")
async def health():
    return {"status": "ok", "service": "omerta-rootforge-backend", "version": "1.0.0"}


def run() -> None:
    import uvicorn

    uvicorn.run("app.main:app", host=HOST, port=PORT, reload=False)


if __name__ == "__main__":
    run()
