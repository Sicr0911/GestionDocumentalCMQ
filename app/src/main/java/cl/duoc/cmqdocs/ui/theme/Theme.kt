package cl.duoc.cmqdocs.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// Se definen también las superficies: los valores por defecto de Material tienen un tono lila.
private val EsquemaClaro = lightColorScheme(
    primary = Verde40,
    onPrimary = Color.White,
    primaryContainer = VerdeContenedor40,
    onPrimaryContainer = VerdeOscuro,
    secondary = Azul40,
    secondaryContainer = Color(0xFFE8EEEF),
    onSecondaryContainer = Color(0xFF2B3A3D),
    error = Error40,
    background = Color(0xFFF6F8F8),
    onBackground = Color(0xFF1A2123),
    surface = Color.White,
    onSurface = Color(0xFF1A2123),
    surfaceVariant = Color(0xFFE8EEEF),
    onSurfaceVariant = Color(0xFF516063),
    outline = Color(0xFF758386),
    outlineVariant = Color(0xFFDCE3E4),
    surfaceTint = Verde40,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color.White,
    surfaceContainerHighest = Color(0xFFE8EEEF)
)

private val EsquemaOscuro = darkColorScheme(
    primary = Verde80,
    onPrimary = VerdeOscuro,
    primaryContainer = VerdeContenedor80,
    onPrimaryContainer = Color(0xFFD3F1F3),
    secondary = Azul80,
    secondaryContainer = Color(0xFF263437),
    onSecondaryContainer = Color(0xFFD5E3E6),
    error = Error80,
    background = Color(0xFF101617),
    onBackground = Color(0xFFE1E7E8),
    surface = Color(0xFF182021),
    onSurface = Color(0xFFE1E7E8),
    surfaceVariant = Color(0xFF263437),
    onSurfaceVariant = Color(0xFFADBBBE),
    outline = Color(0xFF849295),
    outlineVariant = Color(0xFF2F3C3F),
    surfaceTint = Verde80,
    surfaceContainerLowest = Color(0xFF101617),
    surfaceContainerLow = Color(0xFF182021),
    surfaceContainer = Color(0xFF1D2627),
    surfaceContainerHigh = Color(0xFF222C2E),
    surfaceContainerHighest = Color(0xFF263437)
)

private val Formas = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(16.dp)
)

@Composable
fun CMQDocsTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) EsquemaOscuro else EsquemaClaro,
        shapes = Formas,
        typography = Typography,
        content = content
    )
}
