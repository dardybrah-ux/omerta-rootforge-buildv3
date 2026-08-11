package com.omerta.rootforge.ui.screens.help

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.omerta.rootforge.core.TermuxBridgeManager
import com.omerta.rootforge.ui.components.OmertaScaffold
import com.omerta.rootforge.ui.components.ConsolePanel
import kotlinx.coroutines.launch

private data class HelpEntry(
    val name: String,
    val category: String,
    val purpose: String,
    val requires: String,
    val use: String,
    val troubleshoot: String,
)

private val entries = listOf(
    HelpEntry(
        "Native ROOTFORGE",
        "Core",
        "Local diagnostics, firmware vault, USB awareness, access management and self-flash preparation.",
        "Android app permissions; root only for privileged local operations.",
        "Use native features first. ROOTFORGE falls back to Termux where appropriate.",
        "If a native operation fails, check Access Center, USB permission, storage and root status.",
    ),
    HelpEntry(
        "Termux Bridge",
        "Core",
        "Runs CLI engines from ROOTFORGE and returns stdout/stderr to the app.",
        "Termux installed, RUN_COMMAND granted, allow-external-apps=true.",
        "Access -> Test Bridge should show exit=0 / ROOTFORGE_TERMUX_OK.",
        "Permission denied: grant RUN_COMMAND. Service blocked: verify allow-external-apps=true and restart Termux.",
    ),
    HelpEntry(
        "ADB",
        "Android",
        "Diagnostics, shell, package management, file transfer, screenshots, bugreports and authorized logical extraction.",
        "USB debugging enabled and this host already authorized.",
        "Android Tools -> ADB or Professional Workbench -> Detect ADB.",
        "unauthorized: unlock target and accept RSA prompt. offline: reconnect USB and restart adb server.",
    ),
    HelpEntry(
        "Fastboot",
        "Android",
        "Bootloader-mode device information, slot management and supported flashing operations.",
        "Target in fastboot/bootloader mode; unlocked bootloader for protected writes.",
        "Android Tools -> Fastboot.",
        "No device: verify cable/OTG and target mode. Locked bootloader: protected flashing remains blocked.",
    ),
    HelpEntry(
        "MTKClient",
        "Android / MediaTek",
        "MediaTek BROM/preloader diagnostics, partition operations and supported service workflows.",
        "Compatible MediaTek device, correct USB mode and functional Termux USB access.",
        "Android Tools -> MTK.",
        "No handshake: verify chipset, cable, BROM/preloader mode and USB ownership. Some devices require vendor-specific handling.",
    ),
    HelpEntry(
        "EDL",
        "Android / Qualcomm",
        "Qualcomm Sahara/Firehose/9008 diagnostics and supported partition servicing.",
        "Compatible Qualcomm device in EDL and a suitable loader when required.",
        "Android Tools -> EDL after the engine is installed.",
        "Loader/firehose errors usually mean an incompatible programmer or unsupported target. Do not guess-write partitions.",
    ),
    HelpEntry(
        "Heimdall",
        "Android / Samsung",
        "Samsung Download Mode / Odin-protocol diagnostics and PIT-aware flashing where supported.",
        "A compatible Heimdall build and Samsung device in Download Mode.",
        "Android Tools -> Samsung / Heimdall.",
        "If marked MISSING, this Termux/Android environment does not currently have a working Heimdall CLI.",
    ),
    HelpEntry(
        "Firmware Vault",
        "Firmware",
        "Imports firmware/images into app-private storage and records SHA-256 hashes.",
        "File picker access.",
        "Firmware tab -> Import.",
        "Import failure: verify free storage and that Android can open the selected URI.",
    ),
    HelpEntry(
        "Self Flash",
        "Android / Root",
        "Backs up and writes verified boot-family images on the device running ROOTFORGE.",
        "Existing authorized root access and a valid target image.",
        "Android -> Self Flash -> Verify + Prepare -> Backup -> explicit Flash confirmation.",
        "Root not granted: approve ROOTFORGE in Magisk/KernelSU/APatch. Locked/unrooted devices cannot self-grant root.",
    ),
    HelpEntry(
        "libimobiledevice",
        "Apple",
        "Pairing, device info, backups, diagnostics, logs, screenshots and app/service utilities for iPhone/iPad.",
        "Apple device connected and trusted where normal-mode access requires pairing.",
        "iOS tab and Professional Workbench.",
        "No device: check USB mode, trust status and usbmux transport. Pair errors can require reconnecting and trusting again.",
    ),
    HelpEntry(
        "irecovery",
        "Apple",
        "Recovery/DFU/iBoot detection and recovery-mode commands.",
        "Working libirecovery build and Apple device in Recovery/DFU.",
        "iOS -> Recovery / DFU or Exit Recovery.",
        "MISSING means the Termux build is not installed yet. Device not found: verify recovery/DFU mode and USB handoff.",
    ),
    HelpEntry(
        "idevicerestore",
        "Apple",
        "Supported IPSW update/restore workflows.",
        "Working Apple USB stack, compatible device and Apple-signed firmware for normal restores.",
        "iOS -> IPSW Restore Engine / Capabilities.",
        "Signing/TSS or device-mode errors must be resolved before restore. An unsigned IPSW is not made installable by ROOTFORGE.",
    ),
    HelpEntry(
        "scrcpy",
        "Repair / Mirror",
        "Mirrors and controls an Android device with an already-authorized ADB connection.",
        "ADB authorization; a GUI display such as Termux:X11 for on-phone viewing.",
        "Professional Workbench -> Mirror Check.",
        "If ADB is unauthorized, mirroring cannot bypass the target lock screen or RSA authorization.",
    ),
    HelpEntry(
        "Logical Extraction",
        "Repair / Forensics",
        "Copies accessible shared storage and creates SHA-256 manifests for repair or evidence handling.",
        "Authorized ADB or normal iOS backup access.",
        "Professional Workbench -> Extract Shared Data or iOS Backup.",
        "Protected app/credential storage is not bypassed. If access is denied, obtain legitimate unlock/root/backup authorization.",
    ),
    HelpEntry(
        "APK Analysis",
        "Pentest",
        "Package inventory, APK pull, signatures/resources/decompilation and runtime app testing.",
        "Authorized app/device and tools such as aapt2, apksigner, jadx, apktool, Frida or objection.",
        "Professional Workbench -> APK / App Security Analysis.",
        "Tool MISSING: install the engine first. Runtime instrumentation can be blocked by app/OS hardening.",
    ),
    HelpEntry(
        "Network Testing",
        "Pentest",
        "Connectivity and light service inventory against explicitly authorized hosts.",
        "Network access and tools such as nmap/mitmproxy.",
        "Professional Workbench -> Network / Mobile Pentest Utilities.",
        "Timeouts commonly mean routing/firewall issues. Confirm scope and target before scanning.",
    ),
    HelpEntry(
        "USB / OTG",
        "Core",
        "Enumerates attached USB devices and coordinates Android USB permission.",
        "USB host-capable phone, OTG adapter/cable and Android USB permission.",
        "Android -> USB / OTG Inspector or Professional Workbench -> USB Inventory.",
        "Nothing detected: test cable, power requirements and OTG support. CLI tools may need Termux USB handoff.",
    ),
    HelpEntry(
        "AVB / vbmeta",
        "Firmware",
        "Inspects Android Verified Boot metadata, descriptors and rollback-related information before firmware work.",
        "avbtool or equivalent inspection engine.",
        "Use read-only inspection before flashing vbmeta or boot-family images.",
        "Verification mismatch means the image set may not belong together. Do not disable verification as a generic fix.",
    ),
    HelpEntry(
        "Dynamic Partitions",
        "Firmware",
        "Inspects super images, logical partitions and A/B layouts.",
        "lpdump/lpunpack/lpmake family when available.",
        "Use the partition laboratory before changing super/logical partition content.",
        "Size/layout errors indicate a mismatched image or partition plan. Recheck device firmware and target sizes.",
    ),
    HelpEntry(
        "Boot Image Workshop",
        "Firmware",
        "Inspects boot, init_boot and vendor_boot images and their ramdisk/header metadata.",
        "mkbootimg/unpack_bootimg or MagiskBoot-compatible engine.",
        "Inspect first, preserve an original copy, then patch/repack only when required.",
        "Wrong header/partition type can make a device unbootable. Match the exact device and Android generation.",
    ),
    HelpEntry(
        "External Flash Center",
        "Flash / Repair",
        "Turns the ROOTFORGE phone into a portable OTG flash station for authorized Android and Apple servicing.",
        "Compatible target mode, Termux bridge, matching engine and staged firmware.",
        "Home -> Portable Flash Station. Select engine -> Detect -> lock target -> stage firmware -> Preflight -> explicit confirmation -> execute.",
        "Missing engine: use Install + Configure Tools. Multiple ADB/Fastboot devices require the exact serial. Critical partitions stay interlocked unless Expert Mode is enabled.",
    ),
    HelpEntry(
        "Offline / Online Mode",
        "Core",
        "Keeps local diagnostics, flashing, hashing, extraction, ADB/Fastboot and already-installed Termux engines usable without a network.",
        "Required engines and firmware must already exist locally for offline use.",
        "Home -> Runtime Mode. Choose Offline to force local operation or Online/Auto to permit network-dependent features.",
        "Downloads and tool updates require a working network; local tools do not.",
    ),
    HelpEntry(
        "Tool Setup / Installer",
        "Core / Setup",
        "Installs, repairs, configures and health-checks ROOTFORGE command-line engines through the Termux bridge.",
        "Termux installed, RUN_COMMAND permission and allow-external-apps=true. Package/source installation requires internet.",
        "Home -> Install + Configure Tools. Configure Bridge first, then individual installers or Install / Repair All.",
        "If a tool build fails, use Copy Log or Save Log from the Installer Console and repair that engine without flashing a device.",
    ),
    HelpEntry(
        "Operation Reports",
        "Forensics / Repair",
        "Collects device properties, battery/storage state, package inventory, logs and hashes for reproducible service records.",
        "Authorized device connection.",
        "Professional Workbench -> Report / Bugreport.",
        "If a command is denied, the report records the failure rather than fabricating the missing data.",
    ),
)

