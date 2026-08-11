package com.omerta.rootforge.ui.screens.iostools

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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import kotlinx.coroutines.launch

@Composable
fun IosToolsScreen(navController: NavHostController) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val bridge = remember { TermuxBridgeManager(context) }
    val scope = rememberCoroutineScope()
    var output by remember { mutableStateOf("Connect an iPhone/iPad over OTG, then run detection.") }
    var busy by remember { mutableStateOf(false) }

    fun run(command: String) {
        scope.launch {
            busy = true
            val r = bridge.run(command, 300_000L)
            output = "exit=${r.exitCode}\n${r.combined}".trim()
            busy = false
        }
    }

    OmertaScaffold(navController, "iOS / Apple Tools") { padding ->
        Column(
            Modifier.padding(padding).padding(16.dp).fillMaxSize().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Text("Apple USB toolchain", style = MaterialTheme.typography.titleMedium)
                    Text("Uses libimobiledevice/libirecovery through the Termux bridge where Android-native Apple protocols are not yet available.")
                }
            }
            Button(onClick = { run("for x in idevice_id ideviceinfo idevicepair idevicebackup2 ideviceinstaller ideviceenterrecovery irecovery idevicerestore; do printf '%-22s' \"\$x\"; command -v \"\$x\" || echo MISSING; done") }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("Apple Tool Health Check") }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { run("idevice_id -l 2>&1") }, enabled = !busy, modifier = Modifier.weight(1f)) { Text("Detect iOS") }
                OutlinedButton(onClick = { run("ideviceinfo 2>&1") }, enabled = !busy, modifier = Modifier.weight(1f)) { Text("Device Info") }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { run("idevicepair validate 2>&1") }, enabled = !busy, modifier = Modifier.weight(1f)) { Text("Pair Status") }
                OutlinedButton(onClick = { run("irecovery -q 2>&1") }, enabled = !busy, modifier = Modifier.weight(1f)) { Text("Recovery / DFU") }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { run("UDID=$(idevice_id -l 2>/dev/null | head -1); if [ -n \"\$UDID\" ]; then ideviceenterrecovery \"\$UDID\"; else echo 'No normal-mode iOS device detected'; exit 1; fi") }, enabled = !busy, modifier = Modifier.weight(1f)) { Text("Enter Recovery") }
                OutlinedButton(onClick = { run("irecovery -n 2>&1") }, enabled = !busy, modifier = Modifier.weight(1f)) { Text("Exit Recovery") }
            }
            OutlinedButton(
                onClick = { run("mkdir -p ~/storage/shared/OMERTA-ROOTFORGE/iOS-backups && idevicebackup2 backup ~/storage/shared/OMERTA-ROOTFORGE/iOS-backups 2>&1") },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Backup iOS Device to Downloads/OMERTA-ROOTFORGE") }
            OutlinedButton(onClick = { run("idevicerestore --help 2>&1 | head -80") }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("IPSW Restore Engine / Capabilities") }

            Text("Console", style = MaterialTheme.typography.labelLarge)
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
