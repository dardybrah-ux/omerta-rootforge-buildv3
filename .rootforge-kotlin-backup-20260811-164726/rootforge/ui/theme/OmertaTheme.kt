package com.omerta.rootforge.ui.theme

import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage

// OMERTA brand defaults — "Silence Is The Only Unbreakable Code"
val OmertaBlack = Color(0xFF0A0A0A)
val OmertaCrimson = Color(0xFFB01030)
val OmertaSilver = Color(0xFFC9C9C9)
val OmertaSurface = Color(0xFF161616)

fun omertaColorScheme(primaryHex: String?, backgroundHex: String?, accentHex: String?) = darkColorScheme(
    primary = primaryHex?.toColorOrNull() ?: OmertaCrimson,
    secondary = accentHex?.toColorOrNull() ?: OmertaSilver,
    background = backgroundHex?.toColorOrNull() ?: OmertaBlack,
    surface = backgroundHex?.toColorOrNull()?.let { it.copy(alpha = 1f) } ?: OmertaSurface,
    onPrimary = Color.White,
    onBackground = OmertaSilver,
    onSurface = OmertaSilver,
)

private fun String.toColorOrNull(): Color? = try {
    Color(android.graphics.Color.parseColor(this))
} catch (e: Exception) {
    null
}

/**
 * Applies the person's saved OMERTA customization (colors, custom background image,
 * logo) around whatever screen content is passed in. Every OMERTA app uses this same
 * pattern so branding stays consistent and fully swappable across the suite.
 */
@Composable
fun OmertaTheme(content: @Composable () -> Unit) {
    val vm: ThemeViewModel = hiltViewModel()
    val primary by vm.primaryColor.collectAsState()
    val background by vm.backgroundColor.collectAsState()
    val accent by vm.accentColor.collectAsState()
    val backgroundImage by vm.backgroundImageUri.collectAsState()

    MaterialTheme(colorScheme = omertaColorScheme(primary, background, accent)) {
        Box(modifier = Modifier.fillMaxSize()) {
            backgroundImage?.let { uri ->
                AsyncImage(
                    model = Uri.parse(uri),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            }
            content()
        }
    }
}
