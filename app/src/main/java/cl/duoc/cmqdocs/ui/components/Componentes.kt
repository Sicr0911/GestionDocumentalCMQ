package cl.duoc.cmqdocs.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cl.duoc.cmqdocs.data.model.Documento
import cl.duoc.cmqdocs.data.model.EstadoDocumento
import cl.duoc.cmqdocs.data.model.Funcionario
import cl.duoc.cmqdocs.ui.theme.ColoresEstado
import cl.duoc.cmqdocs.ui.theme.coloresAtencion
import cl.duoc.cmqdocs.ui.theme.coloresDe
import cl.duoc.cmqdocs.ui.theme.coloresError
import cl.duoc.cmqdocs.ui.theme.coloresExito

/** Acción que registra actividad del usuario (la entrega MainActivity). Por defecto no hace nada. */
val LocalRegistrarActividad = staticCompositionLocalOf<() -> Unit> { {} }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BarraSuperior(
    titulo: String,
    onVolver: (() -> Unit)? = null
) {
    Column {
        TopAppBar(
            title = { Text(titulo, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            navigationIcon = {
                if (onVolver != null) {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                }
            }
        )
        HorizontalDivider()
    }
}

@Composable
fun CampoFormulario(
    valor: String,
    etiqueta: String,
    error: String?,
    onValorChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    ayuda: String? = null,
    singleLine: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None
) {
    // Escribir con el teclado (o dentro de un diálogo) no llega a Activity.onUserInteraction:
    // se informa aquí para que el cierre por inactividad no corte a quien está escribiendo.
    val registrarActividad = LocalRegistrarActividad.current
    OutlinedTextField(
        value = valor,
        onValueChange = {
            registrarActividad()
            onValorChange(it)
        },
        label = { Text(etiqueta) },
        isError = error != null,
        // El error se comunica con color, ícono y texto; el texto cambia con una transición suave.
        trailingIcon = if (error != null) {
            { Icon(Icons.Filled.Warning, contentDescription = "Campo con error") }
        } else {
            null
        },
        supportingText = {
            Crossfade(targetState = error ?: ayuda.orEmpty(), label = "textoDeApoyo") { texto ->
                Text(texto)
            }
        },
        singleLine = singleLine,
        keyboardOptions = keyboardOptions,
        visualTransformation = visualTransformation,
        shape = MaterialTheme.shapes.small,
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
fun BotonPrincipal(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    habilitado: Boolean = true,
    cargando: Boolean = false
) {
    Button(
        onClick = onClick,
        enabled = habilitado && !cargando,
        shape = MaterialTheme.shapes.small,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
    ) {
        // Mientras se procesa, el texto se transforma en un indicador de carga.
        Crossfade(targetState = cargando, label = "botonCargando") { estaCargando ->
            if (estaCargando) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
            } else {
                Text(texto)
            }
        }
    }
}

/** Texto de error que aparece y desaparece con animación según exista un mensaje. */
@Composable
fun TextoErrorAnimado(error: String?, modifier: Modifier = Modifier) {
    // Conserva el último mensaje para que siga visible mientras termina la animación de salida.
    var ultimo by remember { mutableStateOf(error.orEmpty()) }
    LaunchedEffect(error) {
        if (error != null) ultimo = error
    }
    AnimatedVisibility(
        visible = error != null,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
        modifier = modifier
    ) {
        Text(ultimo, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
    }
}

/** Botón de segunda importancia. [peligro] lo marca en rojo (rechazar, eliminar, cerrar sesión). */
@Composable
fun BotonSecundario(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    habilitado: Boolean = true,
    peligro: Boolean = false
) {
    val color = if (peligro) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    OutlinedButton(
        onClick = onClick,
        enabled = habilitado,
        shape = MaterialTheme.shapes.small,
        colors = ButtonDefaults.outlinedButtonColors(contentColor = color),
        border = BorderStroke(1.dp, if (habilitado) color else MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
    ) { Text(texto) }
}

/** Contenedor base de la app: superficie plana con borde fino. */
@Composable
fun Tarjeta(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colores = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface)
    val borde = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    val ancho = modifier.fillMaxWidth()
    if (onClick != null) {
        OutlinedCard(onClick = onClick, modifier = ancho, colors = colores, border = borde, content = content)
    } else {
        OutlinedCard(modifier = ancho, colors = colores, border = borde, content = content)
    }
}

/** Título de una sección; los lectores de pantalla lo anuncian como encabezado. */
@Composable
fun TituloSeccion(texto: String, modifier: Modifier = Modifier) {
    Text(
        texto,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.semantics { heading() }
    )
}

/** Par etiqueta / valor alineado en dos columnas. */
@Composable
fun FilaDato(etiqueta: String, valor: String, destacarError: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            etiqueta,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.38f)
        )
        Text(
            valor,
            style = MaterialTheme.typography.bodyMedium,
            color = if (destacarError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(0.62f)
        )
    }
}

/** Círculo con las iniciales de una persona. Es decorativo: el nombre va siempre al lado. */
@Composable
fun Iniciales(nombre: String, modifier: Modifier = Modifier) {
    val iniciales = nombre.split(" ")
        .filter { it.firstOrNull()?.isLetter() == true }
        .take(2)
        .joinToString("") { it.first().uppercase() }
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = modifier.size(44.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(iniciales, style = MaterialTheme.typography.titleSmall)
        }
    }
}

/** Etiqueta compacta: ícono + texto + color (no se comunica solo con color). */
@Composable
fun Etiqueta(texto: String, icono: ImageVector, colores: ColoresEstado) {
    Surface(color = colores.fondo, contentColor = colores.contenido, shape = MaterialTheme.shapes.extraSmall) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icono, contentDescription = null, modifier = Modifier.size(16.dp))
            Text(texto, style = MaterialTheme.typography.labelMedium)
        }
    }
}

