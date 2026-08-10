package com.omerta.rootforge

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.omerta.rootforge.ui.navigation.OmertaRootforgeNavHost
import com.omerta.rootforge.ui.theme.OmertaTheme
import dagger.hilt.android.AndroidEntryPoint

/**
 * OMERTA ROOTFORGE — Silence Is The Only Unbreakable Code
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            OmertaTheme {
                OmertaRootforgeNavHost()
            }
        }
    }
}
