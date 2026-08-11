#!/data/data/com.termux/files/usr/bin/bash
set -euo pipefail

PROJECT="$(cd "$(dirname "$0")/.." && pwd)"
SDK="${ANDROID_HOME:-$HOME/android-sdk}"
OUT="$HOME/storage/downloads/OMERTA-ROOTFORGE.apk"

pkg update -y
pkg install -y openjdk-17 wget unzip zip aapt aapt2 apksigner android-tools git

export ANDROID_HOME="$SDK"
export ANDROID_SDK_ROOT="$SDK"
mkdir -p "$SDK"

if [ ! -f "$SDK/platforms/android-36/android.jar" ]; then
  TOOLSREV="13114758"
  ZIP="$HOME/commandlinetools.zip"
  TMP="$HOME/.rootforge-cmdline-tools"
  rm -rf "$TMP" "$SDK/cmdline-tools/latest"
  mkdir -p "$TMP" "$SDK/cmdline-tools/latest"
  wget -O "$ZIP" "https://dl.google.com/android/repository/commandlinetools-linux-${TOOLSREV}_latest.zip"
  unzip -q -o "$ZIP" -d "$TMP"
  cp -a "$TMP/cmdline-tools/." "$SDK/cmdline-tools/latest/"
  SDKMANAGER="$SDK/cmdline-tools/latest/bin/sdkmanager"
  chmod +x "$SDKMANAGER"
  yes | bash "$SDKMANAGER" --sdk_root="$SDK" --licenses || true
  yes | bash "$SDKMANAGER" --sdk_root="$SDK" "platforms;android-36" || true
fi

if [ ! -f "$SDK/platforms/android-36/android.jar" ]; then
  echo "ERROR: Android API 36 SDK was not installed at $SDK/platforms/android-36/android.jar" >&2
  exit 1
fi

cd "$PROJECT"
printf 'sdk.dir=%s\n' "$SDK" > local.properties
AAPT2="$PREFIX/bin/aapt2"
sed -i '/android\.aapt2FromMavenOverride=/d' gradle.properties
printf '\nandroid.aapt2FromMavenOverride=%s\n' "$AAPT2" >> gradle.properties
chmod 700 gradlew
bash ./gradlew clean assembleDebug --no-daemon --stacktrace
APK="$(find app/build/outputs/apk/debug -type f -name '*.apk' | head -n1)"
[ -n "$APK" ] || { echo "ERROR: APK not found" >&2; exit 1; }
cp -f "$APK" "$OUT"
apksigner verify --verbose "$OUT" || true
echo "APK: $OUT"