/** Banda informativa a todo el ancho. */
@Composable
private fun Banda(texto: String, icono: ImageVector, colores: ColoresEstado, modifier: Modifier = Modifier) {
    Surface(
        color = colores.fondo,
        contentColor = colores.contenido,
        shape = MaterialTheme.shapes.small,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icono, contentDescription = null, modifier = Modifier.size(20.dp))
            Text(texto, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/** Confirmación que entra desde abajo y se desvanece; comunica el resultado de una acción. */
@Composable
fun MensajeAnimado(mensaje: String?, esError: Boolean = false, modifier: Modifier = Modifier) {
    var ultimo by remember { mutableStateOf(mensaje.orEmpty()) }
    LaunchedEffect(mensaje) {
        if (mensaje != null) ultimo = mensaje
    }
    AnimatedVisibility(
        visible = mensaje != null,
        enter = fadeIn() + slideInVertically(initialOffsetY = { it / 2 }),
        exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 2 }),
        modifier = modifier
    ) {
        Banda(
            ultimo,
            if (esError) Icons.Filled.Warning else Icons.Filled.CheckCircle,
            if (esError) coloresError() else coloresExito()
        )
    }
}

/** Selector con menú desplegable (opciones acotadas), con el mismo aspecto que los campos de texto. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> SelectorOpciones(
    etiqueta: String,
    seleccion: T?,
    opciones: List<T>,
    textoDe: (T) -> String,
    onSeleccionar: (T) -> Unit,
    error: String? = null,
    modifier: Modifier = Modifier
) {
    var expandido by remember { mutableStateOf(false) }
    Column(modifier = modifier.fillMaxWidth()) {
        ExposedDropdownMenuBox(expanded = expandido, onExpandedChange = { expandido = it }) {
            OutlinedTextField(
                value = seleccion?.let(textoDe) ?: "Seleccionar",
                onValueChange = {},
                readOnly = true,
                label = { Text(etiqueta) },
                isError = error != null,
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandido) },
                singleLine = true,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
            )
            ExposedDropdownMenu(expanded = expandido, onDismissRequest = { expandido = false }) {
                opciones.forEach { opcion ->
                    DropdownMenuItem(
                        text = { Text(textoDe(opcion)) },
                        onClick = {
                            onSeleccionar(opcion)
                            expandido = false
                        }
                    )
                }
            }
        }
        TextoErrorAnimado(error, Modifier.padding(start = 16.dp, top = 4.dp))
    }
}

/** Estado del documento con ícono + texto + color (no se comunica solo con color). */
@Composable
fun EstadoChip(estado: EstadoDocumento) {
    // Al aprobar o rechazar, el estado anterior se desvanece y aparece el nuevo.
    AnimatedContent(
        targetState = estado,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "estadoDocumento"
    ) { actual ->
        val icono = when (actual) {
            EstadoDocumento.APROBADO -> Icons.Filled.CheckCircle
            EstadoDocumento.PENDIENTE -> Icons.Filled.Info
            EstadoDocumento.RECHAZADO -> Icons.Filled.Close
        }
        Etiqueta(actual.etiqueta, icono, coloresDe(actual))
    }
}

