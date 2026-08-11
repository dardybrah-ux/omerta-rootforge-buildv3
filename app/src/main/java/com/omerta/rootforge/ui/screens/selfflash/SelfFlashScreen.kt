package com.omerta.rootforge.ui.screens.selfflash

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.omerta.rootforge.core.FirmwareVaultManager
import com.omerta.rootforge.core.PreparedFlash
import com.omerta.rootforge.core.SelfFlashManager
import com.omerta.rootforge.core.VaultItem
import com.omerta.rootforge.ui.components.OmertaScaffold
import kotlinx.coroutines.launch

@Composable
fun SelfFlashScreen(navController: NavHostController) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val vault = remember { FirmwareVaultManager(context) }
    val manager = remember { SelfFlashManager(context) }
    val scope = rememberCoroutineScope()
    val images = remember { vault.list().filter { it.name.lowercase().endsWith(".img") } }
    var selected by remember { mutableStateOf<VaultItem?>(images.firstOrNull()) }
    var partition by remember { mutableStateOf("boot") }
    var prepared by remember { mutableStateOf<PreparedFlash?>(null) }
    var output by remember { mutableStateOf("Select an imported .img and target partition. ROOTFORGE verifies root, block path and size before enabling flash.") }
    var busy by remember { mutableStateOf(false) }
    var understood by remember { mutableStateOf(false) }
    var confirmDialog by remember { mutableStateOf(false) }

    fun prepareSelection() {
        scope.launch {
            val item = selected ?: return@launch
            busy = true
            manager.prepare(item, partition).fold(
                onSuccess = { p ->
                    prepared = p
                    output = "PREPARED\nImage: ${p.item.name}\nSHA-256: ${p.item.sha256}\nTarget: ${p.partition}\nBlock: ${p.blockDevice}\nImage bytes: ${p.item.sizeBytes}\nPartition bytes: ${p.partitionSize}"
                },
                onFailure = {
                    prepared = null
                    output = "PREPARE FAILED\n${it.message}"
                },
            )
            busy = false
        }
    }

    OmertaScaffold(navController, "Self Flash") { padding ->
        Column(
            Modifier.padding(padding).padding(16.dp).fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("Root-authorized self flashing", style = MaterialTheme.typography.titleMedium)
            Text(
                "Only boot-family partitions are supported. This does not root an unrooted/locked phone and never bypasses bootloader security.",
                style = MaterialTheme.typography.bodySmall,
            )
            Text("Firmware image", style = MaterialTheme.typography.labelLarge)
            LazyColumn(Modifier.heightIn(max = 130.dp)) {
                items(images, key = { it.id }) { item ->
                    FilterChip(
                        selected = selected?.id == item.id,
                        onClick = { selected = item; prepared = null },
                        label = { Text("${item.name} • ${item.sha256.take(10)}…") },
                        modifier = Modifier.padding(vertical = 2.dp),
                    )
                }
            }
            Text("Target partition", style = MaterialTheme.typography.labelLarge)
            LazyColumn(Modifier.heightIn(max = 140.dp)) {
                items(SelfFlashManager.ALLOWED_PARTITIONS) { p ->
                    FilterChip(
                        selected = partition == p,
                        onClick = { partition = p; prepared = null },
                        label = { Text(p) },
                        modifier = Modifier.padding(vertical = 2.dp),
                    )
                }
            }
            Button(
                onClick = { prepareSelection() },
                enabled = !busy && selected != null,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Verify + Prepare") }
            OutlinedButton(
                onClick = {
                    val p = prepared
                    if (p != null) scope.launch {
                        busy = true
                        manager.backup(p).fold(
                            onSuccess = { output = "BACKUP COMPLETE\n$it" },
                            onFailure = { output = "BACKUP FAILED\n${it.message}" },
                        )
                        busy = false
                    }
                },
                enabled = !busy && prepared != null,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Backup Current Partition") }
            Row(Modifier.fillMaxWidth()) {
                Checkbox(checked = understood, onCheckedChange = { understood = it })
                Text(
                    "I understand flashing the wrong image can make this device unbootable.",
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
            Button(
                onClick = { confirmDialog = true },
                enabled = !busy && prepared != null && understood,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("FLASH VERIFIED IMAGE") }

            Text(
                output,
                modifier = Modifier.fillMaxWidth().weight(1f).background(Color.Black).padding(10.dp),
                color = Color(0xFF39FF14),
                fontFamily = FontFamily.Monospace,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }

    if (confirmDialog) {
        AlertDialog(
            onDismissRequest = { confirmDialog = false },
            title = { Text("Final flash confirmation") },
            text = {
                Text("ROOTFORGE will write ${prepared?.item?.name} directly to ${prepared?.partition}. Back up the current partition first.")
            },
            confirmButton = {
                Button(onClick = {
                    confirmDialog = false
                    val p = prepared
                    if (p != null) scope.launch {
                        busy = true
                        manager.flash(p).fold(
                            onSuccess = { output = "FLASH COMPLETE\n${it.combined.ifBlank { "sync complete" }}" },
                            onFailure = { output = "FLASH FAILED\n${it.message}" },
                        )
                        busy = false
                    }
                }) { Text("Flash now") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDialog = false }) { Text("Cancel") }
            },
        )
    }
}
