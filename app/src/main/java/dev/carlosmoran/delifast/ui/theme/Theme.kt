package dev.carlosmoran.delifast.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColorScheme = lightColorScheme(
    primary = Naranja,
    secondary = Rojo,
    primaryContainer = NaranjaClaro,
    onBackground = GrisOscuro,
)

private val DarkColorScheme = darkColorScheme(
    primary = Naranja,
    secondary = Rojo,
)

@Composable
fun DeliFastTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = Typography,
        content = content
    )
}
