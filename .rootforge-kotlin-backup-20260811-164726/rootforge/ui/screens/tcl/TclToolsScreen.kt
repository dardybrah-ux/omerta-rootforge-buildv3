package com.omerta.rootforge.ui.screens.tcl

import android.util.Base64
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.omerta.rootforge.core.TermuxBridgeManager
import com.omerta.rootforge.ui.components.OmertaScaffold
import kotlinx.coroutines.launch

@Composable
fun TclToolsScreen(navController: NavHostController) {
    val context = LocalContext.current
    val bridge = remember { TermuxBridgeManager(context) }
    val scope = rememberCoroutineScope()
    var output by remember { mutableStateOf("TCL Service Center ready") }
    var busy by remember { mutableStateOf(false) }

    fun run(title: String, command: String) {
        scope.launch {
            busy = true
            val encoded = Base64.encodeToString(command.toByteArray(), Base64.NO_WRAP)
            val result = bridge.run("printf '%s' '$encoded' | base64 -d | bash", timeoutMs = 180_000L)
            output = "$title\nexit=${result.exitCode}\n${result.combined}".trim()
            busy = false
        }
    }

    OmertaScaffold(navController, "TCL Service Center") { padding ->
        Column(
            Modifier.padding(padding).padding(16.dp).fillMaxSize().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("TCL / Alcatel first-class support", style = MaterialTheme.typography.titleMedium)
                    Text("Profiles model, codename, SoC, carrier/region, boot state and firmware identifiers, then routes the handset to MediaTek, Qualcomm, Unisoc or generic Android tooling.")
                    Text("Firmware writes remain in the existing Flash Center with target locking, hashes and preflight.", style = MaterialTheme.typography.bodySmall)
                }
            }
            Button(onClick = { run("TCL Profile", "rootforge-oem-profile tcl") }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("Profile TCL Device") }
            OutlinedButton(onClick = { run("TCL Chipset Route", "rootforge-tcl-route") }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("Detect Chipset / Service Engine") }
            OutlinedButton(onClick = { run("TCL Firmware Preflight", "rootforge-tcl-preflight") }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("Firmware Match Identifiers") }
            OutlinedButton(onClick = { run("TCL USB", "rootforge-chipset-usb tcl") }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("USB / Boot-Mode Detection") }
            OutlinedButton(onClick = { run("ADB", "adb devices -l") }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("ADB Targets") }
            OutlinedButton(onClick = { run("Fastboot", "fastboot devices") }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("Fastboot Targets") }
            Text("Console", style = MaterialTheme.typography.titleMedium)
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
