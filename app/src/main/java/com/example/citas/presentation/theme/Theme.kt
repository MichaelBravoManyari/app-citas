package com.example.citas.presentation.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val LightColorScheme = lightColorScheme(
    primary            = NavyDark,
    onPrimary          = SurfaceWhite,
    primaryContainer   = AzureContainer,
    onPrimaryContainer = OnAzureContainer,

    secondary          = AzurePrimary,
    onSecondary        = SurfaceWhite,
    secondaryContainer = AzureContainer,
    onSecondaryContainer = OnAzureContainer,

    tertiary           = SuccessGreen,
    onTertiary         = SurfaceWhite,

    background         = SurfaceWhite,
    onBackground       = OnSurfaceDark,

    surface            = SurfaceWhite,
    onSurface          = OnSurfaceDark,
    surfaceVariant     = SurfaceVariant,
    onSurfaceVariant   = OnSurfaceMedium,
    outline            = OnSurfaceMedium,
    outlineVariant     = OutlineVariant,

    error              = ErrorRed,
    errorContainer     = ErrorContainer,
    onErrorContainer   = OnErrorContainer
)

// ─────────────────────────────────────────────────────────────────────────────
// Dark color scheme
// ─────────────────────────────────────────────────────────────────────────────

private val DarkColorScheme = darkColorScheme(
    primary            = NavyDarkDark,
    onPrimary          = NavyDark,
    primaryContainer   = NavyMedium,
    onPrimaryContainer = AzureContainer,

    secondary          = NavyMediumDark,
    onSecondary        = NavyDark,

    tertiary           = SuccessGreen,
    onTertiary         = SurfaceWhite,

    background         = SurfaceDark,
    onBackground       = OnSurfaceDarkDark,

    surface            = SurfaceDark,
    onSurface          = OnSurfaceDarkDark,
    surfaceVariant     = SurfaceVariantDark,
    onSurfaceVariant   = OnSurfaceMediumDark,
    outline            = OnSurfaceMediumDark,
    outlineVariant     = OutlineVariantDark,

    error              = ErrorRed,
    errorContainer     = ErrorContainer,
    onErrorContainer   = OnErrorContainer
)

// ─────────────────────────────────────────────────────────────────────────────
// CitasTheme — entry point for all Composables
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Root Material 3 theme for the Citas app.
 *
 * - Uses dynamic color on Android 12+ (Material You) when [dynamicColor] = true.
 * - Falls back to the hand-crafted [LightColorScheme] / [DarkColorScheme].
 * - Sets the status bar color to match the surface so the top app bar blends in.
 */
@Composable
fun AppointmentsTheme(
    darkTheme:    Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,   // set false to always use brand colors
    content:      @Composable () -> Unit
) {
    val colorScheme = when {
        darkTheme -> DarkColorScheme
        else      -> LightColorScheme
    }

    // Make the status bar transparent so edge-to-edge content shows through.
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.surface.toArgb()
            WindowCompat
                .getInsetsController(window, view)
                .isAppearanceLightStatusBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography  = AppointmentsTypography,
        content     = content
    )
}