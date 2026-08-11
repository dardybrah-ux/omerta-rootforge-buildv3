package com.omerta.rootforge.ui.screens.otg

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
import com.omerta.rootforge.data.model.UsbDeviceInfo
import com.omerta.rootforge.ui.components.OmertaScaffold

@Composable
fun OtgScreen(navController: NavHostController) {
    val vm: OtgViewModel = hiltViewModel()
    val state by vm.uiState.collectAsState()

    LaunchedEffect(Unit) { vm.scanDevices() }

    OmertaScaffold(navController, "OTG / USB") { padding ->
        Column(modifier = Modifier.padding(padding).padding(16.dp).fillMaxSize()) {
            if (!state.usbHostSupported) {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                    Text(
                        "This device does not report USB Host (OTG) support.",
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Connected USB Devices", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                IconButton(onClick = { vm.scanDevices() }) {
                    Icon(androidx.compose.material.icons.Icons.Filled.Refresh, contentDescription = "Rescan")
                }
            }
            if (state.scanning) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())

            if (state.devices.isEmpty() && !state.scanning) {
                Text("No USB devices detected. Connect a device via an OTG adapter/cable.")
            }

            LazyColumn(modifier = Modifier.weight(1f)) {
                items(state.devices) { device -> UsbDeviceCard(device, onRequestPermission = { vm.requestPermission(device) }) }
            }
        }
    }
}

@Composable
private fun UsbDeviceCard(device: UsbDeviceInfo, onRequestPermission: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Column(Modifier.padding(12.dp)) {
            Text(device.deviceName, style = MaterialTheme.typography.titleMedium)
            Text(
                "${device.manufacturer ?: "Unknown vendor"} • VID 0x%04X PID 0x%04X".format(device.vendorId, device.productId),
                style = MaterialTheme.typography.bodySmall,
            )
            Text("Mode: ${device.suggestedFlashMode} • Type: ${device.deviceType}", style = MaterialTheme.typography.bodySmall)
            Text("Class ${device.deviceClassHex} • ${device.interfaceCount} interface(s), ${device.endpointCount} endpoint(s)", style = MaterialTheme.typography.bodySmall)

            if (!device.hasPermission) {
                Spacer(Modifier.height(8.dp))
                Button(onClick = onRequestPermission) { Text("Request USB Permission") }
            } else {
                Spacer(Modifier.height(8.dp))
                AssistChip(onClick = {}, label = { Text("Permission granted") })
            }
        }
    }
}
