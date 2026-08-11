package com.omerta.rootforge.data.network

/**
 * OMERTA ROOTFORGE — BackendConfig
 * Silence Is The Only Unbreakable Code
 *
 * Replaces the original app's Config.kt, which hardcoded:
 *   - EXPO_PUBLIC_RORK_TOOLKIT_SECRET_KEY (a live-looking secret shipped in cleartext)
 *   - three dead/ephemeral Rork platform URLs (api.rork.com, toolkit.rork.com,
 *     a *.rorktest.dev throwaway domain, and a backend URL whose subdomain was
 *     literally a leaked AI prompt)
 *
 * There is no secret and no hardcoded remote host here. The person pairs the app
 * to *their own* OMERTA ROOTFORGE BACKEND (running in Termux or on a PC on the
 * same network) by entering its address and the token it printed on first boot,
 * via Settings > Backend Connection. Both are persisted locally in
 * BackendPreferences (DataStore), never compiled into the APK.
 */
object BackendConfigDefaults {
    // A sane default for "backend running in Termux on the same device" — the
    // person can point this at a remote host:port instead in Settings.
    const val DEFAULT_BASE_URL = "http://127.0.0.1:8642/"
}
