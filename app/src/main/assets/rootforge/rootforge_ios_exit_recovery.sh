#!/data/data/com.termux/files/usr/bin/bash
set -euo pipefail

ASSET_DIR="$(cd "$(dirname "$0")" && pwd)"

SCAN="$(
    bash "$ASSET_DIR/rootforge_ios_scan.sh" recovery 2>/dev/null || true
)"

MODE="$(
    printf '%s\n' "$SCAN" |
    awk -F= '/^MODE=/{print $2; exit}'
)"

if [ -z "$MODE" ]; then
    echo "ERROR: No Apple Recovery/DFU device detected."
    exit 2
fi

if [ "$MODE" = "DFU" ]; then
    echo "ERROR: Device is in DFU mode; automatic Recovery reboot is not used."
    exit 3
fi

echo "Exiting $MODE mode..."
bash "$ASSET_DIR/rootforge_ios_recovery_exec.sh" -n

echo "Exit Recovery command sent."
