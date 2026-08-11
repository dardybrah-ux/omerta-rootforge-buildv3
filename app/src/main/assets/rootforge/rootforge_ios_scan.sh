#!/data/data/com.termux/files/usr/bin/bash
set -euo pipefail

RF="$HOME/.rootforge"
IDENT="$RF/bin/rootforge-ios-usb-ident"
WANTED="${1:-any}"

if [ ! -x "$IDENT" ]; then
    echo "ERROR=IDENTIFIER_MISSING"
    exit 2
fi

USB_JSON="$(termux-usb -l 2>&1)"

mapfile -t DEVS < <(
    printf '%s\n' "$USB_JSON" |
    python -c '
import sys,json
try:
    for d in json.load(sys.stdin):
        print(d)
except Exception:
    pass
'
)

for D in "${DEVS[@]}"; do
    [ -n "$D" ] || continue

    termux-usb -r "$D" >/dev/null 2>&1 || true

    OUT="$(
        TERMUX_EXPORT_FD=true \
        timeout 12 \
        termux-usb -e "$IDENT" "$D" \
        2>&1 || true
    )"

    VID="$(
        printf '%s\n' "$OUT" |
        awk -F= '/^VID=/{print tolower($2); exit}'
    )"

    PID="$(
        printf '%s\n' "$OUT" |
        awk -F= '/^PID=/{print tolower($2); exit}'
    )"

    [ "$VID" = "05ac" ] || continue

    MODE="NORMAL"

    case "$PID" in
        1280|1281|1282|1283) MODE="RECOVERY" ;;
        1227) MODE="DFU" ;;
        1222) MODE="WTF" ;;
        f014) MODE="PORT_DFU" ;;
        1881) MODE="KIS" ;;
    esac

    case "$WANTED" in
        normal)
            [ "$MODE" = "NORMAL" ] || continue
            ;;
        recovery)
            [ "$MODE" != "NORMAL" ] || continue
            ;;
    esac

    echo "DEVICE=$D"
    echo "VID=$VID"
    echo "PID=$PID"
    echo "MODE=$MODE"
    exit 0
done

echo "ERROR=NO_MATCHING_APPLE_DEVICE"
exit 1