@Composable
fun TarjetaDocumento(
    documento: Documento,
    onClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Tarjeta(onClick = { onClick(documento.id) }, modifier = modifier) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Column {
                    Text(documento.titulo, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${documento.tipo.etiqueta} · cargado el ${documento.fechaCarga}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                EstadoChip(documento.estado)
                when {
                    documento.estaVencido() ->
                        Etiqueta("Vencido el ${documento.fechaVencimiento}", Icons.Filled.Warning, coloresError())
                    documento.venceProximamente() ->
                        Etiqueta("Vence el ${documento.fechaVencimiento}", Icons.Filled.Warning, coloresAtencion())
                }
            }
            FlechaDetalle()
        }
    }
}

/** Indica que la fila abre otra pantalla. */
@Composable
fun FlechaDetalle() {
    Icon(
        Icons.AutoMirrored.Filled.KeyboardArrowRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.outline
    )
}

@Composable
fun TarjetaFuncionario(
    funcionario: Funcionario,
    onClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Tarjeta(onClick = { onClick(funcionario.id) }, modifier = modifier) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Iniciales(funcionario.nombre)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(funcionario.nombre, style = MaterialTheme.typography.titleMedium)
                Text("${funcionario.cargo} · ${funcionario.centroSalud}", style = MaterialTheme.typography.bodyMedium)
                Text(
                    "RUT ${funcionario.rut} · ${if (funcionario.activo) "Activo" else "Inactivo"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            FlechaDetalle()
        }
    }
}

@Composable
fun PantallaCarga(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

@Composable
fun PantallaMensaje(
    mensaje: String,
    modifier: Modifier = Modifier,
    textoBoton: String? = null,
    onBoton: () -> Unit = {}
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            Icons.Filled.Info,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.outline,
            modifier = Modifier.size(40.dp)
        )
        Text(
            mensaje,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (textoBoton != null) BotonSecundario(textoBoton, onBoton)
    }
}

/** Se muestra cuando el Repository entregó datos de la base local por falta de red. */
@Composable
fun AvisoSinConexion(modifier: Modifier = Modifier) {
    Banda(
        "Sin conexión: mostrando la última información guardada. Puede no estar actualizada.",
        Icons.Filled.Warning,
        coloresAtencion(),
        modifier
    )
}

/** Recordatorio visible de que el MVP trabaja solo con datos ficticios. */
@Composable
fun AvisoDatosFicticios(modifier: Modifier = Modifier) {
    Text(
        "Ambiente académico: todos los datos son ficticios.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = modifier.fillMaxWidth()
    )
}

/**
 * Deslizar hacia abajo para actualizar desde el servidor. [content] debe poder desplazarse
 * (por ejemplo un LazyColumn o una Column con verticalScroll) para que el gesto funcione.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContenedorActualizable(
    actualizando: Boolean,
    onActualizar: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    PullToRefreshBox(isRefreshing = actualizando, onRefresh = onActualizar, modifier = modifier) {
        content()
    }
}