@Composable
fun HelpCenterScreen(navController: NavHostController) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val bridge = remember { TermuxBridgeManager(context) }
    val scope = rememberCoroutineScope()

    var query by remember { mutableStateOf("") }
    var output by remember { mutableStateOf("Use search to find a tool or problem.") }
    var busy by remember { mutableStateOf(false) }

    val filtered = remember(query) {
        if (query.isBlank()) entries
        else {
            val q = query.trim().lowercase()
            entries.filter {
                listOf(
                    it.name,
                    it.category,
                    it.purpose,
                    it.requires,
                    it.use,
                    it.troubleshoot,
                ).any { field -> field.lowercase().contains(q) }
            }
        }
    }

    OmertaScaffold(navController, "Tools + Troubleshooting") { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(12.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Search tools / errors") },
                placeholder = { Text("ADB unauthorized, irecovery, root, USB...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Button(
                enabled = !busy,
                onClick = {
                    scope.launch {
                        busy = true
                        val cmd =
                            "echo '=== ROOTFORGE SYSTEM HEALTH ==='; " +
                                "echo \"Date: \$(date -Is)\"; " +
                                "echo; echo 'Bridge: OK'; " +
                                "echo; echo 'Tools:'; " +
                                "for x in adb fastboot mtk edl heimdall irecovery idevice_id ideviceinfo " +
                                "idevicepair idevicebackup2 ideviceinstaller idevicerestore termux-usb " +
                                "scrcpy nmap mitmproxy frida frida-ps objection jadx apktool aapt2 apksigner; do " +
                                "printf '%-18s' \"\$x\"; command -v \"\$x\" || echo MISSING; done; " +
                                "echo; echo 'USB:'; termux-usb -l 2>&1 || true; " +
                                "echo; echo 'ADB:'; adb devices -l 2>&1 || true; " +
                                "echo; echo 'Fastboot:'; fastboot devices 2>&1 || true"
                        val r = bridge.run(cmd, 300_000L)
                        output = "SYSTEM HEALTH\nexit=${r.exitCode}\n${r.combined}"
                        busy = false
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (busy) "Running health check..." else "Run Full System Health Check")
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(filtered, key = { it.name }) { entry ->
                    HelpCard(entry)
                }
            }

            ConsolePanel(
                text = output,
                title = "Health Console",
            )
        }
    }
}

@Composable
private fun HelpCard(entry: HelpEntry) {
    var expanded by remember { mutableStateOf(false) }

    Card(
        onClick = { expanded = !expanded },
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Text(entry.name, style = MaterialTheme.typography.titleMedium)
            Text(entry.category, style = MaterialTheme.typography.labelMedium)
            Text(entry.purpose, style = MaterialTheme.typography.bodySmall)

            if (expanded) {
                HorizontalDivider()
                Text("Requires", style = MaterialTheme.typography.labelLarge)
                Text(entry.requires, style = MaterialTheme.typography.bodySmall)
                Text("How to use", style = MaterialTheme.typography.labelLarge)
                Text(entry.use, style = MaterialTheme.typography.bodySmall)
                Text("Troubleshooting", style = MaterialTheme.typography.labelLarge)
                Text(entry.troubleshoot, style = MaterialTheme.typography.bodySmall)
            } else {
                Text("Tap for usage + troubleshooting", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
