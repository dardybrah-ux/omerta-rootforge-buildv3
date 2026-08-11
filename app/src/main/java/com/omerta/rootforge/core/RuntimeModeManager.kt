package com.omerta.rootforge.core

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities

class RuntimeModeManager(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(
        "rootforge_runtime_mode",
        Context.MODE_PRIVATE,
    )

    var offlineMode: Boolean
        get() = prefs.getBoolean("offline_mode", false)
        set(value) {
            prefs.edit().putBoolean("offline_mode", value).apply()
        }

    fun networkAvailable(): Boolean {
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE)
            as ConnectivityManager
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    fun effectiveLabel(): String = when {
        offlineMode -> "OFFLINE MODE"
        networkAvailable() -> "ONLINE MODE"
        else -> "OFFLINE (NO NETWORK)"
    }

    fun allowNetworkOperation(): Boolean = !offlineMode && networkAvailable()
}
