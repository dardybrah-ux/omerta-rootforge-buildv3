package com.omerta.rootforge.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PhoneIphone
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.omerta.rootforge.ui.navigation.Screen
import com.omerta.rootforge.ui.navigation.bottomNavItems

private fun iconFor(screen: Screen) = when (screen) {
    Screen.Home -> Icons.Filled.Home
    Screen.AndroidTools -> Icons.Filled.Android
    Screen.IosTools -> Icons.Filled.PhoneIphone
    Screen.Firmware -> Icons.Filled.Folder
    Screen.Access -> Icons.Filled.Security
    Screen.Otg -> Icons.Filled.Android
    Screen.SelfFlash -> Icons.Filled.Security
    Screen.ExternalFlash -> Icons.Filled.Folder
    Screen.Professional -> Icons.Filled.Security
    Screen.ToolSetup -> Icons.Filled.Settings
    Screen.Help -> Icons.Filled.HelpOutline
    Screen.Settings -> Icons.Filled.Settings
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OmertaScaffold(
    navController: NavHostController,
    title: String,
    content: @Composable (
        androidx.compose.foundation.layout.PaddingValues
    ) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                actions = {
                    IconButton(
                        onClick = { navController.navigate(Screen.Help.route) }
                    ) {
                        Icon(
                            Icons.Filled.HelpOutline,
                            contentDescription = "Tools and troubleshooting",
                        )
                    }
                    IconButton(
                        onClick = { navController.navigate(Screen.Settings.route) }
                    ) {
                        Icon(
                            Icons.Filled.Settings,
                            contentDescription = "Settings",
                        )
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
                                popUpTo(navController.graph.startDestinationId) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Icon(
                                iconFor(screen),
                                contentDescription = screen.label,
                            )
                        },
                        label = { Text(screen.label) },
                    )
                }
            }
        },
    ) { padding -> content(padding) }
}
