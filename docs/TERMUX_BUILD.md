# Building OMERTA ROOTFORGE in Termux

These steps follow the same pipeline lessons already learned on OMERTA MIRROR and
OMERTA FLASHFORGE (Gradle heap capping, native aapt2 override, direct wrapper
download). This repo already ships a working `gradlew` + `gradle-wrapper.jar`
(pulled directly from GitHub, not `gradle wrapper`, which fails in Termux).

## 1. Prerequisites

```bash
pkg update && pkg upgrade
pkg install openjdk-17 android-tools git
```

## 2. Point Gradle at Termux's native aapt2

AGP ships an x86_64 aapt2 binary that will not run under Termux's ARM userland.
Override it with Termux's own:

```bash
echo "android.aapt2FromMavenOverride=$(which aapt2)" >> gradle.properties
```

(Only needed if `pkg install aapt` — Termux's own aapt2 — is installed; otherwise
Gradle will fetch AGP's bundled one, which will fail on non-x86_64 Termux.)

## 3. Build

```bash
cd OMERTA-ROOTFORGE
./gradlew assembleRelease --no-daemon
```

Gradle heap is already capped at 768MB in `gradle.properties` to avoid the
OOM-killer terminating the build mid-compile, which was the most common
Termux-specific failure on prior OMERTA builds.

The unsigned APK lands in `app/build/outputs/apk/release/app-release-unsigned.apk`.

## 4. Sign it

```bash
keytool -genkeypair -v -keystore omerta-rootforge.keystore -alias omerta \
  -keyalg RSA -keysize 2048 -validity 10000

apksigner sign --ks omerta-rootforge.keystore \
  --out OMERTA-ROOTFORGE-signed.apk \
  app/build/outputs/apk/release/app-release-unsigned.apk
```

`apksigner` ships with `android-tools`; if missing, `pkg install apksigner` or use
the one bundled in `$ANDROID_HOME/build-tools/<version>/`.

## 5. Run the backend alongside it

```bash
cd ../backend
pip install -r requirements.txt
python3 -m app.main
```

It prints an API token on first boot and writes it to `storage/api_token.txt`.
Install the signed APK, open Settings > Backend Connection, and enter:
- Backend URL: `http://127.0.0.1:8642/` (same-device Termux) or your PC's LAN IP
- The token from `storage/api_token.txt`

For real flashing you also need the actual tools on PATH in the same Termux
environment as the backend:

```bash
pkg install android-tools heimdall           # adb, fastboot, heimdall
pip install mtkclient                        # mtk
pip install -e git+https://github.com/bkerler/edl#egg=edl   # edl
```

Odin, SP Flash Tool, QFIL, and MSM DownloadTool are Windows/desktop-only GUI
tools with no scriptable CLI — the backend intentionally reports these as
unavailable for automated jobs rather than faking success. Use the in-app
Guides screen for the manual steps.
