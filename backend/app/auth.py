"""OMERTA ROOTFORGE BACKEND — bearer token auth.

Every request from the app (except /health) must carry:
    Authorization: Bearer <token>
The token is generated locally on first boot (see config.py) and is never
shipped inside the APK — the person pairs the app to their own backend by
typing/scanning the token once in Settings > Backend Connection.
"""
from fastapi import Header, HTTPException, status

from app.config import API_TOKEN


async def require_token(authorization: str = Header(default="")) -> None:
    if not authorization.startswith("Bearer "):
        raise HTTPException(status.HTTP_401_UNAUTHORIZED, "Missing bearer token")
    token = authorization.removeprefix("Bearer ").strip()
    if token != API_TOKEN:
        raise HTTPException(status.HTTP_401_UNAUTHORIZED, "Invalid token")
