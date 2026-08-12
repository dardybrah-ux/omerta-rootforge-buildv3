package com.omerta.rootforge

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import com.omerta.rootforge.core.EmbeddedCompanionExporter
import com.omerta.rootforge.core.FirstUseBootstrapManager
import com.omerta.rootforge.ui.navigation.OmertaRootforgeNavHost
import com.omerta.rootforge.ui.theme.OmertaTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

/**
 * OMERTA ROOTFORGE — Silence Is The Only Unbreakable Code
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val firstUseBootstrap by lazy {
        FirstUseBootstrapManager(applicationContext)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        lifecycleScope.launch {
            EmbeddedCompanionExporter(applicationContext).exportAll()
            try {
                firstUseBootstrap.tryBootstrap()
            } catch (t: Throwable) {
                Log.e("ROOTFORGE", "First-use bootstrap failed", t)
            }
        }

        setContent {
            OmertaTheme {
                OmertaRootforgeNavHost()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        lifecycleScope.launch {
            try {
                firstUseBootstrap.tryBootstrap()
            } catch (t: Throwable) {
                Log.e("ROOTFORGE", "Resume bootstrap failed", t)
            }
        }
    }
}
