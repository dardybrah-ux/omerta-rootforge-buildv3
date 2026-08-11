#!/data/data/com.termux/files/usr/bin/bash
set -euo pipefail

ARCHIVE="${1:-}"
RF="$HOME/.rootforge"
PACKROOT="$RF/offline/v2.3.4"
SRC="$RF/src"
BIN="$RF/bin"
VENV="$RF/venvs"
LOGDIR="$RF/logs"
STATE="$RF/state"
LOG="$LOGDIR/offline-firstuse-$(date +%Y%m%d-%H%M%S).log"

mkdir -p "$PACKROOT" "$SRC" "$BIN" "$VENV" "$LOGDIR" "$STATE"
exec > >(tee -a "$LOG") 2>&1

msg(){ printf '[%s] %s\n' "$(date '+%H:%M:%S')" "$*"; }

if [ -z "$ARCHIVE" ] || [ ! -s "$ARCHIVE" ]; then
  msg "ERROR: embedded ROOTFORGE archive missing"
  exit 2
fi

msg "=== ROOTFORGE v2.3.4 EMBEDDED OFFLINE FIRST USE ==="
msg "VPN: not included"

rm -rf "$PACKROOT/rootforge-offline"
mkdir -p "$PACKROOT"
tar -xzf "$ARCHIVE" -C "$PACKROOT"
PACK="$PACKROOT/rootforge-offline"

test -f "$PACK/manifest.json" || {
  msg "ERROR: offline manifest missing"
  exit 3
}

export DEBIAN_FRONTEND=noninteractive
export ROOTFORGE_OFFLINE=1
export PATH="$BIN:$PREFIX/bin:$PATH"

msg "Installing embedded Termux package closure"
mapfile -t DEBS < <(find "$PACK/debs" -maxdepth 1 -type f -name '*.deb' -print | sort)
if [ "${#DEBS[@]}" -gt 0 ]; then
  if ! apt install --no-download -y "${DEBS[@]}"; then
    msg "apt local install returned nonzero; trying dpkg + offline repair"
    dpkg -i "${DEBS[@]}" || true
    apt-get -f install --no-download -y || true
  fi
fi

msg "Seeding vendor source trees"
if [ -d "$PACK/src" ]; then
  while IFS= read -r -d '' d; do
    name="$(basename "$d")"
    case "$name" in
      libirecovery-android-fd-seed|usbmuxd-android-fd-seed|libplist-src|libimobiledevice-glue-src|libusbmuxd-src|libimobiledevice-src|libtatsu-src)
        ;;
      *)
        rm -rf "$SRC/$name"
        cp -a "$d" "$SRC/$name"
        ;;
    esac
  done < <(find "$PACK/src" -mindepth 1 -maxdepth 1 -type d -print0)
fi

msg "Installing ROOTFORGE shell assets"
mkdir -p "$RF/scripts"
cp -f "$PACK/scripts/"*.sh "$RF/scripts/" 2>/dev/null || true
chmod 700 "$RF/scripts/"*.sh 2>/dev/null || true

msg "Configuring MTK client from embedded source"
if [ -f "$SRC/mtk/mtk.py" ] && command -v python >/dev/null 2>&1; then
  python -m venv "$VENV/mtk" || true
  if [ -x "$VENV/mtk/bin/python" ]; then
    "$VENV/mtk/bin/python" -m pip install --no-index --find-links="$PACK/pip" \
      pip setuptools wheel 2>/dev/null || true
    if [ -f "$SRC/mtk/requirements.txt" ]; then
      grep -viE '^[[:space:]]*keystone-engine([<=> ].*)?$' \
        "$SRC/mtk/requirements.txt" > "$RF/mtk-requirements-offline.txt"
      "$VENV/mtk/bin/python" -m pip install --no-index --find-links="$PACK/pip" \
        -r "$RF/mtk-requirements-offline.txt" || true
    fi
    cat > "$BIN/mtk" <<EOF
#!/data/data/com.termux/files/usr/bin/bash
cd "$SRC/mtk" || exit 1
export PYTHONPATH="$SRC/mtk"
exec "$VENV/mtk/bin/python" "$SRC/mtk/mtk.py" "\$@"
EOF
    chmod 700 "$BIN/mtk"
  fi
fi

msg "Configuring Qualcomm EDL from embedded source"
if [ -d "$SRC/edl" ] && command -v python >/dev/null 2>&1; then
  python -m venv "$VENV/edl" || true
  if [ -x "$VENV/edl/bin/python" ]; then
    "$VENV/edl/bin/python" -m pip install --no-index --find-links="$PACK/pip" \
      pip setuptools wheel 2>/dev/null || true
    if [ -f "$SRC/edl/requirements.txt" ]; then
      grep -viE '^[[:space:]]*keystone-engine([<=> ].*)?$' \
        "$SRC/edl/requirements.txt" > "$RF/edl-requirements-offline.txt"
      "$VENV/edl/bin/python" -m pip install --no-index --find-links="$PACK/pip" \
        -r "$RF/edl-requirements-offline.txt" || true
    fi
    "$VENV/edl/bin/python" -m pip install --no-index --no-deps "$SRC/edl" \
      2>/dev/null || true
    cat > "$BIN/edl" <<EOF
