#!/data/data/com.termux/files/usr/bin/bash
set +e
set -o pipefail
RF="$HOME/.rootforge"
SRC="$RF/src"
BIN="$RF/bin"
VENV="$RF/venvs"
LOG="$RF/logs/install-safe-$(date +%Y%m%d-%H%M%S).log"
LOCK="$RF/install.lock"
mkdir -p "$SRC" "$BIN" "$VENV" "$RF/logs"

exec 9>"$LOCK"
if ! flock -n 9; then echo "[BUSY] Another ROOTFORGE install is already running."; exit 3; fi
exec > >(tee -a "$LOG") 2>&1
export PATH="$BIN:$PREFIX/bin:$PATH"

ts(){ date '+%H:%M:%S'; }
msg(){ echo "[$(ts)] $*"; }
run_timeout(){ local S="$1"; shift; msg "INSTALLING: $*"; timeout --signal=TERM --kill-after=20 "$S" "$@"; local R=$?; if [ "$R" -eq 0 ]; then msg "OK: $*"; elif [ "$R" -eq 124 ] || [ "$R" -eq 137 ]; then msg "TIMED OUT: $*"; else msg "FAILED($R): $*"; fi; return "$R"; }

msg "=== ROOTFORGE v2.3.2 SAFE TOOL INSTALL ==="

mkdir -p "$HOME/.termux"
touch "$HOME/.termux/termux.properties"
sed -i '/^[[:space:]]*allow-external-apps[[:space:]]*=/d' "$HOME/.termux/termux.properties"
echo 'allow-external-apps=true' >> "$HOME/.termux/termux.properties"
termux-reload-settings 2>/dev/null || true

run_timeout 240 pkg update -y || true

WANTED=(termux-api android-tools python python-pip git curl wget unzip zip openssh usbutils clang cmake make pkg-config libusb autoconf automake libtool coreutils gawk grep sed which openssl readline libzip zlib libcurl libxml2 xz-utils libsodium jq file binutils cpio lz4 zstd brotli p7zip dtc nmap netcat-openbsd dnsutils whois tcpdump ffmpeg aapt aapt2 apksigner apktool jadx scrcpy)
AVAILABLE=()
for P in "${WANTED[@]}"; do
  if apt-cache show "$P" >/dev/null 2>&1; then AVAILABLE+=("$P"); else msg "SKIPPED: package unavailable: $P"; fi
done
[ "${#AVAILABLE[@]}" -gt 0 ] && run_timeout 900 pkg install -y "${AVAILABLE[@]}" || true

msg "=== MTK ==="
if command -v mtk >/dev/null 2>&1; then
  msg "SKIPPED: mtk already installed"
else
  MTK="$SRC/mtk"
  [ -d "$MTK/.git" ] || run_timeout 180 git clone https://github.com/bkerler/mtkclient.git "$MTK" || true
  if [ -d "$MTK" ]; then
    python -m venv "$VENV/mtk" 2>/dev/null || true
    "$VENV/mtk/bin/python" -m pip install -U pip setuptools wheel || true
    if [ -f "$MTK/requirements.txt" ]; then
      grep -viE '^[[:space:]]*keystone-engine([<=> ].*)?$' "$MTK/requirements.txt" > "$RF/mtk-requirements-termux.txt"
      run_timeout 900 "$VENV/mtk/bin/python" -m pip install --no-cache-dir -r "$RF/mtk-requirements-termux.txt" || true
    fi
    cat > "$BIN/mtk" <<EOF
#!/data/data/com.termux/files/usr/bin/bash
cd "$MTK"
exec "$VENV/mtk/bin/python" mtk.py "\$@"
EOF
    chmod +x "$BIN/mtk"
  fi
fi
msg "OPTIONAL: keystone-engine is not required for core installer success."

msg "=== EDL ==="
if command -v edl >/dev/null 2>&1; then
  msg "SKIPPED: edl already installed"
else
  EDL="$SRC/edl"
  [ -d "$EDL/.git" ] || run_timeout 180 git clone https://github.com/bkerler/edl.git "$EDL" || true
  if [ -d "$EDL" ]; then
    python -m venv "$VENV/edl" 2>/dev/null || true
    "$VENV/edl/bin/python" -m pip install -U pip setuptools wheel || true
    run_timeout 600 env SODIUM_INSTALL=system "$VENV/edl/bin/python" -m pip install --no-cache-dir pynacl || true
    if [ -f "$EDL/requirements.txt" ]; then
      grep -viE '^[[:space:]]*keystone-engine([<=> ].*)?$' "$EDL/requirements.txt" > "$RF/edl-requirements-termux.txt"
      run_timeout 1200 env SODIUM_INSTALL=system "$VENV/edl/bin/python" -m pip install --no-cache-dir -r "$RF/edl-requirements-termux.txt" || true
    fi
    "$VENV/edl/bin/python" -m pip install --no-deps "$EDL" 2>/dev/null || true
    cat > "$BIN/edl" <<EOF
#!/data/data/com.termux/files/usr/bin/bash
cd "$EDL"
if [ -f edl ]; then exec "$VENV/edl/bin/python" edl "\$@"; elif [ -f edl.py ]; then exec "$VENV/edl/bin/python" edl.py "\$@"; else exec "$VENV/edl/bin/python" -m edl "\$@"; fi
EOF
    chmod +x "$BIN/edl"
  fi
fi

HERE="$(cd "$(dirname "$0")" && pwd)"
msg "=== APPLE CORE ==="
run_timeout 900 bash "$HERE/rootforge_apple_safe.sh" || true

msg "=== SAMSUNG HEIMDALL ==="
run_timeout 900 bash "$HERE/rootforge_heimdall_safe.sh" || true

msg "=== FINAL HEALTH ==="
for T in adb fastboot mtk edl heimdall rkdeveloptool irecovery idevice_id ideviceinfo idevicepair idevicebackup2 ideviceinstaller iproxy nmap tcpdump python git clang cmake; do
  if command -v "$T" >/dev/null 2>&1; then printf '[%s] %-22s OK   %s\n' "$(ts)" "$T" "$(command -v "$T")"; else printf '[%s] %-22s MISS\n' "$(ts)" "$T"; fi
done
msg "DEFERRED: idevicerestore -> Advanced Apple Restore only"
msg "INSTALL COMPLETE"
msg "LOG: $LOG"
exit 0


# ROOTFORGE_IOS_FD_MAIN_HOOK
msg "=== iOS ANDROID-FD TRANSPORT FINALIZE ==="
ASSET_DIR="$(cd "$(dirname "$0")" && pwd)"

if [ -x "$ASSET_DIR/rootforge_ios_fd_install.sh" ]; then
    timeout 1200 bash "$ASSET_DIR/rootforge_ios_fd_install.sh" || \
        msg "FAILED: iOS Android-FD transport install"

    bash "$ASSET_DIR/rootforge_ios_wrappers_install.sh" || true
fi
