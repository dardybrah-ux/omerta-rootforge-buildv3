package com.omerta.rootforge.ui.screens.externalflash

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.omerta.rootforge.core.ExternalFirmwareStager
import com.omerta.rootforge.core.StagedFirmware
import com.omerta.rootforge.core.TermuxBridgeManager
import com.omerta.rootforge.ui.components.ConsolePanel
import com.omerta.rootforge.ui.components.OmertaScaffold
import kotlinx.coroutines.launch

private enum class ExternalEngine(val label: String) {
    ADB_SIDELOAD("ADB Sideload"),
    FASTBOOT("Fastboot"),
    MTK("MediaTek"),
    EDL("Qualcomm EDL"),
    HEIMDALL("Samsung Heimdall"),
    APPLE_UPDATE("Apple Update Restore"),
    APPLE_ERASE("Apple Erase Restore"),
}

private val criticalPartitions = setOf(
    "gpt", "partition", "preloader", "bootloader", "abl", "xbl", "xbl_config",
    "tz", "hyp", "rpm", "devcfg", "keymaster", "persist", "frp",
)

@Composable
fun ExternalFlashScreen(navController: NavHostController) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val bridge = remember { TermuxBridgeManager(context) }
    val stager = remember { ExternalFirmwareStager(context) }
    val scope = rememberCoroutineScope()

    var engine by remember { mutableStateOf(ExternalEngine.FASTBOOT) }
    var serial by remember { mutableStateOf("") }
    var partition by remember { mutableStateOf("boot") }
    var staged by remember { mutableStateOf<StagedFirmware?>(null) }
    var authorized by remember { mutableStateOf(false) }
    var backupConfirmed by remember { mutableStateOf(false) }
    var expertMode by remember { mutableStateOf(false) }
    var targetLocked by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    var preflightPassed by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var output by remember {
        mutableStateOf(
            "Portable Flash Station ready.\n" +
                "Select an engine, detect and lock the target, stage firmware, then run Preflight."
        )
    }

    fun q(value: String): String = "'" + value.replace("'", "'\"'\"'") + "'"
    fun validToken(value: String): Boolean = value.matches(Regex("[A-Za-z0-9:._-]+"))

    fun requiresSerial(): Boolean =
        engine == ExternalEngine.ADB_SIDELOAD || engine == ExternalEngine.FASTBOOT

    fun requiresPartition(): Boolean =
        engine == ExternalEngine.FASTBOOT ||
            engine == ExternalEngine.MTK ||
            engine == ExternalEngine.EDL ||
            engine == ExternalEngine.HEIMDALL

    fun currentTargetKey(): String =
        if (requiresSerial()) serial.trim() else engine.name

    fun invalidate() {
        preflightPassed = false
        confirmation = ""
        if (targetLocked != currentTargetKey()) targetLocked = ""
    }

    suspend fun runCommand(title: String, command: String, timeoutMs: Long = 300_000L) {
        busy = true
        try {
            val r = bridge.run(command, timeoutMs)
            output = buildString {
                append(title)
                append("\nexit=")
                append(r.exitCode)
                if (r.combined.isNotBlank()) append("\n").append(r.combined)
            }
        } finally {
            busy = false
        }
    }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                busy = true
                val result = stager.stage(uri)
                result.onSuccess { item ->
                    staged = item
                    invalidate()
                    output = buildString {
                        append("FIRMWARE STAGED")
                        append("\nName: ${item.name}")
                        append("\nPath: ${item.path}")
                        append("\nSize: ${item.sizeBytes} bytes")
                        append("\nSHA-256: ${item.sha256}")
                    }
                }.onFailure {
                    output = "STAGING FAILED\n${it.message ?: it.javaClass.simpleName}"
                }
                busy = false
            }
        }
    }

    fun detectionCommand(): String = when (engine) {
        ExternalEngine.ADB_SIDELOAD -> "adb devices -l 2>&1"
        ExternalEngine.FASTBOOT -> "fastboot devices 2>&1"
        ExternalEngine.MTK ->
            "echo 'Engine:'; command -v mtk || true; echo; " +
                "(command -v lsusb >/dev/null 2>&1 && lsusb || termux-usb -l 2>&1)"
        ExternalEngine.EDL ->
            "echo 'Engine:'; command -v edl || true; echo; " +
                "(command -v lsusb >/dev/null 2>&1 && lsusb || termux-usb -l 2>&1)"
        ExternalEngine.HEIMDALL ->
            "command -v heimdall >/dev/null 2>&1 && heimdall detect 2>&1 || " +
                "{ echo 'heimdall missing'; exit 2; }"
        ExternalEngine.APPLE_UPDATE,
        ExternalEngine.APPLE_ERASE,
        ->
            "echo 'Normal mode:'; idevice_id -l 2>&1 || true; " +
                "echo; echo 'Recovery/DFU:'; " +
                "(command -v irecovery >/dev/null 2>&1 && irecovery -q 2>&1 || echo 'irecovery missing')"
    }

    fun preflightCommand(item: StagedFirmware): String {
        val path = q(item.path)
        val p = partition.trim()
        val s = serial.trim()

        val targetChecks = when (engine) {
            ExternalEngine.ADB_SIDELOAD ->
                "command -v adb >/dev/null; adb -s ${q(s)} get-state 2>&1"
            ExternalEngine.FASTBOOT ->
                "command -v fastboot >/dev/null; " +
                    "fastboot -s ${q(s)} devices 2>&1; " +
                    "fastboot -s ${q(s)} getvar product 2>&1 || true; " +
                    "fastboot -s ${q(s)} getvar current-slot 2>&1 || true; " +
                    "fastboot -s ${q(s)} getvar unlocked 2>&1 || true; " +
                    "fastboot -s ${q(s)} getvar partition-size:${q(p)} 2>&1 || true"
            ExternalEngine.MTK ->
                "command -v mtk >/dev/null; mtk printgpt 2>&1"
            ExternalEngine.EDL ->
                "command -v edl >/dev/null; edl printgpt 2>&1"
            ExternalEngine.HEIMDALL ->
                "command -v heimdall >/dev/null; heimdall detect 2>&1"
            ExternalEngine.APPLE_UPDATE,
            ExternalEngine.APPLE_ERASE,
            ->
                "command -v idevicerestore >/dev/null; " +
                    "idevicerestore --ipsw-info $path 2>&1; " +
                    "idevicerestore --no-action $path 2>&1"
        }

        return "set -e; " +
            "test -r $path; " +
            "echo '=== FILE ==='; stat -c '%n | %s bytes' $path; " +
            "echo 'Expected SHA-256: ${item.sha256}'; " +
            "ACTUAL=\$(sha256sum $path | awk '{print \$1}'); " +
            "echo \"Actual SHA-256: \$ACTUAL\"; " +
            "test \"\$ACTUAL\" = '${item.sha256}'; " +
            "echo; echo '=== TARGET / MODE ==='; " +
            targetChecks + "; echo; echo '__ROOTFORGE_PREFLIGHT_OK__'"
    }

    fun flashCommand(item: StagedFirmware): String {
        val path = q(item.path)
        val p = partition.trim()
        val s = serial.trim()

        val operation = when (engine) {
            ExternalEngine.ADB_SIDELOAD -> "adb -s ${q(s)} sideload $path"
            ExternalEngine.FASTBOOT -> "fastboot -s ${q(s)} flash ${q(p)} $path"
            ExternalEngine.MTK -> "mtk w ${q(p)} $path"
            ExternalEngine.EDL -> "edl w ${q(p)} $path"
            ExternalEngine.HEIMDALL -> "heimdall flash --${p.uppercase()} $path --no-reboot"
            ExternalEngine.APPLE_UPDATE -> "idevicerestore --no-input $path"
            ExternalEngine.APPLE_ERASE -> "idevicerestore --erase --no-input $path"
        }

        return "set -o pipefail; " +
            "LOGDIR=\"\$HOME/storage/shared/Download/OMERTA-ROOTFORGE/logs\"; " +
            "mkdir -p \"\$LOGDIR\"; " +
            "LOG=\"\$LOGDIR/flash-\$(date +%Y%m%d-%H%M%S)-${engine.name}.log\"; " +
            "echo 'ROOTFORGE external flash' | tee -a \"\$LOG\"; " +
            "echo 'Engine: ${engine.name}' | tee -a \"\$LOG\"; " +
            "echo 'Firmware: ${item.path}' | tee -a \"\$LOG\"; " +
            "echo 'SHA-256: ${item.sha256}' | tee -a \"\$LOG\"; " +
            "$operation 2>&1 | tee -a \"\$LOG\""
    }

    fun validationError(): String? {
        if (!authorized) return "Confirm that you are authorized to service the target."
        if (!backupConfirmed) return "Confirm backup/recovery preparation."
        if (targetLocked.isBlank() || targetLocked != currentTargetKey()) {
            return "Detect and lock the exact target first."
        }
        val item = staged ?: return "Stage firmware first."
        if (item.sha256.length != 64) return "Staged firmware hash is invalid."
        if (requiresSerial() && !validToken(serial.trim())) return "Invalid target serial."
        if (requiresPartition()) {
            val p = partition.trim()
            if (p.isBlank() || !validToken(p)) return "Invalid partition name."
            if (p.lowercase() in criticalPartitions && !expertMode) {
                return "Critical partition '$p' requires Expert Mode."
            }
        }
        return null
    }

    OmertaScaffold(navController, "Portable Flash Station") { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(14.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Card(Modifier.fillMaxWidth()) {
                Column(
                    Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("Flash Engine", style = MaterialTheme.typography.titleMedium)
                    ExternalEngine.entries.forEach { item ->
                        if (item == engine) {
                            Button(
                                onClick = { engine = item; invalidate() },
                                enabled = !busy,
                                modifier = Modifier.fillMaxWidth(),
                            ) { Text(item.label) }
                        } else {
                            OutlinedButton(
                                onClick = { engine = item; invalidate() },
                                enabled = !busy,
                                modifier = Modifier.fillMaxWidth(),
                            ) { Text(item.label) }
                        }
                    }
                }
            }

            if (requiresSerial()) {
                OutlinedTextField(
                    value = serial,
                    onValueChange = { serial = it; invalidate() },
                    label = { Text("Target serial") },
                    placeholder = { Text("ADB/Fastboot serial") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (requiresPartition()) {
                OutlinedTextField(
                    value = partition,
                    onValueChange = { partition = it; invalidate() },
                    label = { Text("Partition") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Button(
                onClick = {
                    scope.launch {
                        runCommand("TARGET DISCOVERY", detectionCommand())
                    }
                },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Detect Target") }

            Button(
                onClick = {
                    val key = currentTargetKey()
                    if (requiresSerial() && (key.isBlank() || !validToken(key))) {
                        output = "TARGET LOCK FAILED\nEnter a valid serial first."
                    } else {
                        targetLocked = key
                        preflightPassed = false
                        confirmation = ""
                        output = "TARGET LOCKED\n$key"
                    }
                },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Lock Exact Target") }

            Text(
                if (targetLocked.isBlank()) "Target lock: NONE"
                else "Target lock: $targetLocked",
                style = MaterialTheme.typography.bodySmall,
            )

            Button(
                onClick = { picker.launch(arrayOf("*/*")) },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Select + Stage Firmware") }

            staged?.let {
                Text(
                    "Staged: ${it.name}\n${it.sizeBytes} bytes\nSHA-256: ${it.sha256}",
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            Row(Modifier.fillMaxWidth()) {
                Checkbox(
                    checked = authorized,
                    onCheckedChange = { authorized = it; invalidate() },
                )
                Text(
                    "I am authorized to service this target.",
                    modifier = Modifier.padding(top = 12.dp),
                )
            }

            Row(Modifier.fillMaxWidth()) {
                Checkbox(
                    checked = backupConfirmed,
                    onCheckedChange = { backupConfirmed = it; invalidate() },
                )
                Text(
                    "Backup/recovery preparation is complete.",
                    modifier = Modifier.padding(top = 12.dp),
                )
            }

            Row(Modifier.fillMaxWidth()) {
                Checkbox(
                    checked = expertMode,
                    onCheckedChange = { expertMode = it; invalidate() },
                )
                Text(
                    "Expert Mode for critical partitions.",
                    modifier = Modifier.padding(top = 12.dp),
                )
            }

            Button(
                onClick = {
                    val error = validationError()
                    val item = staged
                    if (error != null) {
                        output = "PREFLIGHT BLOCKED\n$error"
                        preflightPassed = false
                    } else if (item != null) {
                        scope.launch {
                            busy = true
                            try {
                                val r = bridge.run(preflightCommand(item), 600_000L)
                                output = "PREFLIGHT\nexit=${r.exitCode}\n${r.combined}"
                                preflightPassed =
                                    r.exitCode == 0 &&
                                        r.combined.contains("__ROOTFORGE_PREFLIGHT_OK__")
                            } finally {
                                busy = false
                            }
                        }
                    }
                },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Run Read-Only Preflight") }

            OutlinedTextField(
                value = confirmation,
                onValueChange = { confirmation = it },
                label = {
                    Text(
                        if (engine == ExternalEngine.APPLE_ERASE) "Type ERASE"
                        else "Type FLASH"
                    )
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            val requiredConfirmation =
                if (engine == ExternalEngine.APPLE_ERASE) "ERASE" else "FLASH"

            Button(
                onClick = {
                    val item = staged
                    val error = validationError()
                    when {
                        error != null -> output = "FLASH BLOCKED\n$error"
                        !preflightPassed -> output = "FLASH BLOCKED\nPreflight must pass first."
                        confirmation.trim() != requiredConfirmation ->
                            output = "FLASH BLOCKED\nType $requiredConfirmation exactly."
                        item == null -> output = "FLASH BLOCKED\nNo staged firmware."
                        else -> scope.launch {
                            busy = true
                            try {
                                val r = bridge.run(flashCommand(item), 3_600_000L)
                                output = buildString {
                                    append("FLASH RESULT\nexit=${r.exitCode}\n")
                                    append(r.combined)
                                    append(
                                        if (r.exitCode == 0)
                                            "\n\nENGINE REPORTED SUCCESS. Verify device state."
                                        else
                                            "\n\nENGINE REPORTED FAILURE. Do not report success."
                                    )
                                }
                            } finally {
                                busy = false
                            }
                        }
                    }
                },
                enabled = !busy && preflightPassed,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    if (engine == ExternalEngine.APPLE_ERASE)
                        "ERASE + RESTORE CONNECTED APPLE DEVICE"
                    else
                        "FLASH LOCKED TARGET"
                )
            }

            ConsolePanel(
                text = output,
                title = "Live Console",
                minHeightDp = 220,
            )
        }
    }
}
