package com.nextprice.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Farben aus dem Entwurf. */
data class Palette(
    val background: Color, val ink: Color, val muted: Color, val glass: Color, val edge: Color,
    val pick: Color, val onPick: Color, val warm: Color, val bubble: Color, val nav: Color,
)

private val Dark = Palette(
    background = Color(0xFF071517), ink = Color(0xFFF3FBFA), muted = Color(0xFFCFE0DF),
    glass = Color.White.copy(alpha = 0.07f), edge = Color.White.copy(alpha = 0.18f),
    pick = Color(0xFFE6FBF7), onPick = Color(0xFF04282C), warm = Color(0xFFFFB86B),
    bubble = Color(0xFF11646A), nav = Color(0xFF122A2D),
)
private val Light = Palette(
    background = Color(0xFFF1F6F5), ink = Color(0xFF062A2D), muted = Color(0xFF2F5053),
    glass = Color.White.copy(alpha = 0.66f), edge = Color(0xFF062A2D).copy(alpha = 0.14f),
    pick = Color(0xFF063F44), onPick = Color.White, warm = Color(0xFFB8431A),
    bubble = Color(0xFFA5D0CB), nav = Color(0xFFF6FBFA),
)

val LocalPalette = staticCompositionLocalOf { Dark }

@Composable
fun NextPriceTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val p = if (dark) Dark else Light
    val base = if (dark) darkColorScheme() else lightColorScheme()
    val scheme = base.copy(
        primary = p.pick, onPrimary = p.onPick, background = p.background, onBackground = p.ink,
        surface = p.background, onSurface = p.ink, onSurfaceVariant = p.muted, outline = p.edge,
    )
    CompositionLocalProvider(LocalPalette provides p) { MaterialTheme(colorScheme = scheme, content = content) }
}
