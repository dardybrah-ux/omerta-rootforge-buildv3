package com.omerta.rootforge.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.omerta.rootforge.ui.screens.access.AccessScreen
import com.omerta.rootforge.ui.screens.androidtools.AndroidToolsScreen
import com.omerta.rootforge.ui.screens.externalflash.ExternalFlashScreen
import com.omerta.rootforge.ui.screens.firmwarevault.FirmwareVaultScreen
import com.omerta.rootforge.ui.screens.help.HelpCenterScreen
import com.omerta.rootforge.ui.screens.home.HomeScreen
import com.omerta.rootforge.ui.screens.iostools.IosToolsScreen
import com.omerta.rootforge.ui.screens.otg.OtgScreen
import com.omerta.rootforge.ui.screens.pro.ProfessionalWorkbenchScreen
import com.omerta.rootforge.ui.screens.selfflash.SelfFlashScreen
import com.omerta.rootforge.ui.screens.tcl.TclToolsScreen
import com.omerta.rootforge.ui.screens.toolsetup.ToolSetupScreen
import com.omerta.rootforge.ui.screens.workbench.UniversalWorkbenchScreen
import com.omerta.rootforge.ui.settings.SettingsScreen

sealed class Screen(val route: String, val label: String) {
    data object Home : Screen("home", "Home")
    data object AndroidTools : Screen("android-tools", "Android")
    data object IosTools : Screen("ios-tools", "iOS")
    data object Firmware : Screen("firmware-vault", "Firmware")
    data object Access : Screen("access", "Access")
    data object Otg : Screen("otg", "OTG / USB")
    data object SelfFlash : Screen("self-flash", "Self Flash")
    data object ExternalFlash : Screen("external-flash", "Flash Center")
    data object Professional : Screen("professional", "Pro")
    data object Universal : Screen("universal-workbench", "Workbench")
    data object TclTools : Screen("tcl-tools", "TCL")
    data object ToolSetup : Screen("tool-setup", "Tool Setup")
    data object Help : Screen("help", "Help")
    data object Settings : Screen("settings", "Settings")
}

val bottomNavItems = listOf(
    Screen.Home,
    Screen.AndroidTools,
    Screen.Universal,
    Screen.IosTools,
    Screen.Firmware,
)

@Composable
fun OmertaRootforgeNavHost(
    navController: NavHostController = rememberNavController(),
) {
    NavHost(navController = navController, startDestination = Screen.Home.route) {
        composable(Screen.Home.route) { HomeScreen(navController) }
        composable(Screen.AndroidTools.route) { AndroidToolsScreen(navController) }
        composable(Screen.IosTools.route) { IosToolsScreen(navController) }
        composable(Screen.Firmware.route) { FirmwareVaultScreen(navController) }
        composable(Screen.Access.route) { AccessScreen(navController) }
        composable(Screen.Otg.route) { OtgScreen(navController) }
        composable(Screen.SelfFlash.route) { SelfFlashScreen(navController) }
        composable(Screen.ExternalFlash.route) { ExternalFlashScreen(navController) }
        composable(Screen.Professional.route) { ProfessionalWorkbenchScreen(navController) }
        composable(Screen.Universal.route) { UniversalWorkbenchScreen(navController) }
        composable(Screen.TclTools.route) { TclToolsScreen(navController) }
        composable(Screen.ToolSetup.route) { ToolSetupScreen(navController) }
        composable(Screen.Help.route) { HelpCenterScreen(navController) }
        composable(Screen.Settings.route) { SettingsScreen(navController) }
    }
}
