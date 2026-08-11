package com.omerta.rootforge.ui.screens.dashboard

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.omerta.rootforge.ui.components.OmertaScaffold
import com.omerta.rootforge.ui.navigation.Screen

@Composable
fun DashboardScreen(navController: NavHostController) {
    val vm: DashboardViewModel = hiltViewModel()
    val state by vm.uiState.collectAsState()

    LaunchedEffect(Unit) { vm.refreshDevices() }

    OmertaScaffold(navController, "OMERTA ROOTFORGE") { padding ->
        Column(modifier = Modifier.padding(padding).padding(16.dp).fillMaxSize()) {
            if (state.backendReachable == false) {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Backend not reachable", style = MaterialTheme.typography.titleMedium)
                        Text("Start your OMERTA ROOTFORGE BACKEND in Termux, then set its URL/token in Settings.")
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = { navController.navigate(Screen.Settings.route) }) { Text("Open Settings") }
                    }
                }
                return@Column
            }

            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text("Connected Devices", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                IconButton(onClick = { vm.refreshDevices() }) {
                    Icon(androidx.compose.material.icons.Icons.Filled.Refresh, contentDescription = "Refresh")
                }
            }

            if (state.loading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())

            if (state.devices.isEmpty() && !state.loading) {
                Text("No devices detected via adb/fastboot. Connect a device with USB debugging enabled.")
            }

            LazyColumn(modifier = Modifier.weight(1f, fill = false)) {
                items(state.devices) { device ->
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        onClick = { vm.selectDevice(device.serial) },
                        colors = if (device.serial == state.selectedSerial)
                            CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                        else CardDefaults.cardColors(),
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Text("${device.manufacturer ?: "Unknown"} ${device.model ?: device.serial}", style = MaterialTheme.typography.titleMedium)
                            Text("${device.mode} • ${device.serial}", style = MaterialTheme.typography.bodySmall)
                            device.androidVersionLine()?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Button(
                onClick = { vm.runRootCheck() },
                enabled = state.selectedSerial != null && !state.loading,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Run Root / System Status Check") }

            state.rootCheck?.let { rc ->
                Spacer(Modifier.height(12.dp))
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text("System Status (live, from device)", style = MaterialTheme.typography.titleMedium)
                        StatusRow("Rooted", if (rc.is_rooted) "Yes (${rc.root_method ?: "unknown method"})" else "No")
                        rc.magisk_version?.let { StatusRow("Magisk", it) }
                        StatusRow("Magisk Modules", rc.magisk_modules.toString())
                        rc.selinux_status?.let { StatusRow("SELinux", it) }
                        StatusRow("dm-verity disabled", rc.dm_verity_disabled?.toString() ?: "unknown")
                        StatusRow("TWRP present", rc.has_twrp?.toString() ?: "unknown")
                        StatusRow("Xposed/LSPosed", rc.has_xposed?.toString() ?: "unknown")
                        StatusRow("Play Integrity hint", rc.play_integrity_hint ?: "unknown")
                    }
                }
            }

            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }
    }
}

@Composable
private fun StatusRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

private fun com.omerta.rootforge.data.model.DeviceInfo.androidVersionLine(): String? =
    android_version?.let { "Android $it${api_level?.let { l -> " (API $l)" } ?: ""}" }
