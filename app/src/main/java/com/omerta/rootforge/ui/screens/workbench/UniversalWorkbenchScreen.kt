package com.omerta.rootforge.ui.screens.workbench

import android.util.Base64
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.omerta.rootforge.core.TermuxBridgeManager
import com.omerta.rootforge.ui.components.OmertaScaffold
import com.omerta.rootforge.ui.navigation.Screen
import kotlinx.coroutines.launch

private data class WorkbenchAction(
    val title: String,
    val description: String,
    val command: String,
    val confirmation: Boolean = false,
)

private data class WorkbenchGroup(
    val name: String,
    val actions: List<WorkbenchAction>,
)

private val workbenchGroups = listOf(
    WorkbenchGroup("Device Profiler", listOf(
        WorkbenchAction("Full device profile", "Model, codename, SoC, build, AVB, slot and attached-target summary", "rootforge-profile"),
        WorkbenchAction("USB watcher snapshot", "Current USB/OTG enumeration and service-mode hints", "rootforge-usb-watch --once"),
        WorkbenchAction("Capability matrix", "Installed / missing / unsupported tool matrix", "rootforge-health"),
    )),
    WorkbenchGroup("Android / ADB", listOf(
        WorkbenchAction("ADB devices", "List attached Android targets with product/model/transport", "adb devices -l"),
        WorkbenchAction("ADB properties", "Read model, build, SoC, security patch and boot properties", "rootforge-adb-profile"),
        WorkbenchAction("ADB bugreport hint", "Show the exact bugreport command without running a long capture", "printf '%s\\n' 'adb bugreport ROOTFORGE-bugreport.zip'"),
        WorkbenchAction("Reboot recovery", "Reboot the selected ADB target to recovery", "rootforge-adb-one 'reboot recovery'", true),
        WorkbenchAction("Reboot bootloader", "Reboot the selected ADB target to bootloader", "rootforge-adb-one 'reboot bootloader'", true),
    )),
    WorkbenchGroup("Fastboot / AVB", listOf(
        WorkbenchAction("Fastboot devices", "List fastboot targets", "fastboot devices"),
        WorkbenchAction("Fastboot variables", "Read getvar all from a single attached fastboot target", "rootforge-fastboot-getvar"),
        WorkbenchAction("AVB tools", "Check avbtool, boot-image and sparse-image utilities", "rootforge-health --group avb"),
    )),
    WorkbenchGroup("Samsung", listOf(
        WorkbenchAction("Heimdall detect", "Detect Samsung Download Mode device", "command -v heimdall >/dev/null && heimdall detect || echo 'Heimdall not installed'"),
        WorkbenchAction("Samsung ADB profile", "Read Samsung model, CSC/build and boot properties where exposed", "rootforge-oem-profile samsung"),
        WorkbenchAction("Firmware archive tools", "Check tar/lz4/7z/hash tools used for BL/AP/CP/CSC inspection", "rootforge-health --group samsung"),
    )),
    WorkbenchGroup("TCL", listOf(
        WorkbenchAction("TCL device profile", "Detect TCL/Alcatel model, codename, SoC, carrier/region and service route", "rootforge-oem-profile tcl"),
        WorkbenchAction("TCL chipset route", "Classify attached TCL target as MediaTek, Qualcomm, Unisoc or generic Android", "rootforge-tcl-route"),
        WorkbenchAction("TCL firmware preflight", "Show exact model/slot/AVB/build identifiers for firmware matching", "rootforge-tcl-preflight"),
    )),
    WorkbenchGroup("MediaTek", listOf(
        WorkbenchAction("MTK engine", "mtkclient version/help and USB readiness", "rootforge-engine-status mtk"),
        WorkbenchAction("MTK USB detection", "USB IDs and preloader/BROM hints only; no write operation", "rootforge-chipset-usb mtk"),
    )),
    WorkbenchGroup("Qualcomm / EDL", listOf(
        WorkbenchAction("EDL engine", "Qualcomm EDL client status", "rootforge-engine-status edl"),
        WorkbenchAction("9008 USB detection", "Detect common Qualcomm HS-USB QDLoader/EDL IDs", "rootforge-chipset-usb qcom"),
        WorkbenchAction("Firehose package check", "Validate presence of programmer/rawprogram/patch files in current directory", "rootforge-firehose-check ."),
    )),
    WorkbenchGroup("Unisoc / Spreadtrum", listOf(
        WorkbenchAction("Unisoc detection", "USB and Android-property detection for Spreadtrum/Unisoc devices", "rootforge-chipset-usb unisoc"),
        WorkbenchAction("Unisoc engine status", "Report available PAC/Unisoc tooling without performing a write", "rootforge-engine-status unisoc"),
    )),
    WorkbenchGroup("Rockchip / Amlogic", listOf(
        WorkbenchAction("Rockchip status", "rkdeveloptool and USB loader-mode readiness", "rootforge-engine-status rockchip"),
        WorkbenchAction("Amlogic status", "Amlogic USB/image tooling readiness", "rootforge-engine-status amlogic"),
    )),
    WorkbenchGroup("Apple / iOS", listOf(
        WorkbenchAction("Apple USB devices", "libimobiledevice + recovery-mode enumeration", "rootforge-apple-profile"),
        WorkbenchAction("Recovery query", "Query attached recovery/DFU target", "command -v irecovery >/dev/null && irecovery -q || echo 'irecovery not installed'"),
        WorkbenchAction("Exit recovery", "Request normal boot from supported Apple recovery mode", "command -v irecovery >/dev/null && irecovery -n || echo 'irecovery not installed'", true),
        WorkbenchAction("Pairing status", "Query pairing for normal-mode iOS targets", "rootforge-idevice-pair"),
    )),
    WorkbenchGroup("Firmware / Boot / Partition Lab", listOf(
        WorkbenchAction("Firmware tool health", "Archive, compression, hashes, payload and Android-image utilities", "rootforge-health --group firmware"),
        WorkbenchAction("Boot image tool health", "boot/init_boot/vendor_boot, cpio, dtc, compression and AVB utilities", "rootforge-health --group boot"),
        WorkbenchAction("Partition inventory", "Read Android partition/slot information from a single ADB target when permitted", "rootforge-partition-profile"),
    )),
    WorkbenchGroup("APK / AAB Lab", listOf(
        WorkbenchAction("APK tool health", "aapt/aapt2/apksigner/zipalign/apktool/jadx/bundletool availability", "rootforge-health --group apk"),
        WorkbenchAction("Signing help", "Show APK signing/certificate inspection examples", "rootforge-apk-help"),
    )),
    WorkbenchGroup("Repair Diagnostics", listOf(
        WorkbenchAction("Battery / thermal / storage", "Collect service-relevant health information from a selected ADB target", "rootforge-repair-diag"),
        WorkbenchAction("Crash / ANR hints", "Show safe log collection commands", "rootforge-log-help"),
        WorkbenchAction("Local Android snapshot", "Termux-side Android model, storage, memory and kernel summary", "rootforge-local-diag"),
    )),
    WorkbenchGroup("Network / Authorized Pentest", listOf(
        WorkbenchAction("Network interfaces", "Local interfaces, routes and DNS state", "ip addr 2>&1; echo; ip route 2>&1"),
        WorkbenchAction("Security tool health", "nmap/ncat/openssl/curl/dig/whois/tcpdump availability", "rootforge-health --group network"),
        WorkbenchAction("TLS helper", "Show safe certificate/header inspection examples", "rootforge-network-help"),
    )),
    WorkbenchGroup("Bluetooth / Serial / Electronics", listOf(
        WorkbenchAction("Bluetooth tool health", "Termux API and Bluetooth diagnostic capability", "rootforge-health --group bluetooth"),
        WorkbenchAction("USB serial health", "pyserial, USB descriptors and serial-terminal capability", "rootforge-health --group serial"),
    )),
    WorkbenchGroup("Backup / Recovery", listOf(
        WorkbenchAction("Recovery tool health", "testdisk/photorec/ddrescue/hash/file utilities when available", "rootforge-health --group recovery"),
        WorkbenchAction("Backup command help", "Safe backup/report recipes; does not start a backup", "rootforge-backup-help"),
    )),
    WorkbenchGroup("Hash Vault / Firmware Inspector / Sessions", listOf(
        WorkbenchAction("Hash Vault", "Show SHA-256/SHA-512/MD5 vault usage for firmware and evidence files", "printf '%s\n' 'Usage: rootforge-hash <file> [file...]' 'Vault: \$HOME/.rootforge/hash-vault.tsv'"),
        WorkbenchAction("Firmware Inspector", "Show archive/image inventory and hash workflow", "printf '%s\n' 'Usage: rootforge-firmware-inspect <firmware-file>'"),
        WorkbenchAction("Firmware Matcher", "Compare a firmware filename against the selected ADB target model/codename/SKU", "printf '%s\n' 'Usage: rootforge-firmware-match <firmware-file>'"),
        WorkbenchAction("Backup Snapshot", "Save read-only target properties, battery, storage, package and partition metadata", "rootforge-backup-snapshot"),
        WorkbenchAction("Session Logs", "List ROOTFORGE command/session logs", "rootforge-session-log"),
    )),
    WorkbenchGroup("Binary / Developer Tools", listOf(
        WorkbenchAction("Binary inspection", "file/strings/readelf/objdump/xxd/binwalk/radare2 availability", "rootforge-health --group binary"),
        WorkbenchAction("Developer stack", "Git/Python/Java/Gradle/Clang/CMake/Node/Rust/Ninja/Meson availability", "rootforge-health --group dev"),
    )),
)

