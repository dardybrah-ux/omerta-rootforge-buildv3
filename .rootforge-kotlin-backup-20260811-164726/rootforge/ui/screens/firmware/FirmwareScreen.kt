package com.omerta.rootforge.ui.screens.firmware

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.omerta.rootforge.ui.components.OmertaScaffold

@Composable
fun FirmwareScreen(navController: NavHostController) {
    val vm: FirmwareViewModel = hiltViewModel()
    val state by vm.uiState.collectAsState()
    val context = androidx.compose.ui.platform.LocalContext.current

    LaunchedEffect(Unit) { vm.loadFirmware() }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val name = context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                cursor.moveToFirst(); if (idx >= 0) cursor.getString(idx) else "firmware.bin"
            } ?: "firmware.bin"
            vm.upload(uri, name, deviceModel = null, androidVersion = null, region = null)
        }
    }

    OmertaScaffold(navController, "Firmware") { padding ->
        Column(modifier = Modifier.padding(padding).padding(16.dp).fillMaxSize()) {
            Button(onClick = { picker.launch("*/*") }, enabled = !state.uploading, modifier = Modifier.fillMaxWidth()) {
                Text(if (state.uploading) "Uploading to backend..." else "Upload Firmware File")
            }
            if (state.uploading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

            Spacer(Modifier.height(16.dp))
            Text("Uploaded Firmware (stored on your backend)", style = MaterialTheme.typography.titleMedium)

            LazyColumn(modifier = Modifier.weight(1f)) {
                items(state.files) { fw ->
                    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(fw.file_name, style = MaterialTheme.typography.titleSmall)
                                Text("${fw.file_size} • MD5 ${fw.md5_hash.take(12)}…", style = MaterialTheme.typography.bodySmall)
                                fw.device_model?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                            }
                            IconButton(onClick = { vm.delete(fw.id) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete")
                            }
                        }
                    }
                }
            }
        }
    }
}
