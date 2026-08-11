package com.omerta.rootforge.ui.screens.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.PhoneIphone
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.omerta.rootforge.core.RuntimeModeManager
import com.omerta.rootforge.ui.components.OmertaScaffold
import com.omerta.rootforge.ui.navigation.Screen

@Composable
fun HomeScreen(navController: NavHostController) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val runtimeMode = remember { RuntimeModeManager(context) }
    var offlineMode by remember { mutableStateOf(runtimeMode.offlineMode) }
    var networkAvailable by remember { mutableStateOf(runtimeMode.networkAvailable()) }

    OmertaScaffold(navController, "OMERTA ROOTFORGE") { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(16.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                "Native Private Production Edition",
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                "Portable repair, flashing, recovery and authorized mobile-security workbench. " +
                    "Native first; root or Termux engines when required."
            )

            Card(Modifier.fillMaxWidth()) {
                Column(
                    Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("Runtime Mode", style = MaterialTheme.typography.titleMedium)
                    Text(
                        when {
                            offlineMode ->
                                "OFFLINE MODE — local/native/Termux operations remain available."
                            networkAvailable ->
                                "ONLINE MODE — local tools plus optional network features available."
                            else ->
                                "NO NETWORK — ROOTFORGE continues in offline-capable mode."
                        },
                        style = MaterialTheme.typography.bodySmall,
                    )

                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (offlineMode) {
                            Button(
                                onClick = {
                                    offlineMode = true
                                    runtimeMode.offlineMode = true
                                },
                                modifier = Modifier.weight(1f),
                            ) { Text("Offline") }
                        } else {
                            OutlinedButton(
                                onClick = {
                                    offlineMode = true
                                    runtimeMode.offlineMode = true
                                },
                                modifier = Modifier.weight(1f),
                            ) { Text("Offline") }
                        }

                        if (!offlineMode) {
                            Button(
                                onClick = {
                                    offlineMode = false
                                    runtimeMode.offlineMode = false
                                    networkAvailable = runtimeMode.networkAvailable()
                                },
                                modifier = Modifier.weight(1f),
                            ) { Text("Online / Auto") }
                        } else {
                            OutlinedButton(
                                onClick = {
                                    offlineMode = false
                                    runtimeMode.offlineMode = false
                                    networkAvailable = runtimeMode.networkAvailable()
                                },
                                modifier = Modifier.weight(1f),
                            ) { Text("Online / Auto") }
                        }
                    }

                    OutlinedButton(
                        onClick = { networkAvailable = runtimeMode.networkAvailable() },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Refresh Network Status") }
                }
            }

            HomeCard(
                "Portable Flash Station",
                "Flash another Android or Apple device over OTG with target locking, staging, SHA-256 and preflight",
                Icons.Filled.FlashOn,
            ) {
                navController.navigate(Screen.ExternalFlash.route)
            }

            HomeCard(
                "Android Tools",
                "Root, diagnostics, Self Flash, USB/OTG, ADB, Fastboot, MTK, EDL and Samsung bridge",
                Icons.Filled.Android,
            ) {
                navController.navigate(Screen.AndroidTools.route)
            }

            HomeCard(
                "iOS / Apple Tools",
                "Pairing, diagnostics, recovery/DFU, backup, IPSW and Apple USB bridge",
                Icons.Filled.PhoneIphone,
            ) {
                navController.navigate(Screen.IosTools.route)
            }

            HomeCard(
                "Professional Workbench",
                "Broken-screen rescue, logical extraction, mirroring, reports, APK analysis and authorized pentest utilities",
                Icons.Filled.Security,
            ) {
                navController.navigate(Screen.Professional.route)
            }

            HomeCard(
                "Install + Configure Tools",
                "Install, repair and health-check ADB/Fastboot, MTK, Apple tools, Qualcomm EDL and Samsung Heimdall",
                Icons.Filled.Build,
            ) {
                navController.navigate(Screen.ToolSetup.route)
            }

            HomeCard(
                "Universal Tools",
                "Firmware Vault, access control, hashes, bridge health and operation safety",
                Icons.Filled.Build,
            ) {
                navController.navigate(Screen.Access.route)
            }

            HomeCard(
                "Tools + Troubleshooting",
                "Every tool explained: requirements, usage, common errors and first fixes",
                Icons.Filled.HelpOutline,
            ) {
                navController.navigate(Screen.Help.route)
            }
        }
    }
}

@Composable
private fun HomeCard(
    title: String,
    description: String,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null)
            Column(Modifier.padding(start = 16.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(description, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
