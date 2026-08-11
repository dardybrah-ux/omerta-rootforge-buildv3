package com.omerta.rootforge.ui.screens.flash

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.omerta.rootforge.ui.components.OmertaScaffold

@Composable
fun FlashScreen(navController: NavHostController) {
    val vm: FlashViewModel = hiltViewModel()
    val state by vm.uiState.collectAsState()

    LaunchedEffect(Unit) { vm.loadInitialData() }

    OmertaScaffold(navController, "Flash") { padding ->
        Column(modifier = Modifier.padding(padding).padding(16.dp).fillMaxSize()) {

            Text("Tool", style = MaterialTheme.typography.labelLarge)
            LazyColumn(modifier = Modifier.heightIn(max = 140.dp)) {
                items(state.tools) { tool ->
                    FilterChipRow(
                        label = "${tool.name}${if (!tool.is_available) " (not installed)" else ""}",
                        selected = state.selectedTool?.id == tool.id,
                        enabled = tool.is_available,
                        onClick = { vm.selectTool(tool) },
                    )
                }
            }

            if (state.slots.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text("Slot / Partition", style = MaterialTheme.typography.labelLarge)
                LazyColumn(modifier = Modifier.heightIn(max = 120.dp)) {
                    items(state.slots) { slot ->
                        FilterChipRow(
                            label = "${slot.label} — ${slot.partition}",
                            selected = state.selectedSlot?.id == slot.id,
                            enabled = true,
                            onClick = { vm.selectSlot(slot) },
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Text("Device", style = MaterialTheme.typography.labelLarge)
            LazyColumn(modifier = Modifier.heightIn(max = 100.dp)) {
                items(state.devices) { device ->
                    FilterChipRow(
                        label = "${device.model ?: device.serial} (${device.mode})",
                        selected = state.selectedSerial == device.serial,
                        enabled = true,
                        onClick = { vm.selectDevice(device.serial) },
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            Text("Firmware File", style = MaterialTheme.typography.labelLarge)
            LazyColumn(modifier = Modifier.heightIn(max = 100.dp)) {
                items(state.firmwareFiles) { fw ->
                    FilterChipRow(
                        label = "${fw.file_name} (${fw.file_size})",
                        selected = state.selectedFirmwareId == fw.id,
                        enabled = true,
                        onClick = { vm.selectFirmware(fw.id) },
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Button(
                onClick = { vm.startFlash() },
                enabled = !state.running && state.selectedTool != null && state.selectedSlot != null &&
                    state.selectedSerial != null && state.selectedFirmwareId != null,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(if (state.running) "Flashing..." else "Start Flash") }

            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

            Spacer(Modifier.height(8.dp))
            Text("Live Console (real backend subprocess output)", style = MaterialTheme.typography.labelLarge)
            val listState = rememberLazyListState()
            LaunchedEffect(state.consoleLines.size) {
                if (state.consoleLines.isNotEmpty()) listState.animateScrollToItem(state.consoleLines.size - 1)
            }
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(Color.Black)
                    .padding(8.dp),
            ) {
                items(state.consoleLines) { line ->
                    Text(line, color = Color(0xFF39FF14), fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                }
            }

            state.activeJob?.let { job ->
                Text("Job status: ${job.status}${job.exit_code?.let { " (exit $it)" } ?: ""}", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun FilterChipRow(label: String, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        enabled = enabled,
        label = { Text(label) },
        modifier = Modifier.padding(vertical = 2.dp),
    )
}
