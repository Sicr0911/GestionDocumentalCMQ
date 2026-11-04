package cl.duoc.cmqdocs.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val EsquemaClaro = lightColorScheme(
    primary = Verde40,
    primaryContainer = VerdeContenedor40,
    secondary = Azul40,
    error = Error40
)

private val EsquemaOscuro = darkColorScheme(
    primary = Verde80,
    primaryContainer = VerdeContenedor80,
    secondary = Azul80,
    error = Error80
)

@Composable
fun CMQDocsTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) EsquemaOscuro else EsquemaClaro,
        typography = Typography,
        content = content
    )
}
