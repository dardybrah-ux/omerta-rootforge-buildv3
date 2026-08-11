#!/data/data/com.termux/files/usr/bin/bash
set +e
export DEBIAN_FRONTEND=noninteractive
RF="$HOME/.rootforge"
SRC="$RF/src"
BIN="$RF/bin"
VENV="$RF/venvs"
LOG="$RF/logs/install-$(date +%Y%m%d-%H%M%S).log"
mkdir -p "$SRC" "$BIN" "$VENV" "$RF/logs"
exec > >(tee -a "$LOG") 2>&1

echo "=== OMERTA ROOTFORGE UNIVERSAL TOOLCHAIN ==="
echo "Log: $LOG"
echo

pkg update -y || true

install_if_available() {
  for p in "$@"; do
    if apt-cache show "$p" >/dev/null 2>&1; then
      echo "[PKG] $p"
      pkg install -y "$p" || echo "WARN: package failed: $p"
    else
      echo "[SKIP] Termux package unavailable: $p"
    fi
  done
}

install_if_available \
  termux-api android-tools python python-pip git curl wget unzip zip openssh usbutils \
  clang cmake make pkg-config autoconf automake libtool libusb openssl jq yq file binutils \
  coreutils findutils diffutils grep sed gawk tar xz-utils zstd lz4 p7zip rsync \
  netcat-openbsd nmap dnsutils whois traceroute iproute2 tcpdump \
  aapt aapt2 apksigner apktool jadx zipalign avbtool simg2img img2simg lpunpack lpmake unpackbootimg \
  openjdk-17 nodejs-lts golang rust ninja meson ffmpeg scrcpy sqlite \
  cpio dtc brotli testdisk ddrescue e2fsprogs dosfstools parted socat iperf3 picocom radare2 binwalk

mkdir -p "$HOME/.termux"
PROP="$HOME/.termux/termux.properties"
touch "$PROP"
if grep -qE '^[[:space:]]*allow-external-apps[[:space:]]*=' "$PROP"; then
  sed -i 's/^[[:space:]]*allow-external-apps[[:space:]]*=.*/allow-external-apps = true/' "$PROP"
else
  printf '\nallow-external-apps = true\n' >> "$PROP"
fi
termux-reload-settings >/dev/null 2>&1 || true

python -m pip install --upgrade pip setuptools wheel >/dev/null 2>&1 || true
python -m pip install --user pyserial pyusb requests rich cryptography construct >/dev/null 2>&1 || true

clone_or_update() {
  local url="$1" dir="$2"
  if [ -d "$dir/.git" ]; then
    git -C "$dir" pull --ff-only || true
  else
    rm -rf "$dir"
    git clone --depth=1 "$url" "$dir" || return 1
  fi
}

setup_python_repo() {
  local name="$1" url="$2" entry="$3"
  local dir="$SRC/$name" v="$VENV/$name"
  echo
  echo "=== $name ==="
  clone_or_update "$url" "$dir" || return 0
  python -m venv "$v" || return 0
  "$v/bin/python" -m pip install --upgrade pip wheel setuptools >/dev/null 2>&1 || true
  [ -f "$dir/requirements.txt" ] && "$v/bin/python" -m pip install -r "$dir/requirements.txt" || true
  if [ -f "$dir/pyproject.toml" ] || [ -f "$dir/setup.py" ]; then
    "$v/bin/python" -m pip install -e "$dir" || true
  fi
  local resolved="$dir/$entry"
  if [ ! -f "$resolved" ]; then
    for candidate in "$dir/$name" "$dir/$name.py" "$dir/${name}client/$name.py"; do
      [ -f "$candidate" ] && { resolved="$candidate"; break; }
    done
  fi
  cat > "$BIN/$name" <<WRAP
#!/data/data/com.termux/files/usr/bin/bash
cd "$dir" || exit 1
export PYTHONPATH="$dir"
exec "$v/bin/python" "$resolved" "\$@"
WRAP
  chmod 755 "$BIN/$name"
}

setup_python_repo mtk https://github.com/bkerler/mtkclient.git mtk.py
setup_python_repo edl https://github.com/bkerler/edl.git edl.py

