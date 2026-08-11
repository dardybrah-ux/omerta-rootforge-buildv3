@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.omerta.rootforge.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.omerta.rootforge.ui.theme.ThemeViewModel

/**
 * Backend Connection + OMERTA UI Customization.
 * This screen is the direct fix for the original app's dead Rork URLs and leaked
 * secret key: the person pairs the app to their own backend and token here, and
 * nothing sensitive ever ships inside the APK.
 */
@Composable
fun SettingsScreen(navController: NavHostController) {
    val vm: SettingsViewModel = hiltViewModel()
    val themeVm: ThemeViewModel = hiltViewModel()
    val state by vm.uiState.collectAsState()

    val logoUri by themeVm.logoUri.collectAsState()
    val bgUri by themeVm.backgroundImageUri.collectAsState()
    val primary by themeVm.primaryColor.collectAsState()
    val accent by themeVm.accentColor.collectAsState()

    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { themeVm.setLogoUri(it.toString()) }
    }
    val bgPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { themeVm.setBackgroundImageUri(it.toString()) }
    }
    val fontPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { themeVm.setFontUri(it.toString()) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Backend Connection", style = MaterialTheme.typography.titleLarge)
            Text(
                "Point this at your own OMERTA ROOTFORGE BACKEND — running in Termux on this " +
                    "device (default) or on a PC on the same network. The token was printed to " +
                    "the backend console on first boot and saved to storage/api_token.txt.",
                style = MaterialTheme.typography.bodySmall,
            )

            OutlinedTextField(
                value = state.baseUrl,
                onValueChange = vm::updateBaseUrl,
                label = { Text("Backend URL") },
                placeholder = { Text("http://127.0.0.1:8642/") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            OutlinedTextField(
                value = state.apiToken,
                onValueChange = vm::updateToken,
                label = { Text("API Token") },
                placeholder = { Text("omerta_...") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )

            Button(onClick = { vm.saveAndTest() }, enabled = !state.testing, modifier = Modifier.fillMaxWidth()) {
                Text(if (state.testing) "Testing connection..." else "Save & Test Connection")
            }

            state.reachable?.let { reachable ->
                Text(
                    if (reachable) "✓ Connected to OMERTA ROOTFORGE BACKEND" else "✗ Could not reach backend — check URL/token and that it's running",
                    color = if (reachable) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                )
            }

            HorizontalDivider()

            Text("OMERTA UI Customization", style = MaterialTheme.typography.titleLarge)
            Text("Silence Is The Only Unbreakable Code", style = MaterialTheme.typography.bodySmall)

            OutlinedButton(onClick = { logoPicker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
                Text(if (logoUri == null) "Upload Custom Logo" else "Change Custom Logo (set)")
            }
            OutlinedButton(onClick = { bgPicker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
                Text(if (bgUri == null) "Upload Background Image" else "Change Background Image (set)")
            }
            OutlinedButton(onClick = { fontPicker.launch("font/*") }, modifier = Modifier.fillMaxWidth()) {
                Text("Upload Custom Font")
            }

            var primaryHex by remember(primary) { mutableStateOf(primary ?: "#B01030") }
            var accentHex by remember(accent) { mutableStateOf(accent ?: "#C9C9C9") }

            OutlinedTextField(
                value = primaryHex, onValueChange = { primaryHex = it; themeVm.setPrimaryColor(it) },
                label = { Text("Primary Color (hex)") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = accentHex, onValueChange = { accentHex = it; themeVm.setAccentColor(it) },
                label = { Text("Accent Color (hex)") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
            )

            TextButton(onClick = { themeVm.resetTheme() }) { Text("Reset to OMERTA defaults") }

            Spacer(Modifier.height(32.dp))
        }
    }
}
