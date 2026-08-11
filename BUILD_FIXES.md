# OMERTA ROOTFORGE build-ready fixes

This package was repaired for the Termux/Gradle build path.

## Changes

- Removed invalid `android.permission.USB_PERMISSION` manifest declaration.
- Removed invalid/unused CAMERA permission merger entry.
- Removed duplicate Hilt binding path for `BackendPreferences` by keeping the explicit Hilt provider and removing constructor injection from that class.
- Removed the unnecessary unqualified `Context` provider from `AppModule`.
- Fixed USB device lookup: Android `UsbManager.deviceList` is keyed by device name, not numeric `deviceId`; permission/open operations now resolve by the actual device ID value.
- Removed empty malformed brace-named directories from the source tree.
- Added `scripts/build-termux.sh`, which configures Android SDK API 36, `local.properties`, Termux-native `aapt2`, Gradle, and copies the debug APK to `~/storage/downloads/OMERTA-ROOTFORGE.apk`.

## Validation performed here

- Python backend modules compile with `compileall`.
- All backend JSON data files parse successfully.
- AndroidManifest.xml and USB device-filter XML parse successfully.
- Gradle/Kotlin source was inspected for project-level configuration and DI/manifest issues.

A full Android APK compilation was not performed in this environment because it does not contain the Android SDK toolchain. Run `bash scripts/build-termux.sh` inside Termux to perform the real Gradle build.