# Apple tools: use Termux packages if present; otherwise build common libimobiledevice stack.
build_autotools() {
  local name="$1" url="$2" extra="$3"
  command -v "$name" >/dev/null 2>&1 && return 0
  local dir="$SRC/$name"
  clone_or_update "$url" "$dir" || return 0
  cd "$dir" || return 0
  if [ -x ./autogen.sh ]; then
    ./autogen.sh --prefix="$PREFIX" --disable-static $extra || return 0
  elif [ -x ./configure ]; then
    ./configure --prefix="$PREFIX" --disable-static $extra || return 0
  else
    autoreconf -fi || return 0
    ./configure --prefix="$PREFIX" --disable-static $extra || return 0
  fi
  make -j1 || return 0
  make install || true
}

install_if_available libplist libusbmuxd libimobiledevice libirecovery ideviceinstaller
if ! command -v idevice_id >/dev/null 2>&1; then
  build_autotools plist https://github.com/libimobiledevice/libplist.git ""
  build_autotools imobiledevice-glue https://github.com/libimobiledevice/libimobiledevice-glue.git ""
  build_autotools usbmuxd https://github.com/libimobiledevice/libusbmuxd.git ""
  build_autotools imobiledevice https://github.com/libimobiledevice/libimobiledevice.git "--without-cython"
fi
if ! command -v irecovery >/dev/null 2>&1; then
  build_autotools irecovery https://github.com/libimobiledevice/libirecovery.git ""
fi
if ! command -v ideviceinstaller >/dev/null 2>&1; then
  build_autotools ideviceinstaller https://github.com/libimobiledevice/ideviceinstaller.git ""
fi

# Samsung Heimdall CLI, guarded because Android/Termux support varies by device/repo state.
if ! command -v heimdall >/dev/null 2>&1; then
  HD="$SRC/Heimdall"
  clone_or_update https://github.com/Benjamin-Dobell/Heimdall.git "$HD" || true
  if [ -d "$HD" ]; then
    cmake -S "$HD" -B "$HD/build" -DCMAKE_BUILD_TYPE=Release -DDISABLE_FRONTEND=ON -DCMAKE_INSTALL_PREFIX="$PREFIX" || true
    cmake --build "$HD/build" -j1 || true
    cmake --install "$HD/build" || true
  fi
fi

# Rockchip CLI, guarded.
if ! command -v rkdeveloptool >/dev/null 2>&1; then
  RK="$SRC/rkdeveloptool"
  clone_or_update https://github.com/rockchip-linux/rkdeveloptool.git "$RK" || true
  if [ -d "$RK" ]; then
    cd "$RK" || true
    autoreconf -i || true
    ./configure --prefix="$PREFIX" || true
    make -j1 || true
    make install || true
  fi
fi

# Expose ROOTFORGE wrappers.
export PATH="$BIN:$PATH"
for f in "$HOME/.bashrc" "$HOME/.profile"; do
  touch "$f"
  grep -q '\.rootforge/bin' "$f" || printf '\nexport PATH="$HOME/.rootforge/bin:$PATH"\n' >> "$f"
done

cat > "$BIN/rootforge-health" <<'WRAP'
#!/data/data/com.termux/files/usr/bin/bash
exec bash "$HOME/.rootforge/scripts/rootforge_health.sh" "$@"
WRAP

cat > "$BIN/rootforge-profile" <<'WRAP'
#!/data/data/com.termux/files/usr/bin/bash
exec bash "$HOME/.rootforge/scripts/rootforge_profile.sh" "$@"
WRAP

HELPERS='rootforge-adb-one rootforge-adb-profile rootforge-fastboot-getvar rootforge-oem-profile rootforge-tcl-route rootforge-tcl-preflight rootforge-chipset-usb rootforge-engine-status rootforge-firehose-check rootforge-apple-profile rootforge-idevice-pair rootforge-partition-profile rootforge-repair-diag rootforge-local-diag rootforge-usb-watch rootforge-apk-help rootforge-log-help rootforge-network-help rootforge-backup-help rootforge-hash rootforge-firmware-inspect rootforge-firmware-match rootforge-backup-snapshot rootforge-session-log'
if [ -f "$RF/scripts/rootforge_helpers.sh" ]; then
  for helper in $HELPERS; do
    cat > "$BIN/$helper" <<WRAP
#!/data/data/com.termux/files/usr/bin/bash
source "\$HOME/.rootforge/scripts/rootforge_helpers.sh"
$helper "\$@"
WRAP
  done
fi
chmod 755 "$BIN"/* 2>/dev/null || true

echo
echo "=== TOOLCHAIN INSTALL COMPLETE ==="
echo "Open a new Termux shell or run: export PATH=\"$HOME/.rootforge/bin:\$PATH\""
echo "Then run: rootforge-health"
