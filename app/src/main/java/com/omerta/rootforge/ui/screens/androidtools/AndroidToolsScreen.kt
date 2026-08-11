package com.omerta.rootforge.ui.screens.androidtools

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
import androidx.compose.runtime.LaunchedEffect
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
import com.omerta.rootforge.core.LocalDeviceManager
import com.omerta.rootforge.core.LocalDeviceSnapshot
import com.omerta.rootforge.core.TermuxBridgeManager
import com.omerta.rootforge.ui.components.OmertaScaffold
import com.omerta.rootforge.ui.components.ConsolePanel
import com.omerta.rootforge.ui.navigation.Screen
import kotlinx.coroutines.launch

@Composable
fun AndroidToolsScreen(navController: NavHostController) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val local = remember { LocalDeviceManager(context) }
    val bridge = remember { TermuxBridgeManager(context) }
    val scope = rememberCoroutineScope()
    var snapshot by remember { mutableStateOf<LocalDeviceSnapshot?>(null) }
    var output by remember { mutableStateOf("Ready") }
    var busy by remember { mutableStateOf(false) }

    fun refresh() {
        scope.launch {
            busy = true
            snapshot = local.snapshot()
            busy = false
        }
    }
    fun bridgeRun(command: String) {
        scope.launch {
            busy = true
            val result = bridge.run(command)
            output = "exit=${result.exitCode}\n${result.combined}".trim()
            busy = false
        }
    }

    LaunchedEffect(Unit) { refresh() }

    OmertaScaffold(navController, "Android Tools") { padding ->
        Column(
            Modifier.padding(padding).padding(16.dp).fillMaxSize().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Text("This Android device", style = MaterialTheme.typography.titleMedium)
                    snapshot?.let { s ->
                        Text("${s.manufacturer} ${s.model} (${s.device})")
                        Text("Android ${s.androidVersion} • API ${s.apiLevel}")
                        Text("Battery: ${s.batteryLevel?.let { "$it%" } ?: "unknown"}")
                        Text("Slot: ${s.slotSuffix ?: "not reported"}")
                        Text("Verified boot: ${s.verifiedBootState ?: "unknown"}")
                        Text("Bootloader unlocked: ${s.bootloaderUnlocked?.toString() ?: "unknown"}")
                        Text("Root manager: ${s.rootManager ?: "not detected"} • su: ${if (s.suPresent) "present" else "not detected"}")
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { refresh() }, enabled = !busy, modifier = Modifier.weight(1f)) { Text("Refresh") }
                Button(onClick = {
                    scope.launch {
                        busy = true
                        val r = local.requestRoot()
                        output = "ROOT REQUEST\nexit=${r.exitCode}\n${r.combined}"
                        snapshot = local.snapshot()
                        busy = false
                    }
                }, enabled = !busy, modifier = Modifier.weight(1f)) { Text("Request Root") }
            }
            Button(onClick = { navController.navigate(Screen.SelfFlash.route) }, modifier = Modifier.fillMaxWidth()) { Text("Self Flash / Boot Images") }
            OutlinedButton(onClick = { navController.navigate(Screen.Otg.route) }, modifier = Modifier.fillMaxWidth()) { Text("USB / OTG Inspector") }

            Text("Termux fallback engines", style = MaterialTheme.typography.titleMedium)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { bridgeRun("adb devices -l 2>&1") }, enabled = !busy, modifier = Modifier.weight(1f)) { Text("ADB") }
                OutlinedButton(onClick = { bridgeRun("fastboot devices 2>&1") }, enabled = !busy, modifier = Modifier.weight(1f)) { Text("Fastboot") }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { bridgeRun("command -v mtk >/dev/null && mtk --help 2>&1 | head -40 || echo 'mtkclient not installed'") }, enabled = !busy, modifier = Modifier.weight(1f)) { Text("MTK") }
                OutlinedButton(onClick = { bridgeRun("command -v edl >/dev/null && edl --help 2>&1 | head -40 || echo 'EDL not installed'") }, enabled = !busy, modifier = Modifier.weight(1f)) { Text("EDL") }
            }
            OutlinedButton(onClick = { bridgeRun("command -v heimdall >/dev/null && heimdall detect 2>&1 || echo 'Heimdall not installed'") }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("Samsung / Heimdall Detect") }

            Text("Console", style = MaterialTheme.typography.labelLarge)
            Text(
                output,
                modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp).background(Color.Black).padding(10.dp),
                color = Color(0xFF39FF14),
                fontFamily = FontFamily.Monospace,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}
