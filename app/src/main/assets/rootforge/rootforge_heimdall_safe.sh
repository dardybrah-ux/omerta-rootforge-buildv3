#!/data/data/com.termux/files/usr/bin/bash
set +e
set -o pipefail
RF="$HOME/.rootforge"
SRC="$RF/src"
LOG="$RF/logs/heimdall-safe-$(date +%Y%m%d-%H%M%S).log"
mkdir -p "$SRC" "$RF/logs"
exec > >(tee -a "$LOG") 2>&1
ts(){ date '+%H:%M:%S'; }
msg(){ echo "[$(ts)] $*"; }
run_timeout(){ local S="$1"; shift; msg "INSTALLING: $*"; timeout --signal=TERM --kill-after=20 "$S" "$@"; local R=$?; if [ "$R" -eq 0 ]; then msg "OK: $*"; elif [ "$R" -eq 124 ] || [ "$R" -eq 137 ]; then msg "TIMED OUT: $*"; else msg "FAILED($R): $*"; fi; return "$R"; }

msg "=== ROOTFORGE SAMSUNG HEIMDALL REPAIR ==="
if command -v heimdall >/dev/null 2>&1; then msg "SKIPPED: heimdall already installed"; exit 0; fi

pkg install -y libusb cmake clang make git pkg-config 2>/dev/null || true
H="$SRC/Heimdall"
if [ ! -d "$H/.git" ]; then
  rm -rf "$H"
  run_timeout 180 git clone https://github.com/Benjamin-Dobell/Heimdall.git "$H" || true
fi
if [ -d "$H/.git" ]; then
  cd "$H"
  git pull --ff-only 2>/dev/null || true
  rm -rf build
  INC="$PREFIX/include/libusb-1.0"
  LIB="$(find "$PREFIX/lib" -maxdepth 1 \( -type f -o -type l \) -name 'libusb-1.0.so*' 2>/dev/null | head -1)"
  msg "libusb include: $INC"
  msg "libusb library: $LIB"
  if [ -f "$INC/libusb.h" ] && [ -n "$LIB" ]; then
    if run_timeout 240 cmake -S "$H" -B "$H/build" \
      -DCMAKE_BUILD_TYPE=Release \
      -DCMAKE_INSTALL_PREFIX="$PREFIX" \
      -DCMAKE_POLICY_VERSION_MINIMUM=3.5 \
      -DDISABLE_FRONTEND=ON \
      -DLIBUSB_INCLUDE_DIR="$INC" \
      -DLIBUSB_LIBRARY="$LIB"; then
      if run_timeout 600 cmake --build "$H/build" --parallel 1; then
        run_timeout 180 cmake --install "$H/build" || true
      fi
    fi
  else
    msg "FAILED: Termux libusb path not found."
  fi
fi
hash -r
command -v heimdall >/dev/null 2>&1 && msg "OK: heimdall -> $(command -v heimdall)" || msg "MISSING: heimdall"
exit 0
