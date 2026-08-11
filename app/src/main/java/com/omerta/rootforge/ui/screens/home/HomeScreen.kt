package com.omerta.rootforge.ui.screens.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.PhoneIphone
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
            modifier = Modifier.padding(padding).padding(16.dp).fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Native Private Production Edition", style = MaterialTheme.typography.titleLarge)
            Text("App-first execution. Termux is used automatically only when Android cannot perform the operation natively.")
            Spacer(Modifier.height(4.dp))
            HomeCard("Android Tools", "Root access, local diagnostics, Self Flash, OTG, ADB/Fastboot/MTK/EDL bridges", Icons.Filled.Android) {
                navController.navigate(Screen.AndroidTools.route)
            }
            HomeCard("iOS / Apple Tools", "USB diagnostics, pairing, recovery/DFU, libimobiledevice and libirecovery bridge", Icons.Filled.PhoneIphone) {
                navController.navigate(Screen.IosTools.route)
            }
            HomeCard("Universal Tools", "Firmware Vault, access control, hashes, bridge health and operation safety", Icons.Filled.Build) {
                navController.navigate(Screen.Access.route)
            }
        }
    }
}

@Composable
private fun HomeCard(title: String, description: String, icon: ImageVector, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null)
            Column(Modifier.padding(start = 16.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(description, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
