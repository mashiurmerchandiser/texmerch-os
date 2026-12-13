package com.texmerch.os.ui.theme

import android.app.Activity
import android.graphics.Typeface as AndroidTypeface
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.Typeface
import androidx.core.view.WindowCompat
import com.texmerch.os.data.Settings

val Navy = Color(0xFF142B45)
val Charcoal = Color(0xFF252B33)
val Gold = Color(0xFFC6A76A)
val Silver = Color(0xFFDCE2E8)
val accents = mapOf("gold" to Gold, "silver" to Color(0xFF9FB1C1), "indigo" to Color(0xFF7D9BD1), "madder" to Color(0xFFC9707E), "sage" to Color(0xFF93AD8B))

private fun family(name: String): FontFamily = when (name) {
    "serif" -> FontFamily.Serif
    "mono" -> FontFamily.Monospace
    "condensed" -> FontFamily(Typeface(AndroidTypeface.create("sans-serif-condensed", AndroidTypeface.NORMAL)))
    else -> FontFamily.SansSerif
}

private fun Typography.withFamily(f: FontFamily): Typography {
    fun TextStyle.f() = copy(fontFamily = f)
    return copy(
        displayLarge = displayLarge.f(), displayMedium = displayMedium.f(), displaySmall = displaySmall.f(),
        headlineLarge = headlineLarge.f(), headlineMedium = headlineMedium.f(), headlineSmall = headlineSmall.f(),
        titleLarge = titleLarge.f(), titleMedium = titleMedium.f(), titleSmall = titleSmall.f(),
        bodyLarge = bodyLarge.f(), bodyMedium = bodyMedium.f(), bodySmall = bodySmall.f(),
        labelLarge = labelLarge.f(), labelMedium = labelMedium.f(), labelSmall = labelSmall.f()
    )
}

@Composable
fun TexmerchTheme(settings: Settings, content: @Composable () -> Unit) {
    val dark = when (settings.theme) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }
    val accent = accents[settings.accent] ?: Gold
    val scheme = if (dark) darkColorScheme(
        primary = accent, onPrimary = Navy, primaryContainer = Navy, onPrimaryContainer = Silver,
        secondary = Silver, onSecondary = Navy, secondaryContainer = Color(0xFF34465C), onSecondaryContainer = Color.White,
        background = Color(0xFF12171E), onBackground = Color(0xFFEDF0F3),
        surface = Charcoal, onSurface = Color(0xFFEDF0F3), surfaceVariant = Color(0xFF323A45), onSurfaceVariant = Color(0xFFC3CBD4),
        surfaceContainer = Charcoal, surfaceContainerHigh = Color(0xFF2D343E), surfaceContainerHighest = Color(0xFF353D48),
        surfaceContainerLow = Color(0xFF202630), outline = Color(0xFF7D8896)
    ) else lightColorScheme(
        primary = Navy, onPrimary = Color.White, primaryContainer = Silver, onPrimaryContainer = Navy,
        secondary = Color(0xFF725A28), onSecondary = Color.White, secondaryContainer = Color(0xFFEFE3C8), onSecondaryContainer = Navy,
        background = Color(0xFFF4F5F7), onBackground = Charcoal,
        surface = Color.White, onSurface = Charcoal, surfaceVariant = Silver, onSurfaceVariant = Color(0xFF454E59),
        surfaceContainer = Color(0xFFF0F2F5), surfaceContainerHigh = Color(0xFFE9ECF0), surfaceContainerHighest = Silver,
        surfaceContainerLow = Color.White, outline = Color(0xFF6F7985)
    )
    val view = LocalView.current
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = !dark
            isAppearanceLightNavigationBars = !dark
        }
    }
    MaterialTheme(colorScheme = scheme, typography = Typography().withFamily(family(settings.font)), content = content)
}