#!/data/data/com.termux/files/usr/bin/bash
cd "$SRC/edl" || exit 1
if [ -f "$SRC/edl/edl" ]; then
  exec "$VENV/edl/bin/python" "$SRC/edl/edl" "\$@"
elif [ -f "$SRC/edl/edl.py" ]; then
  exec "$VENV/edl/bin/python" "$SRC/edl/edl.py" "\$@"
else
  exec "$VENV/edl/bin/python" -m edl "\$@"
fi
EOF
    chmod 700 "$BIN/edl"
  fi
fi

msg "Configuring Amlogic pyamlboot library from embedded source"
if [ -d "$SRC/pyamlboot" ] && command -v python >/dev/null 2>&1; then
  python -m venv "$VENV/pyamlboot" || true
  if [ -x "$VENV/pyamlboot/bin/python" ]; then
    "$VENV/pyamlboot/bin/python" -m pip install --no-index \
      --find-links="$PACK/pip" pyusb 2>/dev/null || true
    "$VENV/pyamlboot/bin/python" -m pip install --no-index --no-deps \
      "$SRC/pyamlboot" 2>/dev/null || true
  fi
fi

msg "Building Spreadtrum / Unisoc spd_dump"
if [ -f "$SRC/spreadtrum_flash/Makefile" ] && command -v clang >/dev/null 2>&1; then
  (
    cd "$SRC/spreadtrum_flash"
    make clean >/dev/null 2>&1 || true
    make CC=clang -j1 || true
    [ -x spd_dump ] && cp -f spd_dump "$BIN/spd_dump"
  )
fi

msg "Building Rockchip rkdeveloptool"
if [ -d "$SRC/rkdeveloptool" ]; then
  (
    cd "$SRC/rkdeveloptool"
    make distclean >/dev/null 2>&1 || true
    ./autogen.sh >/dev/null 2>&1 || true
    ./configure --prefix="$RF/vendor/rkdeveloptool" || true
    make -j1 || true
    if [ -x rkdeveloptool ]; then
      cp -f rkdeveloptool "$BIN/rkdeveloptool"
    elif [ -x "$RF/vendor/rkdeveloptool/bin/rkdeveloptool" ]; then
      cp -f "$RF/vendor/rkdeveloptool/bin/rkdeveloptool" "$BIN/rkdeveloptool"
    fi
  )
fi

msg "Building Samsung Heimdall from embedded source"
if [ -x "$RF/scripts/rootforge_heimdall_safe.sh" ]; then
  ROOTFORGE_OFFLINE=1 bash "$RF/scripts/rootforge_heimdall_safe.sh" || true
fi

msg "Building iOS normal + Recovery/DFU Android-FD transport from embedded source"
if [ -x "$RF/scripts/rootforge_ios_fd_install.sh" ]; then
  ROOTFORGE_OFFLINE=1 ROOTFORGE_OFFLINE_PACK="$PACK" \
    bash "$RF/scripts/rootforge_ios_fd_install.sh" || true
fi
if [ -x "$RF/scripts/rootforge_ios_wrappers_install.sh" ]; then
  bash "$RF/scripts/rootforge_ios_wrappers_install.sh" || true
fi

msg "Writing persistent ROOTFORGE profile"
cat > "$RF/profile.sh" <<EOF
export ROOTFORGE_HOME="$RF"
export PATH="$BIN:\$PREFIX/bin:\$PATH"
EOF

if ! grep -q 'ROOTFORGE_OFFLINE_PROFILE' "$HOME/.bashrc" 2>/dev/null; then
  cat >> "$HOME/.bashrc" <<'EOF'
# ROOTFORGE_OFFLINE_PROFILE
[ -f "$HOME/.rootforge/profile.sh" ] && . "$HOME/.rootforge/profile.sh"
EOF
fi

msg "Health summary"
for t in \
  adb fastboot mtk edl heimdall rkdeveloptool spd_dump \
  irecovery idevice_id ideviceinfo idevicepair idevicebackup2 ideviceinstaller iproxy \
  apktool jadx aapt aapt2 apksigner nmap tcpdump python git clang cmake
do
  if command -v "$t" >/dev/null 2>&1; then
    printf '  %-22s OK  %s\n' "$t" "$(command -v "$t")"
  else
    printf '  %-22s MISS/OPTIONAL\n' "$t"
  fi
done

date -Iseconds > "$STATE/offline-v2.3.4.ok"
msg "OFFLINE FIRST-USE CONFIGURATION COMPLETE"
msg "Offline pack retained at: $PACKROOT"
msg "Log: $LOG"
