package com.omerta.rootforge.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.omerta.rootforge.ui.screens.dashboard.DashboardScreen
import com.omerta.rootforge.ui.screens.firmware.FirmwareScreen
import com.omerta.rootforge.ui.screens.flash.FlashScreen
import com.omerta.rootforge.ui.screens.guides.GuidesScreen
import com.omerta.rootforge.ui.screens.mods.ModsScreen
import com.omerta.rootforge.ui.screens.otg.OtgScreen
import com.omerta.rootforge.ui.settings.SettingsScreen

sealed class Screen(val route: String, val label: String) {
    data object Dashboard : Screen("dashboard", "Dashboard")
    data object Flash : Screen("flash", "Flash")
    data object Firmware : Screen("firmware", "Firmware")
    data object Guides : Screen("guides", "Guides")
    data object Mods : Screen("mods", "Mods")
    data object Otg : Screen("otg", "OTG / USB")
    data object Settings : Screen("settings", "Settings")
}

val bottomNavItems = listOf(Screen.Dashboard, Screen.Flash, Screen.Firmware, Screen.Guides, Screen.Mods, Screen.Otg)

@Composable
fun OmertaRootforgeNavHost(navController: NavHostController = rememberNavController()) {
    NavHost(navController = navController, startDestination = Screen.Dashboard.route) {
        composable(Screen.Dashboard.route) { DashboardScreen(navController) }
        composable(Screen.Flash.route) { FlashScreen(navController) }
        composable(Screen.Firmware.route) { FirmwareScreen(navController) }
        composable(Screen.Guides.route) { GuidesScreen(navController) }
        composable(Screen.Mods.route) { ModsScreen(navController) }
        composable(Screen.Otg.route) { OtgScreen(navController) }
        composable(Screen.Settings.route) { SettingsScreen(navController) }
    }
}
