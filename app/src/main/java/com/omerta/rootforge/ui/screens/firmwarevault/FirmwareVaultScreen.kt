package com.omerta.rootforge.ui.screens.firmwarevault

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.omerta.rootforge.core.FirmwareVaultManager
import com.omerta.rootforge.core.VaultItem
import com.omerta.rootforge.ui.components.OmertaScaffold
import kotlinx.coroutines.launch

@Composable
fun FirmwareVaultScreen(navController: NavHostController) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val vault = remember { FirmwareVaultManager(context) }
    val scope = rememberCoroutineScope()
    var files by remember { mutableStateOf(vault.list()) }
    var message by remember { mutableStateOf("Files are copied into ROOTFORGE private storage and SHA-256 verified during import.") }
    var importing by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            importing = true
            vault.importFile(uri).fold(
                onSuccess = { item ->
                    message = "Imported ${item.name}\nSHA-256 ${item.sha256}"
                    files = vault.list()
                },
                onFailure = { message = it.message ?: "Import failed" },
            )
            importing = false
        }
    }

    OmertaScaffold(navController, "Firmware Vault") { padding ->
        Column(
            Modifier.padding(padding).padding(16.dp).fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Button(onClick = { picker.launch(arrayOf("*/*")) }, enabled = !importing, modifier = Modifier.fillMaxWidth()) {
                Text(if (importing) "Importing + hashing..." else "Import Firmware / Image / IPSW")
            }
            Text(message, style = MaterialTheme.typography.bodySmall)
            LazyColumn(Modifier.weight(1f)) {
                items(files, key = { it.id }) { item ->
                    VaultCard(item) {
                        vault.delete(item)
                        files = vault.list()
                        message = "Deleted ${item.name}"
                    }
                }
            }
        }
    }
}

@Composable
private fun VaultCard(item: VaultItem, onDelete: () -> Unit) {
    Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(item.name, style = MaterialTheme.typography.titleSmall)
                Text("${item.sizeBytes / 1024 / 1024} MiB • ${item.type.uppercase()}", style = MaterialTheme.typography.bodySmall)
                Text("SHA-256 ${item.sha256.take(20)}…", style = MaterialTheme.typography.bodySmall)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = "Delete")
            }
        }
    }
}
