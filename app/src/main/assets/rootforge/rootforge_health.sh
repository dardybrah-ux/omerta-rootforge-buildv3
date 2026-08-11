#!/data/data/com.termux/files/usr/bin/bash
set +e
GROUP="${2:-${1:-all}}"
[ "$1" = "--group" ] || GROUP="${1:-all}"

status() {
  local name="$1" cmd="$2" group="$3"
  [ "$GROUP" = "all" ] || [ "$GROUP" = "$group" ] || return 0
  if command -v "$cmd" >/dev/null 2>&1; then
    printf '%-24s %-11s %-12s %s\n' "$name" "INSTALLED" "$group" "$(command -v "$cmd")"
  else
    printf '%-24s %-11s %-12s %s\n' "$name" "MISSING" "$group" "-"
  fi
}

printf '%-24s %-11s %-12s %s\n' TOOL STATUS GROUP PATH
printf '%-24s %-11s %-12s %s\n' ------------------------ ----------- ------------ ----------------
status adb adb android
status fastboot fastboot android
status aapt aapt apk
status aapt2 aapt2 apk
status apksigner apksigner apk
status zipalign zipalign apk
status apktool apktool apk
status jadx jadx apk
status bundletool bundletool apk
status scrcpy scrcpy android
status ffmpeg ffmpeg android
status avbtool avbtool avb
status simg2img simg2img avb
status img2simg img2simg avb
status lpunpack lpunpack firmware
status lpmake lpmake firmware
status unpackbootimg unpackbootimg boot
status dtc dtc boot
status cpio cpio boot
status lz4 lz4 boot
status zstd zstd firmware
status brotli brotli firmware
status 7z 7z firmware
status mtk mtk mtk
status edl edl qcom
status heimdall heimdall samsung
status rkdeveloptool rkdeveloptool rockchip
status irecovery irecovery apple
status idevice_id idevice_id apple
status ideviceinfo ideviceinfo apple
status idevicepair idevicepair apple
status idevicebackup2 idevicebackup2 apple
status ideviceinstaller ideviceinstaller apple
status idevicerestore idevicerestore apple
status iproxy iproxy apple
status nmap nmap network
status ncat ncat network
status nc nc network
status openssl openssl network
status curl curl network
status dig dig network
status whois whois network
status tcpdump tcpdump network
status termux-bluetooth-scaninfo termux-bluetooth-scaninfo bluetooth
status python python serial
status file file binary
status strings strings binary
status readelf readelf binary
status objdump objdump binary
status xxd xxd binary
status binwalk binwalk binary
status radare2 r2 binary
status testdisk testdisk recovery
status photorec photorec recovery
status ddrescue ddrescue recovery
status parted parted recovery
status git git dev
status javac javac dev
status gradle gradle dev
status clang clang dev
status cmake cmake dev
status node node dev
status cargo cargo dev
status ninja ninja dev
status meson meson dev
