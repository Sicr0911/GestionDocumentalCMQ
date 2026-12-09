package cl.duoc.cmqdocs.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import cl.duoc.cmqdocs.data.model.EstadoDocumento

// Paleta institucional sobria (salud): verde azulado como color principal y grises neutros.
val Verde40 = Color(0xFF00696E)
val Verde80 = Color(0xFF7CCFD3)
val VerdeContenedor40 = Color(0xFFDDEFF0)
val VerdeContenedor80 = Color(0xFF0E4A4E)
val VerdeOscuro = Color(0xFF00373A)

val Azul40 = Color(0xFF47585C)
val Azul80 = Color(0xFFB1CBD0)

val Error40 = Color(0xFFB3261E)
val Error80 = Color(0xFFFFB4AB)

/** Color de texto e ícono, y su fondo suave. */
data class ColoresEstado(val contenido: Color, val fondo: Color)

// Colores de estado (siempre acompañados de ícono y texto), legibles en tema claro y oscuro.
@Composable
fun coloresExito(): ColoresEstado =
    if (isSystemInDarkTheme()) ColoresEstado(Color(0xFF9BD8A0), Color(0xFF1B3A20))
    else ColoresEstado(Color(0xFF1E6B26), Color(0xFFE6F3E7))

@Composable
fun coloresAtencion(): ColoresEstado =
    if (isSystemInDarkTheme()) ColoresEstado(Color(0xFFF2C178), Color(0xFF402D0C))
    else ColoresEstado(Color(0xFF7F4A00), Color(0xFFFCF1DF))

@Composable
fun coloresError(): ColoresEstado =
    if (isSystemInDarkTheme()) ColoresEstado(Color(0xFFFFB4AB), Color(0xFF4A1C19))
    else ColoresEstado(Color(0xFFA3211A), Color(0xFFFBE9E7))

@Composable
fun coloresDe(estado: EstadoDocumento): ColoresEstado = when (estado) {
    EstadoDocumento.APROBADO -> coloresExito()
    EstadoDocumento.PENDIENTE -> coloresAtencion()
    EstadoDocumento.RECHAZADO -> coloresError()
}
