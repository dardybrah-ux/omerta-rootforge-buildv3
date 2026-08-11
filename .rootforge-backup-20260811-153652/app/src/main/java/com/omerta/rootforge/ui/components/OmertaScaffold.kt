@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.omerta.rootforge.ui.components

import androidx.compose.runtime.getValue

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.omerta.rootforge.ui.navigation.Screen
import com.omerta.rootforge.ui.navigation.bottomNavItems

private fun iconFor(screen: Screen) = when (screen) {
    Screen.Dashboard -> Icons.Filled.Home
    Screen.Flash -> Icons.Filled.FlashOn
    Screen.Firmware -> Icons.Filled.SdStorage
    Screen.Guides -> Icons.Filled.MenuBook
    Screen.Mods -> Icons.Filled.Extension
    Screen.Otg -> Icons.Filled.Usb
    Screen.Settings -> Icons.Filled.Settings
}

@Composable
fun OmertaScaffold(
    navController: NavHostController,
    title: String,
    content: @Composable (androidx.compose.foundation.layout.PaddingValues) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                actions = {
                    IconButton(onClick = { navController.navigate(Screen.Settings.route) }) {
                        Icon(Icons.Filled.Settings, contentDescription = "Settings")
                    }
                },
            )
        },
        bottomBar = {
            val backStackEntry by navController.currentBackStackEntryAsState()
            val currentRoute = backStackEntry?.destination?.route
            NavigationBar {
                bottomNavItems.forEach { screen ->
                    NavigationBarItem(
                        selected = currentRoute == screen.route,
                        onClick = {
                            navController.navigate(screen.route) {
                                popUpTo(navController.graph.startDestinationId) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(iconFor(screen), contentDescription = screen.label) },
                        label = { Text(screen.label) },
                    )
                }
            }
        },
    ) { padding -> content(padding) }
}
