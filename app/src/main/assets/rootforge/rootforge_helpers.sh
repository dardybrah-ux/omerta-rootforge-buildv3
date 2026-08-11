#!/data/data/com.termux/files/usr/bin/bash
set +e

one_adb_serial() {
  adb devices | awk 'NR>1 && $2=="device"{print $1}'
}

rootforge-adb-one() {
  local serials=( $(one_adb_serial) )
  [ ${#serials[@]} -eq 1 ] || { echo "Need exactly one authorized ADB target; found ${#serials[@]}"; adb devices -l; return 2; }
  adb -s "${serials[0]}" $1
}

rootforge-adb-profile() {
  local s=( $(one_adb_serial) )
  [ ${#s[@]} -eq 1 ] || { echo "Need exactly one authorized ADB target"; adb devices -l; return 2; }
  for p in ro.product.manufacturer ro.product.model ro.product.device ro.product.board ro.hardware ro.soc.manufacturer ro.soc.model ro.build.fingerprint ro.build.version.release ro.build.version.security_patch ro.boot.slot_suffix ro.boot.verifiedbootstate ro.boot.flash.locked ro.boot.hardware.sku; do
    printf '%-30s %s\n' "$p" "$(adb -s "${s[0]}" shell getprop "$p" 2>/dev/null | tr -d '\r')"
  done
}

rootforge-fastboot-getvar() {
  local s=( $(fastboot devices | awk '{print $1}') )
  [ ${#s[@]} -eq 1 ] || { echo "Need exactly one fastboot target"; fastboot devices; return 2; }
  fastboot -s "${s[0]}" getvar all 2>&1
}

rootforge-oem-profile() {
  local oem="${1:-generic}"
  echo "=== OEM PROFILE: $oem ==="
  rootforge-adb-profile
  if [ "$oem" = tcl ]; then rootforge-tcl-route; fi
}

rootforge-tcl-route() {
  local s=( $(one_adb_serial) )
  [ ${#s[@]} -eq 1 ] || { echo "Need exactly one authorized ADB target"; adb devices -l; return 2; }
  local mfg model dev socm soc hw text
  mfg=$(adb -s "${s[0]}" shell getprop ro.product.manufacturer | tr -d '\r')
  model=$(adb -s "${s[0]}" shell getprop ro.product.model | tr -d '\r')
  dev=$(adb -s "${s[0]}" shell getprop ro.product.device | tr -d '\r')
  socm=$(adb -s "${s[0]}" shell getprop ro.soc.manufacturer | tr -d '\r')
  soc=$(adb -s "${s[0]}" shell getprop ro.soc.model | tr -d '\r')
  hw=$(adb -s "${s[0]}" shell getprop ro.hardware | tr -d '\r')
  text=$(printf '%s %s %s' "$socm" "$soc" "$hw" | tr '[:upper:]' '[:lower:]')
  echo "Manufacturer: $mfg"
  echo "Model:        $model"
  echo "Device:       $dev"
  echo "SoC:          $socm $soc"
  case "$text" in
    *mediatek*|*mt[0-9]*) echo "Service route: MediaTek / MTK engine" ;;
    *qualcomm*|*qcom*|*sm[0-9]*|*msm*) echo "Service route: Qualcomm / Fastboot + EDL diagnostics" ;;
    *unisoc*|*spreadtrum*|*ums[0-9]*|*sc[0-9]*) echo "Service route: Unisoc / Spreadtrum diagnostics" ;;
    *) echo "Service route: Generic Android ADB/Fastboot; inspect USB IDs for chipset service mode" ;;
  esac
}

rootforge-tcl-preflight() {
  echo "=== TCL FIRMWARE MATCH PREFLIGHT ==="
  rootforge-adb-profile
  echo
  echo "Match model, codename/device, hardware SKU, region/carrier build, bootloader generation, slot layout and Android build before flashing."
}

rootforge-chipset-usb() {
  local kind="${1:-all}"
  echo "=== USB CHIPSET DETECTION: $kind ==="
  command -v termux-usb >/dev/null && termux-usb -l 2>&1
  command -v lsusb >/dev/null && lsusb 2>&1
  echo
  echo "Common hints: Qualcomm 05c6:* (including 9008 modes), MediaTek 0e8d:*, Rockchip 2207:*, Spreadtrum/Unisoc often 1782:*; OEMs may use additional IDs."
}

rootforge-engine-status() {
  case "${1:-}" in
    mtk) command -v mtk && mtk --help 2>&1 | head -35 || echo "mtkclient missing" ;;
    edl|qcom) command -v edl && edl --help 2>&1 | head -35 || echo "EDL client missing" ;;
    unisoc) for x in spd_dump spreadtrum_tool researchdownload; do command -v "$x" && "$x" --help 2>&1 | head -20; done; echo "Unisoc tooling varies by host/platform; detection remains available." ;;
    rockchip) command -v rkdeveloptool && rkdeveloptool ld 2>&1 || echo "rkdeveloptool missing" ;;
    amlogic) for x in aml-flash-tool update; do command -v "$x" && echo "$x: $(command -v "$x")"; done; echo "Amlogic USB tooling varies by Termux/device." ;;
  esac
}

