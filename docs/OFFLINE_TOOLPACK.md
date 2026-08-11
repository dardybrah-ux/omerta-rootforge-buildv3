# ROOTFORGE v2.3.4 Embedded Offline Toolpack

The release APK embeds an aarch64 Termux toolpack generated during CI.
It also embeds the official GitHub-distribution Termux and Termux:API APKs and
exports copies to `Download/ROOTFORGE/Companions/` on first launch so they can
be reinstalled without another download. Android still requires the user to
confirm APK installation.

On first use, ROOTFORGE:
1. checks for Termux and the `RUN_COMMAND` bridge permission;
2. streams the embedded archive over loopback only (`127.0.0.1`) into Termux;
3. installs the embedded `.deb` dependency closure without network downloads;
4. seeds MTK, Qualcomm EDL, Samsung Heimdall, Rockchip, Spreadtrum/Unisoc,
   Amlogic pyamlboot, and Apple/libimobiledevice source trees;
5. builds/configures compatible vendor tools locally;
6. retains the offline pack under `~/.rootforge/offline/` for repair/reinstall;
7. writes `~/.rootforge/state/offline-v2.3.4.ok` when configuration completes.

The pack deliberately does not include VPN functionality.

Network/security utilities are for diagnostics and authorized testing only.
