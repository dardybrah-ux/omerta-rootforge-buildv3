#!/data/data/com.termux/files/usr/bin/bash
set -euo pipefail

RF="$HOME/.rootforge"
BIN="$RF/bin"
ASSET_DIR="$(cd "$(dirname "$0")" && pwd)"
ADDR="127.0.0.1:27015"

mkdir -p "$BIN"

install_normal_wrapper() {
    local NAME="$1"
    local REAL="$PREFIX/bin/$NAME"

    [ -x "$REAL" ] || return 0

    cat > "$BIN/$NAME" <<EOF
#!/data/data/com.termux/files/usr/bin/bash
set -e
bash "$ASSET_DIR/rootforge_ios_normal_start.sh" >/dev/null
export USBMUXD_SOCKET_ADDRESS="$ADDR"
exec "$REAL" "\$@"
EOF

    chmod +x "$BIN/$NAME"
}

for T in \
    idevice_id \
    ideviceinfo \
    idevicepair \
    idevicebackup2 \
    ideviceinstaller \
    iproxy \
    ideviceenterrecovery
do
    install_normal_wrapper "$T"
done

cat > "$BIN/irecovery" <<EOF
#!/data/data/com.termux/files/usr/bin/bash
exec bash "$ASSET_DIR/rootforge_ios_recovery_exec.sh" "\$@"
EOF

chmod +x "$BIN/irecovery"

cat > "$BIN/rootforge-ios-exit-recovery" <<EOF
#!/data/data/com.termux/files/usr/bin/bash
exec bash "$ASSET_DIR/rootforge_ios_exit_recovery.sh" "\$@"
EOF

chmod +x "$BIN/rootforge-ios-exit-recovery"

cat > "$BIN/rootforge-ios-health" <<EOF
#!/data/data/com.termux/files/usr/bin/bash
exec bash "$ASSET_DIR/rootforge_ios_health.sh" "\$@"
EOF

chmod +x "$BIN/rootforge-ios-health"

echo "ROOTFORGE iOS wrappers installed."
