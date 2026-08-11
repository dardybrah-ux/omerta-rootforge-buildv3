#!/data/data/com.termux/files/usr/bin/bash
set -euo pipefail

RF="$HOME/.rootforge"
BIN="$RF/bin"
REC="$RF/apple-recovery/bin/irecovery"
ASSET_DIR="$(cd "$(dirname "$0")" && pwd)"

if [ ! -x "$REC" ]; then
    echo "ERROR: FD-aware irecovery not installed."
    exit 2
fi

SCAN="$(
    bash "$ASSET_DIR/rootforge_ios_scan.sh" recovery 2>/dev/null || true
)"

DEV="$(
    printf '%s\n' "$SCAN" |
    awk -F= '/^DEVICE=/{print $2; exit}'
)"

MODE="$(
    printf '%s\n' "$SCAN" |
    awk -F= '/^MODE=/{print $2; exit}'
)"

if [ -z "$DEV" ]; then
    echo "ERROR: No Apple Recovery/DFU device detected."
    exit 3
fi

RUNNER="$BIN/rootforge-irecovery-run-$$"

{
    echo '#!/data/data/com.termux/files/usr/bin/bash'
    echo 'set -e'
    printf 'exec %q' "$REC"

    for A in "$@"; do
        printf ' %q' "$A"
    done

    printf '\n'
} > "$RUNNER"

chmod +x "$RUNNER"
trap 'rm -f "$RUNNER"' EXIT

echo "MODE=$MODE"
echo "DEVICE=$DEV"

TERMUX_EXPORT_FD=true \
termux-usb \
    -e "$RUNNER" \
    "$DEV"
