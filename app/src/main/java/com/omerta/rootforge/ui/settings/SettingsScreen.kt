package com.omerta.rootforge.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.omerta.rootforge.ui.theme.ThemeViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(navController: NavHostController) {
    val themeVm: ThemeViewModel = hiltViewModel()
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
            modifier = Modifier.padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("Native Private Production Edition", style = MaterialTheme.typography.titleLarge)
            Text("Normal operation no longer requires a localhost backend, URL or API token. Native Android services are used first and Termux is the optional fallback execution engine.")
            HorizontalDivider()
            Text("OMERTA UI Customization", style = MaterialTheme.typography.titleLarge)
            OutlinedButton(onClick = { logoPicker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
                Text(if (logoUri == null) "Upload Custom Logo" else "Change Custom Logo")
            }
            OutlinedButton(onClick = { bgPicker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
                Text(if (bgUri == null) "Upload Background Image" else "Change Background Image")
            }
            OutlinedButton(onClick = { fontPicker.launch("font/*") }, modifier = Modifier.fillMaxWidth()) {
                Text("Upload Custom Font")
            }
            var primaryHex by remember(primary) { mutableStateOf(primary ?: "#B01030") }
            var accentHex by remember(accent) { mutableStateOf(accent ?: "#C9C9C9") }
            OutlinedTextField(
                value = primaryHex,
                onValueChange = { primaryHex = it; themeVm.setPrimaryColor(it) },
                label = { Text("Primary Color") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            OutlinedTextField(
                value = accentHex,
                onValueChange = { accentHex = it; themeVm.setAccentColor(it) },
                label = { Text("Accent Color") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            TextButton(onClick = { themeVm.resetTheme() }) { Text("Reset to OMERTA defaults") }
            Spacer(Modifier.padding(8.dp))
        }
    }
}
