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
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.PhoneIphone
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.omerta.rootforge.ui.components.OmertaScaffold
import com.omerta.rootforge.ui.navigation.Screen

@Composable
fun HomeScreen(navController: NavHostController) {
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
                "App-first repair, servicing and authorized security testing. " +
                    "Termux is used automatically when Android cannot perform the operation natively."
            )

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
                "Universal Tools",
                "Firmware Vault, access control, hashes, bridge health and operation safety",
                Icons.Filled.Build,
            ) {
                navController.navigate(Screen.Access.route)
            }

            HomeCard(
                "Tools + Troubleshooting",
                "Every tool explained: requirements, how to use it, common errors and first fixes",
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
