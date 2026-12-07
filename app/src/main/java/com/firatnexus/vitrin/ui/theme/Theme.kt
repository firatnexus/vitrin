package com.firatnexus.vitrin.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable

object V {
    val colors: VitrinColors @Composable @ReadOnlyComposable get() = LocalVitrinColors.current
    val type: VitrinType @Composable @ReadOnlyComposable get() = LocalVitrinType.current
    val reduceMotion: Boolean @Composable @ReadOnlyComposable get() = LocalReduceMotion.current
}

@Composable
fun VitrinTheme(
    dark: Boolean,
    reduceMotion: Boolean,
    palette: com.firatnexus.vitrin.data.PaletteId = com.firatnexus.vitrin.data.PaletteId.Ink,
    content: @Composable () -> Unit,
) {
    val c = Palettes.of(palette, dark)
    val scheme = if (dark) {
        darkColorScheme(
            primary = c.brand, onPrimary = c.onBrand, background = c.canvas, onBackground = c.ink,
            surface = c.surface, onSurface = c.ink, surfaceVariant = c.surfaceAlt, onSurfaceVariant = c.ink2,
            outline = c.hairline, outlineVariant = c.hairline, error = c.danger,
            surfaceContainerHigh = c.surface, surfaceContainer = c.surface, surfaceContainerHighest = c.surfaceAlt,
        )
    } else {
        lightColorScheme(
            primary = c.brand, onPrimary = c.onBrand, background = c.canvas, onBackground = c.ink,
            surface = c.surface, onSurface = c.ink, surfaceVariant = c.surfaceAlt, onSurfaceVariant = c.ink2,
            outline = c.hairline, outlineVariant = c.hairline, error = c.danger,
            surfaceContainerHigh = c.surface, surfaceContainer = c.surface, surfaceContainerHighest = c.surfaceAlt,
        )
    }
    CompositionLocalProvider(
        LocalVitrinColors provides c,
        LocalVitrinType provides VitrinType(),
        LocalReduceMotion provides reduceMotion,
    ) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
