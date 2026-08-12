package com.omerta.rootforge

import android.os.Bundle
import android.util.Log
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import com.omerta.rootforge.core.EmbeddedCompanionExporter
import com.omerta.rootforge.core.FirstUseBootstrapManager
import com.omerta.rootforge.ui.navigation.OmertaRootforgeNavHost
import com.omerta.rootforge.ui.security.OwnerVaultGate
import com.omerta.rootforge.ui.theme.OmertaTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

/**
 * OMERTA ROOTFORGE — Silence Is The Only Unbreakable Code
 */
@AndroidEntryPoint
class MainActivity : FragmentActivity() {
    private val firstUseBootstrap by lazy {
        FirstUseBootstrapManager(applicationContext)
    }
    private val sessionBootstrapStarted = AtomicBoolean(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Prevent protected ROOTFORGE screens appearing in screenshots or recents previews.
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)

        setContent {
            OmertaTheme {
                OwnerVaultGate(
                    activity = this,
                    onUnlocked = { startProtectedBootstrap() },
                ) {
                    OmertaRootforgeNavHost()
                }
            }
        }
    }

    override fun onStop() {
        sessionBootstrapStarted.set(false)
        super.onStop()
    }

    private fun startProtectedBootstrap() {
        if (!sessionBootstrapStarted.compareAndSet(false, true)) return

        lifecycleScope.launch {
            EmbeddedCompanionExporter(applicationContext).exportAll()
            try {
                firstUseBootstrap.tryBootstrap()
            } catch (t: Throwable) {
                Log.e("ROOTFORGE", "Protected bootstrap failed", t)
            }
        }
    }
}
