package dev.carlosmoran.delifast.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

// Colores de Figma repartidos en los "roles" de Material 3.
// Los componentes leen siempre MaterialTheme.colorScheme.xxx, nunca un color fijo,
// para que el modo oscuro funcione solo.
private val ColoresClaros = lightColorScheme(
    primary = MarcaRojo,
    onPrimary = NeutroBlanco,
    primaryContainer = MarcaRojoClaro,
    onPrimaryContainer = MarcaRojo,
    secondary = MarcaNaranja,
    onSecondary = NeutroBlanco,
    tertiary = EstadoExito,
    background = NeutroFondo,
    onBackground = NeutroTexto,
    surface = NeutroBlanco,
    onSurface = NeutroTexto,
    surfaceVariant = NeutroFondo,
    onSurfaceVariant = NeutroTextoSecundario,
    surfaceContainerHighest = NeutroBorde, // fondo del "mapa" y de elementos grises
    outline = NeutroBorde,
    outlineVariant = NeutroBorde,
    error = MarcaRojo,
)

private val ColoresOscuros = darkColorScheme(
    primary = MarcaRojo,
    onPrimary = NeutroBlanco,
    primaryContainer = MarcaRojo.copy(alpha = 0.18f),
    onPrimaryContainer = NeutroBlanco,
    secondary = MarcaNaranja,
    onSecondary = NeutroBlanco,
    tertiary = EstadoExito,
    background = OscuroFondo,
    onBackground = OscuroTexto,
    surface = OscuroSuperficie,
    onSurface = OscuroTexto,
    surfaceVariant = OscuroFondo,
    onSurfaceVariant = OscuroTextoSecundario,
    surfaceContainerHighest = OscuroBorde,
    outline = OscuroBorde,
    outlineVariant = OscuroBorde,
    error = MarcaRojo,
)

// Radios de esquina de Figma: chips 999 (pastilla), campos y botones 12, tarjetas 16.
val Formas = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
)

@Composable
fun DeliFastTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) ColoresOscuros else ColoresClaros,
        typography = Typography,
        shapes = Formas,
        content = content
    )
}
