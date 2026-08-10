# OMERTA ROOTFORGE
**Silence Is The Only Unbreakable Code**

A full rebuild of an uploaded APK/AAB (`com.rork.rootforge`, "RootForge" — an
AI-app-builder/Rork-generated Android rooting & flashing toolkit) into a real,
working OMERTA-branded tool with a real backend.

## What was wrong with the original

The original app was almost entirely a UI shell with no real backend:

| Screen | Original | Now |
|---|---|---|
| Root/System Status | 18 `delay()` calls → same canned status every time | Real `adb shell` checks (su, Magisk, SELinux, dm-verity, TWRP, Xposed) |
| Flash | Scripted `delay()` console that always "succeeds" | Real fastboot/heimdall/adb/mtkclient/edl subprocess, live WebSocket console |
| Firmware upload | UI flip, zero file I/O | Real streamed multipart upload, real MD5, real disk storage |
| Firmware matching | — (not implemented) | Real device-model lookup against uploaded catalog |
| USB detection | Real UsbManager code **mixed with 3 hardcoded fake devices** | Real only — fakes removed |
| Guides/Mods | Real, good content — but permanently compiled into the APK | Same content, now served from an editable backend catalog |
| Backend | 3 dead/ephemeral Rork platform URLs, unused by any code path | A real FastAPI backend you own and run |
| Secret | `EXPO_PUBLIC_RORK_TOOLKIT_SECRET_KEY` hardcoded in cleartext in the APK | No secret in the app; a local token generated at backend boot, paired via Settings |
| Odin / SP Flash / QFIL / MSM | Faked as if scriptable | Honestly reported as desktop-GUI-only, not fakeable headlessly |

## Structure

```
OMERTA-ROOTFORGE/
├── app/               Android app (Kotlin + Jetpack Compose), package com.omerta.rootforge
├── backend/            OMERTA ROOTFORGE BACKEND (FastAPI) — real adb/fastboot/mtkclient/edl
├── docs/TERMUX_BUILD.md   Build & signing instructions for Termux
├── gradlew, gradle/    Working Gradle wrapper (pre-fetched, matches the Termux pipeline pattern)
```

## Quick start

1. **Backend** (Termux or any Linux/macOS host on your network):
   ```bash
   cd backend
   pip install -r requirements.txt
   python3 -m app.main
   ```
   Copy the printed API token (also saved to `backend/storage/api_token.txt`).

2. **App**: build per `docs/TERMUX_BUILD.md`, install it, open **Settings**, enter
   the backend URL and token.

3. Connect a device over USB with debugging enabled — Dashboard, Flash, Firmware,
   Guides, Mods, and OTG all now reflect real device state.

## What's real vs. what's honestly limited

- **Real**: device enumeration, root/status checks, fastboot/heimdall/adb/mtkclient/edl
  flashing with live console, firmware upload/matching, USB Host API device detection.
- **Honestly limited, not faked**: Odin, SP Flash Tool, QFIL, and MSM DownloadTool are
  vendor GUI-only tools with no real headless CLI — the backend reports these as
  unavailable for automated jobs and points to the in-app Guides for the manual
  procedure, rather than pretending to script them.
- **Not yet built out**: guide/mod editing UI in-app (the backend CRUD endpoints exist;
  only read is wired into the app), push notifications for job completion, and a
  signed release keystore (you generate your own per `docs/TERMUX_BUILD.md` — a
  shared one can't ship in this repo for obvious reasons).

## Security notes

- The backend binds `0.0.0.0` by default for LAN convenience — if you expose it beyond
  a trusted local network, put TLS in front of it and set `usesCleartextTraffic=false`
  in the manifest.
- The API token is generated locally per-install; nothing sensitive is compiled into
  the APK. Rotate it by deleting `backend/storage/api_token.txt` and restarting.
