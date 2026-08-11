#!/data/data/com.termux/files/usr/bin/bash
set +e

RF="$HOME/.rootforge"
ASSET_DIR="$(cd "$(dirname "$0")" && pwd)"

echo "=========================================="
echo " ROOTFORGE iOS HEALTH"
echo "=========================================="

for F in \
    "$RF/bin/rootforge-ios-usb-ident" \
    "$RF/apple-android/sbin/usbmuxd" \
    "$RF/apple-recovery/bin/irecovery"
do
    if [ -x "$F" ]; then
        echo "READY: $F"
    else
        echo "MISSING: $F"
    fi
done

echo
echo "=== DEVICE MODE ==="
bash "$ASSET_DIR/rootforge_ios_scan.sh" any || true

echo
echo "=== NORMAL-MODE CHECK ==="

SCAN="$(
    bash "$ASSET_DIR/rootforge_ios_scan.sh" normal 2>/dev/null || true
)"

if printf '%s\n' "$SCAN" | grep -q '^MODE=NORMAL$'; then
    if bash "$ASSET_DIR/rootforge_ios_normal_start.sh" >/dev/null 2>&1; then
        export USBMUXD_SOCKET_ADDRESS="127.0.0.1:27015"

        UDID="$(
            timeout 15 "$PREFIX/bin/idevice_id" -l 2>/dev/null |
            head -1
        )"

        if [ -n "$UDID" ]; then
            echo "NORMAL_TRANSPORT=READY"
            echo "DEVICE_ID=DETECTED"

            PAIR="$(
                timeout 15 "$PREFIX/bin/idevicepair" validate 2>&1
            )"

            if printf '%s\n' "$PAIR" | grep -qi 'SUCCESS'; then
                echo "PAIRING=VALID"
            else
                echo "PAIRING=TRUST_REQUIRED"
            fi
        else
            echo "NORMAL_TRANSPORT=FAILED"
        fi
    else
        echo "NORMAL_TRANSPORT=FAILED"
    fi
else
    echo "NORMAL_TRANSPORT=NOT_APPLICABLE"
fi

echo
echo "=== RECOVERY/DFU CHECK ==="

RSCAN="$(
    bash "$ASSET_DIR/rootforge_ios_scan.sh" recovery 2>/dev/null || true
)"

RMODE="$(
    printf '%s\n' "$RSCAN" |
    awk -F= '/^MODE=/{print $2; exit}'
)"

if [ -n "$RMODE" ]; then
    echo "RECOVERY_TRANSPORT=DEVICE_PRESENT"
    echo "RECOVERY_MODE=$RMODE"
else
    echo "RECOVERY_TRANSPORT=NO_DEVICE"
fi
