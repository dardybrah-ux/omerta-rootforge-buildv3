#!/data/data/com.termux/files/usr/bin/bash
set -euo pipefail

RF="$HOME/.rootforge"
BIN="$RF/bin"
MUX="$RF/apple-android/sbin/usbmuxd"
LOCKDOWN="$RF/apple-android/lockdown"
LOG="$RF/logs"
ASSET_DIR="$(cd "$(dirname "$0")" && pwd)"
ADDR="127.0.0.1:27015"

mkdir -p "$BIN" "$LOCKDOWN" "$LOG"

if [ ! -x "$MUX" ]; then
    echo "ERROR: FD-aware usbmuxd not installed."
    exit 2
fi

SCAN="$(
    bash "$ASSET_DIR/rootforge_ios_scan.sh" normal 2>/dev/null || true
)"

DEV="$(
    printf '%s\n' "$SCAN" |
    awk -F= '/^DEVICE=/{print $2; exit}'
)"

if [ -z "$DEV" ]; then
    echo "ERROR: No Apple device in normal mode."
    exit 3
fi

RUNNER="$BIN/rootforge-usbmuxd-fd-run"

cat > "$RUNNER" <<EOF
#!/data/data/com.termux/files/usr/bin/bash
set -e
mkdir -p "$LOCKDOWN"
exec "$MUX" \
  -f \
  -v \
  -n \
  -p \
  -C "$LOCKDOWN" \
  -S "$ADDR" \
  -P NONE
EOF

chmod +x "$RUNNER"

pkill -f "$MUX" 2>/dev/null || true
sleep 1

OUT="$LOG/usbmuxd-fd-$(date +%Y%m%d-%H%M%S).log"

TERMUX_EXPORT_FD=true \
termux-usb \
    -e "$RUNNER" \
    "$DEV" \
    >"$OUT" 2>&1 &

PID=$!
echo "$PID" > "$RF/usbmuxd-termux-usb.pid"

for _ in $(seq 1 30); do
    if nc -z 127.0.0.1 27015 >/dev/null 2>&1; then
        echo "STATUS=READY"
        echo "MODE=NORMAL"
        echo "SOCKET=$ADDR"
        echo "DEVICE=$DEV"
        echo "LOG=$OUT"
        exit 0
    fi

    if ! kill -0 "$PID" 2>/dev/null; then
        break
    fi

    sleep 1
done

echo "STATUS=FAILED"
tail -n 80 "$OUT" 2>/dev/null || true
exit 4
