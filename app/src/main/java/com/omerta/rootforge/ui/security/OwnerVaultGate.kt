package com.omerta.rootforge.ui.security

import android.os.Build
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver

@Composable
fun OwnerVaultGate(
    activity: FragmentActivity,
    onUnlocked: () -> Unit = {},
    content: @Composable () -> Unit,
) {
    var unlocked by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Owner authentication required") }

    val executor = remember(activity) {
        ContextCompat.getMainExecutor(activity)
    }

    val prompt = remember(activity) {
        BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(
                    result: BiometricPrompt.AuthenticationResult,
                ) {
                    super.onAuthenticationSucceeded(result)
                    status = "Owner verified"
                    unlocked = true
                }

                override fun onAuthenticationError(
                    errorCode: Int,
                    errString: CharSequence,
                ) {
                    super.onAuthenticationError(errorCode, errString)
                    status = errString.toString()
                    unlocked = false
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    status = "Authentication did not match"
                }
            },
        )
    }

    val promptInfo = remember {
        BiometricPrompt.PromptInfo.Builder()
            .setTitle("ROOTFORGE Owner Vault")
            .setSubtitle("Authenticate to open protected tools and settings")
            .setConfirmationRequired(true)
            .apply {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    setAllowedAuthenticators(
                        androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG or
                            androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
                    )
                } else {
                    @Suppress("DEPRECATION")
                    setDeviceCredentialAllowed(true)
                }
            }
            .build()
    }

    DisposableEffect(activity) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                unlocked = false
                status = "Owner authentication required"
            }
        }
        activity.lifecycle.addObserver(observer)
        onDispose { activity.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(unlocked) {
        if (unlocked) onUnlocked()
    }

    if (unlocked) {
        content()
        return
    }

    Box(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Card(Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    "ROOTFORGE",
                    style = MaterialTheme.typography.headlineMedium,
                )
                Text(
                    "Owner Vault locked",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    status,
                    textAlign = TextAlign.Center,
                )
                Text(
                    "Uses this device's biometric or screen-lock credential. " +
                        "ROOTFORGE locks again whenever it leaves the foreground.",
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                )
                Button(
                    onClick = {
                        status = "Waiting for owner authentication"
                        prompt.authenticate(promptInfo)
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Unlock Owner Vault")
                }
            }
        }
    }
}
