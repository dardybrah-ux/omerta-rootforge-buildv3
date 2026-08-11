package com.omerta.rootforge.ui.screens.pro

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.omerta.rootforge.core.CommandResult
import com.omerta.rootforge.core.TermuxBridgeManager
import com.omerta.rootforge.ui.components.OmertaScaffold
import kotlinx.coroutines.launch

@Composable
fun ProfessionalWorkbenchScreen(navController: NavHostController) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val bridge = remember { TermuxBridgeManager(context) }
    val scope = rememberCoroutineScope()

    var authorized by remember { mutableStateOf(false) }
    var adbSerial by remember { mutableStateOf("") }
    var packageName by remember { mutableStateOf("") }
    var networkTarget by remember { mutableStateOf("") }
    var output by remember {
        mutableStateOf(
            "Professional Workbench ready.\n" +
                "Confirm authorization before running device or network operations."
        )
    }
    var busy by remember { mutableStateOf(false) }

    fun shellQuote(value: String): String =
        "'" + value.replace("'", "'\"'\"'") + "'"

    fun show(title: String, result: CommandResult) {
        output = buildString {
            append(title)
            append("\nexit=")
            append(result.exitCode)
            if (result.combined.isNotBlank()) {
                append("\n")
                append(result.combined)
            }
        }
    }

    fun run(title: String, command: String, timeoutMs: Long = 300_000L) {
        if (!authorized) {
            output = "Authorization confirmation is required."
            return
        }
        scope.launch {
            busy = true
            val result = bridge.run(command, timeoutMs)
            show(title, result)
            busy = false
        }
    }

    fun selectedSerial(): String? {
        val value = adbSerial.trim()
        if (value.isBlank()) {
            output = "Detect or enter an ADB serial first."
            return null
        }
        return value
    }

    OmertaScaffold(navController, "Repair + Pentest Workbench") { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(14.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Text("Professional / Authorized Use", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Repair, diagnostic, forensic acquisition and mobile-security testing " +
                            "for devices and systems you own or are authorized to service. " +
                            "ROOTFORGE does not bypass screen locks, FRP, Activation Lock or account security.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Row(Modifier.fillMaxWidth()) {
                        Checkbox(checked = authorized, onCheckedChange = { authorized = it })
                        Text(
                            "I am authorized to service/test the selected device or target.",
                            modifier = Modifier.padding(top = 12.dp),
                        )
                    }
                }
            }

            WorkSection("Connection + Capability Detection") {
                OutlinedTextField(
                    value = adbSerial,
                    onValueChange = { adbSerial = it },
                    label = { Text("ADB serial") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        enabled = authorized && !busy,
                        onClick = {
                            scope.launch {
                                busy = true
                                val r = bridge.run("adb devices -l 2>&1")
                                if (r.successful) {
                                    val first = r.stdout
                                        .lineSequence()
                                        .drop(1)
                                        .map { it.trim() }
                                        .firstOrNull {
                                            val parts = it.split(Regex("\\s+"))
                                            parts.size >= 2 && parts[1] == "device"
                                        }
                                        ?.split(Regex("\\s+"))
                                        ?.firstOrNull()
                                    if (!first.isNullOrBlank()) adbSerial = first
                                }
                                show("ADB DETECTION", r)
                                busy = false
                            }
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text("Detect ADB") }

                    OutlinedButton(
                        enabled = authorized && !busy,
                        onClick = {
                            run(
                                "USB INVENTORY",
                                "echo '=== termux-usb ==='; termux-usb -l 2>&1; " +
                                    "echo; echo '=== lsusb ==='; " +
                                    "(command -v lsusb >/dev/null 2>&1 && lsusb || true)",
                            )
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text("USB Inventory") }
                }

                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        enabled = authorized && !busy,
                        onClick = { run("FASTBOOT", "fastboot devices 2>&1") },
                        modifier = Modifier.weight(1f),
                    ) { Text("Fastboot") }

                    OutlinedButton(
                        enabled = authorized && !busy,
                        onClick = {
                            run(
                                "APPLE DETECTION",
                                "echo 'Normal:'; idevice_id -l 2>&1; " +
                                    "echo; echo 'Recovery/DFU:'; " +
                                    "(command -v irecovery >/dev/null 2>&1 && irecovery -q 2>&1 || echo 'irecovery missing')",
                            )
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text("Apple") }
                }
            }

            WorkSection("Broken Screen Rescue + Mirror") {
                Text(
                    "ADB rescue requires the target to have already authorized this host.",
                    style = MaterialTheme.typography.bodySmall,
                )

                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        enabled = authorized && !busy,
                        onClick = {
                            val serial = selectedSerial() ?: return@Button
                            val s = shellQuote(serial)
                            run(
                                "SCREEN CAPTURE",
                                "mkdir -p \"\$HOME/storage/shared/Download/OMERTA-ROOTFORGE/rescue\"; " +
                                    "adb -s $s exec-out screencap -p > " +
                                    "\"\$HOME/storage/shared/Download/OMERTA-ROOTFORGE/rescue/latest-screen.png\"; " +
                                    "echo '/storage/emulated/0/Download/OMERTA-ROOTFORGE/rescue/latest-screen.png'",
                            )
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text("Screenshot") }

                    OutlinedButton(
                        enabled = authorized && !busy,
                        onClick = {
                            val serial = selectedSerial() ?: return@OutlinedButton
                            val s = shellQuote(serial)
                            run(
                                "SCRCPY MIRROR",
                                "if command -v scrcpy >/dev/null 2>&1; then " +
                                    "echo 'scrcpy installed'; scrcpy --version 2>&1 | head -3; " +
                                    "echo 'Use Termux:X11 for live on-phone GUI mirroring of $s.'; " +
                                    "else echo 'scrcpy missing'; exit 2; fi",
                            )
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text("Mirror Check") }
                }

                OutlinedButton(
                    enabled = authorized && !busy,
                    onClick = {
                        val serial = selectedSerial() ?: return@OutlinedButton
                        run(
                            "DISPLAY / INPUT DIAGNOSTICS",
                            "adb -s ${shellQuote(serial)} shell " +
                                "\"dumpsys display | head -100; echo; dumpsys input | head -100\" 2>&1",
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Display + Input Diagnostics") }
            }

            WorkSection("Authorized Logical Extraction") {
                Text(
                    "Extracts ordinary shared storage exposed by an already-authorized ADB session. " +
                        "Protected credential/private-app storage is not bypassed.",
                    style = MaterialTheme.typography.bodySmall,
                )

                Button(
                    enabled = authorized && !busy,
                    onClick = {
                        val serial = selectedSerial() ?: return@Button
                        val s = shellQuote(serial)
                        run(
                            "LOGICAL EXTRACTION",
                            "STAMP=\$(date +%Y%m%d-%H%M%S); " +
                                "DEST=\"\$HOME/storage/shared/Download/OMERTA-ROOTFORGE/acquisition-\$STAMP\"; " +
                                "mkdir -p \"\$DEST\"; " +
                                "for p in DCIM Pictures Movies Download Documents Music; do " +
                                "adb -s $s pull \"/sdcard/\$p\" \"\$DEST/\$p\" 2>&1 || true; done; " +
                                "find \"\$DEST\" -type f ! -name SHA256SUMS.txt -print0 " +
                                "| sort -z | xargs -0 -r sha256sum > \"\$DEST/SHA256SUMS.txt\"; " +
                                "echo \"Acquisition: \$DEST\"; " +
                                "echo \"Hashed files: \$(wc -l < \"\$DEST/SHA256SUMS.txt\")\"",
                            1_800_000L,
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Extract Shared Data + Hash Manifest") }

                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        enabled = authorized && !busy,
                        onClick = {
                            val serial = selectedSerial() ?: return@OutlinedButton
                            val s = shellQuote(serial)
                            run(
                                "BUGREPORT",
                                "mkdir -p \"\$HOME/storage/shared/Download/OMERTA-ROOTFORGE/reports\"; " +
                                    "adb -s $s bugreport " +
                                    "\"\$HOME/storage/shared/Download/OMERTA-ROOTFORGE/reports/bugreport-\$(date +%Y%m%d-%H%M%S).zip\" 2>&1",
                                900_000L,
                            )
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text("Bugreport") }

                    OutlinedButton(
                        enabled = authorized && !busy,
                        onClick = {
                            val serial = selectedSerial() ?: return@OutlinedButton
                            val s = shellQuote(serial)
                            run(
                                "DEVICE REPORT",
                                "mkdir -p \"\$HOME/storage/shared/Download/OMERTA-ROOTFORGE/reports\"; " +
                                    "OUT=\"\$HOME/storage/shared/Download/OMERTA-ROOTFORGE/reports/device-\$(date +%Y%m%d-%H%M%S).txt\"; " +
                                    "{ echo '=== GETPROP ==='; adb -s $s shell getprop; " +
                                    "echo '=== BATTERY ==='; adb -s $s shell dumpsys battery; " +
                                    "echo '=== STORAGE ==='; adb -s $s shell df -h; " +
                                    "echo '=== PACKAGES ==='; adb -s $s shell pm list packages -f; } " +
                                    "> \"\$OUT\" 2>&1; sha256sum \"\$OUT\"; echo \"\$OUT\"",
                            )
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text("Report") }
                }
            }

            WorkSection("APK / App Security Analysis") {
                OutlinedTextField(
                    value = packageName,
                    onValueChange = { packageName = it },
                    label = { Text("Android package name") },
                    placeholder = { Text("com.example.app") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        enabled = authorized && !busy,
                        onClick = {
                            val serial = selectedSerial() ?: return@OutlinedButton
                            val pkg = packageName.trim()
                            if (pkg.isBlank()) {
                                output = "Enter a package name first."
                                return@OutlinedButton
                            }
                            run(
                                "PACKAGE DETAILS",
                                "adb -s ${shellQuote(serial)} shell dumpsys package ${shellQuote(pkg)} 2>&1",
                            )
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text("Package Info") }

                    OutlinedButton(
                        enabled = authorized && !busy,
                        onClick = {
                            val serial = selectedSerial() ?: return@OutlinedButton
                            val pkg = packageName.trim()
                            if (pkg.isBlank()) {
                                output = "Enter a package name first."
                                return@OutlinedButton
                            }
                            val s = shellQuote(serial)
                            val p = shellQuote(pkg)
                            run(
                                "PULL INSTALLED APK",
                                "mkdir -p \"\$HOME/storage/shared/Download/OMERTA-ROOTFORGE/apks\"; " +
                                    "APK=\$(adb -s $s shell pm path $p 2>/dev/null | head -1 | sed 's/^package://'); " +
                                    "test -n \"\$APK\" || { echo 'APK path not found'; exit 2; }; " +
                                    "adb -s $s pull \"\$APK\" " +
                                    "\"\$HOME/storage/shared/Download/OMERTA-ROOTFORGE/apks/${pkg}.apk\"; " +
                                    "sha256sum \"\$HOME/storage/shared/Download/OMERTA-ROOTFORGE/apks/${pkg}.apk\"",
                            )
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text("Pull APK") }
                }

                OutlinedButton(
                    enabled = authorized && !busy,
                    onClick = {
                        run(
                            "ANALYSIS TOOL HEALTH",
                            "for x in aapt aapt2 apksigner apktool jadx frida frida-ps objection mitmproxy; do " +
                                "printf '%-16s' \"\$x\"; command -v \"\$x\" || echo MISSING; done",
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("APK / Pentest Tool Health") }
            }

            WorkSection("Network / Mobile Pentest Utilities") {
                OutlinedTextField(
                    value = networkTarget,
                    onValueChange = { networkTarget = it },
                    label = { Text("Authorized host / IP") },
                    placeholder = { Text("192.168.1.20") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        enabled = authorized && !busy,
                        onClick = {
                            val target = networkTarget.trim()
                            if (target.isBlank()) {
                                output = "Enter an authorized host/IP first."
                                return@OutlinedButton
                            }
                            run("PING", "ping -c 4 ${shellQuote(target)} 2>&1")
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text("Ping") }

                    OutlinedButton(
                        enabled = authorized && !busy,
                        onClick = {
                            val target = networkTarget.trim()
                            if (target.isBlank()) {
                                output = "Enter an authorized host/IP first."
                                return@OutlinedButton
                            }
                            run(
                                "NMAP SERVICE INVENTORY",
                                "if command -v nmap >/dev/null 2>&1; then " +
                                    "nmap -sV --version-light -T3 ${shellQuote(target)}; " +
                                    "else echo 'nmap missing'; exit 2; fi",
                                600_000L,
                            )
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text("Service Scan") }
                }

                OutlinedButton(
                    enabled = authorized && !busy,
                    onClick = {
                        run(
                            "PENTEST TOOL HEALTH",
                            "for x in nmap mitmproxy frida frida-ps objection jadx apktool scrcpy; do " +
                                "printf '%-16s' \"\$x\"; command -v \"\$x\" || echo MISSING; done",
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Pentest Tool Health") }
            }

            WorkSection("Apple Acquisition / Diagnostics") {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        enabled = authorized && !busy,
                        onClick = { run("APPLE DEVICE INFO", "ideviceinfo 2>&1") },
                        modifier = Modifier.weight(1f),
                    ) { Text("Device Info") }

                    OutlinedButton(
                        enabled = authorized && !busy,
                        onClick = { run("APPLE PAIR STATUS", "idevicepair validate 2>&1") },
                        modifier = Modifier.weight(1f),
                    ) { Text("Pair Status") }
                }

                Button(
                    enabled = authorized && !busy,
                    onClick = {
                        run(
                            "IOS LOGICAL BACKUP",
                            "STAMP=\$(date +%Y%m%d-%H%M%S); " +
                                "DEST=\"\$HOME/storage/shared/Download/OMERTA-ROOTFORGE/iOS-backup-\$STAMP\"; " +
                                "mkdir -p \"\$DEST\"; " +
                                "idevicebackup2 backup \"\$DEST\" 2>&1; " +
                                "find \"\$DEST\" -type f -print0 | sort -z | xargs -0 -r sha256sum " +
                                "> \"\$DEST/SHA256SUMS.txt\"; echo \"\$DEST\"",
                            1_800_000L,
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Authorized iOS Backup + SHA-256") }

                OutlinedButton(
                    enabled = authorized && !busy,
                    onClick = {
                        run(
                            "APPLE DIAGNOSTIC TOOL HEALTH",
                            "for x in idevicesyslog idevicecrashreport idevicescreenshot idevicediagnostics; do " +
                                "printf '%-20s' \"\$x\"; command -v \"\$x\" || echo MISSING; done",
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Apple Diagnostic Tool Health") }
            }

            Text("Console", style = MaterialTheme.typography.labelLarge)
            Text(
                output,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 220.dp)
                    .background(Color.Black)
                    .padding(10.dp),
                color = Color(0xFF39FF14),
                fontFamily = FontFamily.Monospace,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun WorkSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}
