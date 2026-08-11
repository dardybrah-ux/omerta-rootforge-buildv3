package com.omerta.rootforge.ui.screens.access

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import com.omerta.rootforge.core.LocalDeviceManager
import com.omerta.rootforge.core.TermuxBridgeManager
import com.omerta.rootforge.ui.components.OmertaScaffold
import kotlinx.coroutines.launch

@Composable
fun AccessScreen(navController: NavHostController) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val local = remember { LocalDeviceManager(context) }
    val bridge = remember { TermuxBridgeManager(context) }
    val scope = rememberCoroutineScope()
    var output by remember { mutableStateOf("Access Center ready") }
    var busy by remember { mutableStateOf(false) }
    var bridgePermission by remember { mutableStateOf(bridge.permissionGranted()) }

    val runPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        bridgePermission = bridge.permissionGranted()
        output = "Termux RUN_COMMAND permission: ${if (bridgePermission) "granted" else "not granted"}"
    }
    val notificationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        output = "Notification permission: ${if (granted) "granted" else "not granted"}"
    }

    OmertaScaffold(navController, "Access Center") { padding ->
        Column(
            Modifier.padding(padding).padding(16.dp).fillMaxSize().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Text("ROOTFORGE execution access", style = MaterialTheme.typography.titleMedium)
                    Text("Termux installed: ${bridge.isInstalled()}")
                    Text("Termux command permission: $bridgePermission")
                    Text("Firmware Vault: app-private storage, no broad storage permission required")
                    Text("USB: Android UsbManager permission is requested per connected device")
                }
            }
            Button(onClick = {
                scope.launch {
                    busy = true
                    val r = local.requestRoot()
                    output = "ROOT ACCESS\nexit=${r.exitCode}\n${r.combined}"
                    busy = false
                }
            }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("Request / Verify Root Access") }

            OutlinedButton(onClick = { runPermLauncher.launch(TermuxBridgeManager.RUN_PERMISSION) }, modifier = Modifier.fillMaxWidth()) {
                Text("Grant Termux RUN_COMMAND Permission")
            }
            if (Build.VERSION.SDK_INT >= 33) {
                OutlinedButton(onClick = { notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Grant Notification Permission")
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    scope.launch {
                        busy = true
                        val r = bridge.run("printf ROOTFORGE_TERMUX_OK")
                        output = "TERMUX BRIDGE TEST\nexit=${r.exitCode}\n${r.combined}"
                        bridgePermission = bridge.permissionGranted()
                        busy = false
                    }
                }, enabled = !busy, modifier = Modifier.weight(1f)) { Text("Test Bridge") }
                OutlinedButton(onClick = {
                    scope.launch {
                        busy = true
                        val cmd = "for x in adb fastboot mtk edl heimdall irecovery idevice_id ideviceinfo idevicebackup2 ideviceinstaller idevicerestore; do printf '%-20s' \"\$x\"; command -v \"\$x\" || echo MISSING; done"
                        val r = bridge.run(cmd)
                        output = "TOOL HEALTH\n${r.combined}"
                        busy = false
                    }
                }, enabled = !busy, modifier = Modifier.weight(1f)) { Text("Tool Health") }
            }
            Text("Console", style = MaterialTheme.typography.labelLarge)
            Text(
                output,
                modifier = Modifier.fillMaxWidth().heightIn(min = 160.dp).background(Color.Black).padding(10.dp),
                color = Color(0xFF39FF14),
                fontFamily = FontFamily.Monospace,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}