@Composable
fun UniversalWorkbenchScreen(navController: NavHostController) {
    val context = LocalContext.current
    val bridge = remember { TermuxBridgeManager(context) }
    val scope = rememberCoroutineScope()
    var output by remember { mutableStateOf("Universal Workbench ready. Safe Mode is ON.") }
    var busy by remember { mutableStateOf(false) }
    var safeMode by remember { mutableStateOf(true) }
    var pendingAction by remember { mutableStateOf<WorkbenchAction?>(null) }

    fun execute(action: WorkbenchAction) {
        scope.launch {
            busy = true
            val encoded = Base64.encodeToString(action.command.toByteArray(), Base64.NO_WRAP)
            val wrapped = "mkdir -p \"\$HOME/.rootforge/logs\"; LOG=\"\$HOME/.rootforge/logs/session-\$(date +%Y%m%d).log\"; " +
                "echo; echo \"=== ${action.title} :: \$(date) ===\" | tee -a \"\$LOG\"; " +
                "printf '%s' '$encoded' | base64 -d | bash 2>&1 | tee -a \"\$LOG\""
            val result = bridge.run(wrapped, timeoutMs = 300_000L)
            output = "${action.title}\nexit=${result.exitCode}\n${result.combined}".trim()
            busy = false
        }
    }

    if (pendingAction != null) {
        val action = pendingAction!!
        AlertDialog(
            onDismissRequest = { pendingAction = null },
            title = { Text("Confirm operation") },
            text = { Text("${action.title}\n\n${action.description}\n\nROOTFORGE will log this action to the Termux session log.") },
            confirmButton = {
                TextButton(onClick = { pendingAction = null; execute(action) }) { Text("Run") }
            },
            dismissButton = { TextButton(onClick = { pendingAction = null }) { Text("Cancel") } },
        )
    }

    OmertaScaffold(navController, "Universal Workbench") { padding ->
        Column(
            Modifier.padding(padding).padding(14.dp).fillMaxSize().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("One-stop service workstation", style = MaterialTheme.typography.titleMedium)
                    Text("Diagnostics, repair, standard OEM service modes, firmware inspection, recovery, development and authorized security testing. Lock/activation/FRP bypass is intentionally not included.")
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = safeMode, onClick = { safeMode = true }, label = { Text("Safe Mode") })
                        FilterChip(selected = !safeMode, onClick = { safeMode = false }, label = { Text("Confirmed Ops") })
                    }
                    Text(if (safeMode) "Safe Mode blocks actions marked as state-changing." else "State-changing actions still require a confirmation dialog.", style = MaterialTheme.typography.bodySmall)
                    Button(
                        onClick = {
                            scope.launch {
                                busy = true
                                val names = listOf("rootforge_health.sh", "rootforge_profile.sh", "rootforge_helpers.sh", "rootforge_install.sh")
                                val deploy = buildString {
                                    append("mkdir -p \"\$HOME/.rootforge/scripts\"; ")
                                    names.forEach { name ->
                                        val bytes = context.assets.open("rootforge/$name").use { it.readBytes() }
                                        val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                                        append("printf '%s' '$b64' | base64 -d > \"\$HOME/.rootforge/scripts/$name\"; chmod 755 \"\$HOME/.rootforge/scripts/$name\"; ")
                                    }
                                    append("bash \"\$HOME/.rootforge/scripts/rootforge_install.sh\"")
                                }
                                val result = bridge.run(deploy, timeoutMs = 1_200_000L)
                                output = "Universal toolchain install\nexit=${result.exitCode}\n${result.combined}".trim()
                                busy = false
                            }
                        },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Install Full Universal Toolchain") }
                    OutlinedButton(onClick = { navController.navigate(Screen.ToolSetup.route) }, modifier = Modifier.fillMaxWidth()) { Text("Legacy / Individual Tool Setup") }
                    OutlinedButton(onClick = { navController.navigate(Screen.TclTools.route) }, modifier = Modifier.fillMaxWidth()) { Text("Open TCL Service Center") }
                }
            }

            workbenchGroups.forEach { group ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text(group.name, style = MaterialTheme.typography.titleMedium)
                        group.actions.forEach { action ->
                            OutlinedButton(
                                onClick = {
                                    when {
                                        action.confirmation && safeMode -> output = "${action.title} is blocked while Safe Mode is ON. Switch to Confirmed Ops first."
                                        action.confirmation -> pendingAction = action
                                        else -> execute(action)
                                    }
                                },
                                enabled = !busy,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(Modifier.fillMaxWidth()) {
                                    Text(action.title)
                                    Text(action.description, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }

            Text("Session Console", style = MaterialTheme.typography.titleMedium)
            Text(
                output,
                modifier = Modifier.fillMaxWidth().heightIn(min = 180.dp).background(Color.Black).padding(10.dp),
                color = Color(0xFF39FF14),
                fontFamily = FontFamily.Monospace,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}
