package com.connor.presenter.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * Material3 theme tinted with a custom brand blue. Picks light vs. dark
 * from the system setting so the app follows the device theme.
 */
@Composable
fun PresenterTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) darkScheme else lightScheme,
        content = content,
    )
}

private val brand = Color(0xFF007FAF)

/** Dark scheme - same navy/teal palette the app shipped with. */
private val darkScheme: ColorScheme = darkColorScheme(
    primary = brand,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF115274),
    onPrimaryContainer = Color(0xFFBFE3F5),
    background = Color(0xFF030E16),
    onBackground = Color(0xFFEAEFF3),
    surface = Color(0xFF0E1C28),
    onSurface = Color(0xFFEAEFF3),
    secondary = Color(0xFF3AC1EB),
    onSecondary = Color(0xFF030E16),
)

/** Light scheme mirroring the dark palette at daytime brightness. */
private val lightScheme: ColorScheme = lightColorScheme(
    primary = brand,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCDE6F4),
    onPrimaryContainer = Color(0xFF0B3A52),
    background = Color(0xFFF5F8FB),
    onBackground = Color(0xFF0B1B27),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0B1B27),
    secondary = Color(0xFF00789B),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFBFE6F4),
    onSecondaryContainer = Color(0xFF0B3A52),
)