rootforge-firehose-check() {
  local d="${1:-.}"
  find "$d" -maxdepth 2 -type f \( -iname 'prog*firehose*.mbn' -o -iname 'prog*firehose*.elf' -o -iname 'rawprogram*.xml' -o -iname 'patch*.xml' \) -print 2>/dev/null
}

rootforge-apple-profile() {
  command -v idevice_id >/dev/null && { echo "Normal-mode iOS:"; idevice_id -l; }
  command -v irecovery >/dev/null && { echo; echo "Recovery/DFU query:"; irecovery -q 2>&1; }
  command -v lsusb >/dev/null && { echo; lsusb | grep -i -E 'Apple|05ac:' || true; }
}

rootforge-idevice-pair() {
  command -v idevicepair >/dev/null || { echo "idevicepair missing"; return 1; }
  local ids=( $(idevice_id -l 2>/dev/null) )
  [ ${#ids[@]} -eq 1 ] || { echo "Need exactly one normal-mode iOS target"; idevice_id -l; return 2; }
  idevicepair -u "${ids[0]}" validate 2>&1
}

rootforge-partition-profile() {
  local s=( $(one_adb_serial) )
  [ ${#s[@]} -eq 1 ] || { echo "Need exactly one authorized ADB target"; adb devices -l; return 2; }
  adb -s "${s[0]}" shell 'echo slot=$(getprop ro.boot.slot_suffix); echo super=$(getprop ro.boot.dynamic_partitions); ls -l /dev/block/by-name 2>/dev/null || ls -l /dev/block/bootdevice/by-name 2>/dev/null' 2>&1
}

rootforge-repair-diag() {
  local s=( $(one_adb_serial) )
  [ ${#s[@]} -eq 1 ] || { echo "Need exactly one authorized ADB target"; adb devices -l; return 2; }
  echo "=== BATTERY ==="; adb -s "${s[0]}" shell dumpsys battery 2>&1
  echo "=== STORAGE ==="; adb -s "${s[0]}" shell df -h 2>&1
  echo "=== MEMORY ==="; adb -s "${s[0]}" shell cat /proc/meminfo 2>&1 | head -12
  echo "=== THERMAL ==="; adb -s "${s[0]}" shell dumpsys thermalservice 2>&1 | head -80
}

rootforge-local-diag() {
  getprop ro.product.manufacturer; getprop ro.product.model; uname -a; df -h; cat /proc/meminfo | head -12
}

rootforge-usb-watch() {
  if [ "${1:-}" = "--once" ]; then rootforge-chipset-usb all; return; fi
  while :; do clear; date; rootforge-chipset-usb all; sleep 2; done
}

rootforge-apk-help() {
  cat <<'TXT'
APK inspection examples:
  aapt dump badging app.apk
  apksigner verify --verbose --print-certs app.apk
  jadx app.apk
  apktool d app.apk
AAB inspection:
  bundletool dump manifest --bundle app.aab
TXT
}

rootforge-log-help() {
  cat <<'TXT'
Safe collection examples:
  adb logcat -d > logcat.txt
  adb shell dumpsys dropbox > dropbox.txt
  adb bugreport ROOTFORGE-bugreport.zip
TXT
}

rootforge-network-help() {
  cat <<'TXT'
Authorized diagnostic examples:
  openssl s_client -connect example.com:443 -servername example.com
  curl -I https://example.com
  dig example.com
  nmap -sT <host-you-own-or-are-authorized-to-test>
TXT
}

rootforge-backup-help() {
  cat <<'TXT'
Back up before service work. Prefer read-only metadata and OEM-supported backups first.
  adb bugreport report.zip
  adb shell pm list packages -f > packages.txt
  idevicebackup2 backup ./ios-backup
Raw partition imaging requires explicit ownership/authorization, root/service access and exact target verification.
TXT
}


rootforge-hash() {
  [ "$#" -gt 0 ] || { echo "Usage: rootforge-hash <file> [file...]"; return 2; }
  local vault="$HOME/.rootforge/hash-vault.tsv"
  mkdir -p "$(dirname "$vault")"
  for f in "$@"; do
    [ -f "$f" ] || { echo "Missing file: $f"; continue; }
    local sha256 sha512 md5 size
    sha256=$(sha256sum "$f" | awk '{print $1}')
    sha512=$(sha512sum "$f" | awk '{print $1}')
    md5=$(md5sum "$f" | awk '{print $1}')
    size=$(wc -c < "$f" | tr -d ' ')
    printf '%s\t%s\t%s\t%s\t%s\t%s\n' "$(date -Iseconds)" "$size" "$sha256" "$sha512" "$md5" "$f" | tee -a "$vault"
  done
  echo "Hash Vault: $vault"
}

rootforge-firmware-inspect() {
  local f="${1:-}"
  [ -f "$f" ] || { echo "Usage: rootforge-firmware-inspect <firmware-file>"; return 2; }
  echo "=== FIRMWARE INSPECTOR ==="
  file "$f" 2>/dev/null || true
  rootforge-hash "$f"
  echo
  echo "=== CONTENTS ==="
  case "${f,,}" in
    *.zip) unzip -l "$f" | head -200 ;;
    *.tar|*.tar.md5|*.tgz|*.tar.gz|*.tar.xz) tar -tf "$f" 2>/dev/null | head -200 ;;
    *.7z|*.rar) 7z l "$f" 2>/dev/null | head -200 ;;
    *) echo "No archive lister selected; use file/xxd/strings or OEM-specific parser." ;;
  esac
  echo
  echo "=== SERVICE FILE HINTS ==="
  strings "$f" 2>/dev/null | grep -E -i -m 80 'boot\.img|init_boot|vendor_boot|vbmeta|super\.img|payload\.bin|rawprogram|patch[0-9]*\.xml|firehose|preloader|scatter|PAC|BL_|AP_|CP_|CSC_' || true
}

rootforge-firmware-match() {
  local f="${1:-}"
  [ -f "$f" ] || { echo "Usage: rootforge-firmware-match <firmware-file>"; return 2; }
  local s=( $(one_adb_serial) )
  [ ${#s[@]} -eq 1 ] || { echo "Need exactly one authorized ADB target"; adb devices -l; return 2; }
  local model dev board sku fn low
  model=$(adb -s "${s[0]}" shell getprop ro.product.model | tr -d '\r')
  dev=$(adb -s "${s[0]}" shell getprop ro.product.device | tr -d '\r')
  board=$(adb -s "${s[0]}" shell getprop ro.product.board | tr -d '\r')
  sku=$(adb -s "${s[0]}" shell getprop ro.boot.hardware.sku | tr -d '\r')
  fn=$(basename "$f")
  low=$(printf '%s' "$fn" | tr '[:upper:]' '[:lower:]')
  echo "Device model : $model"
  echo "Device code  : $dev"
  echo "Board        : $board"
  echo "Hardware SKU : $sku"
  echo "Firmware file: $fn"
  local matched=0
  for token in "$model" "$dev" "$board" "$sku"; do
    [ -n "$token" ] || continue
    if printf '%s' "$low" | grep -qiF "$(printf '%s' "$token" | tr '[:upper:]' '[:lower:]')"; then
      echo "MATCH HINT: filename contains '$token'"
      matched=1
    fi
  done
  [ "$matched" -eq 1 ] || echo "WARNING: no model/codename/SKU token was found in the filename. This is not proof of incompatibility, but manual firmware verification is required."
  echo "ROOTFORGE never treats filename matching alone as authorization to flash."
}

rootforge-backup-snapshot() {
  local s=( $(one_adb_serial) )
  [ ${#s[@]} -eq 1 ] || { echo "Need exactly one authorized ADB target"; adb devices -l; return 2; }
  local out="$HOME/.rootforge/backups/${s[0]}-$(date +%Y%m%d-%H%M%S)"
  mkdir -p "$out"
  adb -s "${s[0]}" shell getprop > "$out/getprop.txt" 2>&1
  adb -s "${s[0]}" shell dumpsys battery > "$out/battery.txt" 2>&1
  adb -s "${s[0]}" shell df -h > "$out/storage.txt" 2>&1
  adb -s "${s[0]}" shell pm list packages -f > "$out/packages.txt" 2>&1
  adb -s "${s[0]}" shell 'ls -l /dev/block/by-name 2>/dev/null || ls -l /dev/block/bootdevice/by-name 2>/dev/null' > "$out/partitions.txt" 2>&1
  sha256sum "$out"/* > "$out/SHA256SUMS.txt" 2>/dev/null || true
  echo "Snapshot saved: $out"
}

rootforge-session-log() {
  local dir="$HOME/.rootforge/logs"
  mkdir -p "$dir"
  if [ "${1:-}" = "--tail" ]; then
    local latest
    latest=$(ls -1t "$dir"/*.log 2>/dev/null | head -1)
    [ -n "$latest" ] && tail -120 "$latest" || echo "No session log yet"
  else
    ls -lh "$dir" 2>/dev/null || true
  fi
}
