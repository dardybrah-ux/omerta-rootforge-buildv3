#!/data/data/com.termux/files/usr/bin/bash
set +e
printf '=== ROOTFORGE DEVICE PROFILER ===\n'
printf 'Date: %s\n\n' "$(date)"
printf '%-24s %s\n' "Local manufacturer" "$(getprop ro.product.manufacturer 2>/dev/null)"
printf '%-24s %s\n' "Local model" "$(getprop ro.product.model 2>/dev/null)"
printf '%-24s %s\n' "Local device" "$(getprop ro.product.device 2>/dev/null)"
printf '%-24s %s\n' "Local SoC" "$(getprop ro.soc.manufacturer 2>/dev/null) $(getprop ro.soc.model 2>/dev/null)"
printf '%-24s %s\n' "Android" "$(getprop ro.build.version.release 2>/dev/null)"
printf '%-24s %s\n' "Security patch" "$(getprop ro.build.version.security_patch 2>/dev/null)"
printf '%-24s %s\n' "Slot" "$(getprop ro.boot.slot_suffix 2>/dev/null)"
printf '%-24s %s\n' "Verified boot" "$(getprop ro.boot.verifiedbootstate 2>/dev/null)"
printf '\n=== ATTACHED ADB TARGETS ===\n'
adb devices -l 2>&1
printf '\n=== ATTACHED FASTBOOT TARGETS ===\n'
fastboot devices 2>&1
printf '\n=== USB ===\n'
command -v termux-usb >/dev/null && termux-usb -l 2>&1
command -v lsusb >/dev/null && lsusb 2>&1
