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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import cl.duoc.cmqdocs.data.model.Documento
import cl.duoc.cmqdocs.data.model.EstadoDocumento
import cl.duoc.cmqdocs.data.model.Funcionario
import cl.duoc.cmqdocs.ui.theme.EstadoAprobado
import cl.duoc.cmqdocs.ui.theme.EstadoPendiente
import cl.duoc.cmqdocs.ui.theme.EstadoRechazado

/** Acción que registra actividad del usuario (la entrega MainActivity). Por defecto no hace nada. */
val LocalRegistrarActividad = staticCompositionLocalOf<() -> Unit> { {} }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BarraSuperior(
    titulo: String,
    onVolver: (() -> Unit)? = null
) {
    TopAppBar(
        title = { Text(titulo) },
        navigationIcon = {
            if (onVolver != null) {
                IconButton(onClick = onVolver) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                }
            }
        }
    )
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
        modifier = modifier.fillMaxWidth()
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
        Surface(
            color = if (esError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer,
            shape = CardDefaults.shape,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(if (esError) Icons.Filled.Warning else Icons.Filled.CheckCircle, contentDescription = null)
                Text(ultimo, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

/** Selector simple con menú desplegable (opciones acotadas). */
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
        Box {
            OutlinedButton(
                onClick = { expandido = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "$etiqueta: ${seleccion?.let(textoDe) ?: "Seleccionar"}",
                    modifier = Modifier.weight(1f)
                )
                Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
            }
            DropdownMenu(
                expanded = expandido,
                onDismissRequest = { expandido = false }
            ) {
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
        val (color: Color, icono: ImageVector) = when (actual) {
            EstadoDocumento.APROBADO -> EstadoAprobado to Icons.Filled.CheckCircle
            EstadoDocumento.PENDIENTE -> EstadoPendiente to Icons.Filled.Info
            EstadoDocumento.RECHAZADO -> EstadoRechazado to Icons.Filled.Close
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icono, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
            Text(actual.etiqueta, color = color, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
fun TarjetaDocumento(
    documento: Documento,
    onClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = { onClick(documento.id) },
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(documento.titulo, style = MaterialTheme.typography.titleMedium)
            Text(
                "${documento.tipo.etiqueta} · cargado el ${documento.fechaCarga}",
                style = MaterialTheme.typography.bodyMedium
            )
            EstadoChip(documento.estado)
            when {
                documento.estaVencido() -> AvisoLinea("Vencido el ${documento.fechaVencimiento}", EstadoRechazado)
                documento.venceProximamente() -> AvisoLinea("Vence el ${documento.fechaVencimiento}", EstadoPendiente)
            }
        }
    }
}

@Composable
private fun AvisoLinea(texto: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(Icons.Filled.Warning, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
        Text(texto, color = color, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
fun TarjetaFuncionario(
    funcionario: Funcionario,
    onClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = { onClick(funcionario.id) },
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(funcionario.nombre, style = MaterialTheme.typography.titleMedium)
            Text("${funcionario.cargo} · ${funcionario.centroSalud}", style = MaterialTheme.typography.bodyMedium)
            Text(
                "RUT ${funcionario.rut} · ${if (funcionario.activo) "Activo" else "Inactivo"}",
                style = MaterialTheme.typography.bodySmall
            )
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
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(mensaje, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyLarge)
        if (textoBoton != null) {
            OutlinedButton(onClick = onBoton, modifier = Modifier.padding(top = 16.dp)) {
                Text(textoBoton)
            }
        }
    }
}

/** Se muestra cuando el Repository entregó datos de la base local por falta de red. */
@Composable
fun AvisoSinConexion(modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        shape = CardDefaults.shape,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Filled.Warning, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(
                "Sin conexión: mostrando la última información guardada. Puede no estar actualizada.",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

/** Recordatorio visible de que el MVP trabaja solo con datos ficticios. */
@Composable
fun AvisoDatosFicticios(modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = CardDefaults.shape,
        modifier = modifier.fillMaxWidth()
    ) {
        Text(
            "Ambiente académico: todos los datos son ficticios.",
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        )
    }
}
