#!/data/data/com.termux/files/usr/bin/bash
set +e
set -o pipefail
RF="$HOME/.rootforge"
SRC="$RF/src"
LOG="$RF/logs/apple-safe-$(date +%Y%m%d-%H%M%S).log"
mkdir -p "$SRC" "$RF/logs"
exec > >(tee -a "$LOG") 2>&1
ts(){ date '+%H:%M:%S'; }
msg(){ echo "[$(ts)] $*"; }
run_timeout(){ local S="$1"; shift; msg "INSTALLING: $*"; timeout --signal=TERM --kill-after=20 "$S" "$@"; local R=$?; if [ "$R" -eq 0 ]; then msg "OK: $*"; elif [ "$R" -eq 124 ] || [ "$R" -eq 137 ]; then msg "TIMED OUT: $*"; else msg "FAILED($R): $*"; fi; return "$R"; }

msg "=== ROOTFORGE APPLE CORE REPAIR ==="
msg "idevicerestore is deferred to Advanced Apple Restore and is not part of Install / Repair All."

PKGS=()
for P in libplist libusbmuxd libimobiledevice libusb readline; do
  apt-cache show "$P" >/dev/null 2>&1 && PKGS+=("$P")
done
[ "${#PKGS[@]}" -gt 0 ] && pkg install -y "${PKGS[@]}" || true

if command -v irecovery >/dev/null 2>&1; then
  msg "SKIPPED: irecovery already installed"
else
  IR="$SRC/irecovery"
  if [ ! -d "$IR/.git" ]; then
    rm -rf "$IR"
    run_timeout 180 git clone https://github.com/libimobiledevice/libirecovery.git "$IR" || true
  fi
  if [ -d "$IR" ]; then
    cd "$IR"
    git pull --ff-only 2>/dev/null || true
    make distclean 2>/dev/null || true
    python - <<'PY'
from pathlib import Path
p=Path("src/libirecovery.c")
if p.exists():
    s=p.read_text()
    if "#include <strings.h>" not in s:
        if "#include <string.h>" in s:
            s=s.replace("#include <string.h>","#include <string.h>\n#include <strings.h>",1)
        else:
            s="#include <strings.h>\n"+s
        p.write_text(s)
PY
    if run_timeout 180 ./autogen.sh --prefix="$PREFIX" --disable-static; then
      if run_timeout 600 make -j1; then run_timeout 180 make install || true; fi
    fi
  fi
fi

for T in idevice_id ideviceinfo idevicepair idevicebackup2 ideviceinstaller iproxy irecovery; do
  if command -v "$T" >/dev/null 2>&1; then msg "OK: $T -> $(command -v "$T")"; else msg "MISSING: $T"; fi
done
msg "DEFERRED: idevicerestore"
msg "Apple core repair finished."
exit 0


# ROOTFORGE_IOS_FD_BEGIN
msg "=== ANDROID FD-AWARE iOS TRANSPORT ==="

ASSET_DIR="$(cd "$(dirname "$0")" && pwd)"

if bash "$ASSET_DIR/rootforge_ios_fd_install.sh"; then
    msg "OK: iOS normal + Recovery/DFU transport installed"

    if bash "$ASSET_DIR/rootforge_ios_wrappers_install.sh"; then
        msg "OK: iOS command wrappers installed"
    else
        msg "FAILED: iOS command wrapper setup"
    fi
else
    msg "FAILED: iOS Android-FD transport installation"
fi
# ROOTFORGE_IOS_FD_END

