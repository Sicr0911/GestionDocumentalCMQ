package cl.duoc.cmqdocs.ui.screens.documento

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import cl.duoc.cmqdocs.data.archivos.AlmacenArchivos
import cl.duoc.cmqdocs.viewmodel.TiposArchivo
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.cmqdocs.ui.components.ProtegerPantalla
import cl.duoc.cmqdocs.data.model.Documento
import cl.duoc.cmqdocs.ui.components.BarraSuperior
import cl.duoc.cmqdocs.ui.components.CampoFormulario
import cl.duoc.cmqdocs.ui.components.EstadoChip
import cl.duoc.cmqdocs.ui.components.ImagenDocumento
import cl.duoc.cmqdocs.ui.components.MensajeAnimado
import cl.duoc.cmqdocs.ui.components.PantallaCarga
import cl.duoc.cmqdocs.ui.components.PantallaMensaje
import cl.duoc.cmqdocs.viewmodel.DocumentoViewModel
import kotlinx.coroutines.delay

@Composable
fun DocumentoDetalleScreen(
    documentoId: Int,
    recienCreado: Boolean,
    onEditar: (Int) -> Unit,
    onVolver: () -> Unit,
    viewModel: DocumentoViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    // Datos personales: sin capturas de pantalla ni vista previa en apps recientes.
    ProtegerPantalla()

    LaunchedEffect(documentoId) { viewModel.cargar(documentoId, recienCreado) }

    LaunchedEffect(state.eliminado) {
        if (state.eliminado) onVolver()
    }

    // El mensaje se oculta solo; al cambiar a null, AnimatedVisibility anima la salida.
    LaunchedEffect(state.mensaje) {
        if (state.mensaje != null) {
            delay(2500)
            viewModel.mensajeMostrado()
        }
    }

    Scaffold(topBar = { BarraSuperior("Documento", onVolver) }) { padding ->
        val error = state.error
        val documento = state.documento
        when {
            state.cargando -> PantallaCarga(Modifier.padding(padding))
            error != null -> PantallaMensaje(error, Modifier.padding(padding), "Reintentar", viewModel::reintentar)
            documento == null -> PantallaMensaje("No se encontró el documento", Modifier.padding(padding))
            else -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MensajeAnimado(state.mensaje, state.mensajeEsError)

                DatosDocumento(documento)

                // Archivo adjunto guardado en el teléfono: se abre con el visor y queda en la auditoría.
                val ruta = documento.rutaImagen
                if (ruta != null) {
                    Button(
                        onClick = {
                            if (AlmacenArchivos.abrir(context, ruta, documento.nombreArchivo)) {
                                viewModel.registrarApertura()
                            } else {
                                viewModel.avisarNoSePudoAbrir()
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Abrir archivo") }
                } else {
                    Text(
                        "Documento de demostración: el archivo original no está en este teléfono.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                // Al aprobar o rechazar, estas acciones dejan de aplicar y salen con animación.
                AnimatedVisibility(visible = state.mostrarValidacion) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Validación", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = viewModel::abrirRechazo,
                                enabled = !state.procesando,
                                modifier = Modifier.weight(1f)
                            ) { Text("Rechazar") }
                            Button(
                                onClick = viewModel::aprobar,
                                enabled = !state.procesando,
                                modifier = Modifier.weight(1f)
                            ) { Text("Aprobar") }
                        }
                    }
                }

                AnimatedVisibility(visible = state.puedeGestionar) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Gestión", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = viewModel::pedirEliminar,
                                enabled = !state.procesando,
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                modifier = Modifier.weight(1f)
                            ) { Text("Eliminar") }
                            OutlinedButton(
                                onClick = { onEditar(documento.id) },
                                enabled = !state.procesando,
                                modifier = Modifier.weight(1f)
                            ) { Text("Editar") }
                        }
                    }
                }
            }
        }
    }

    if (state.mostrandoRechazo) {
        AlertDialog(
            onDismissRequest = viewModel::cerrarRechazo,
            title = { Text("Rechazar documento") },
            text = {
                CampoFormulario(
                    valor = state.motivoRechazo,
                    etiqueta = "Motivo del rechazo",
                    error = state.errorMotivo,
                    onValorChange = viewModel::onMotivoChange,
                    ayuda = "El funcionario verá este motivo",
                    singleLine = false
                )
            },
            confirmButton = {
                TextButton(
                    onClick = viewModel::confirmarRechazo,
                    enabled = !state.procesando,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("Rechazar") }
            },
            dismissButton = {
                TextButton(onClick = viewModel::cerrarRechazo) { Text("Cancelar") }
            }
        )
    }

    if (state.confirmandoEliminar) {
        AlertDialog(
            onDismissRequest = viewModel::cancelarEliminar,
            title = { Text("¿Eliminar documento?") },
            text = { Text("Se borrará del expediente. La eliminación queda registrada en la auditoría.") },
            confirmButton = {
                TextButton(
                    onClick = viewModel::confirmarEliminar,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = viewModel::cancelarEliminar) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun DatosDocumento(documento: Documento) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(documento.titulo, style = MaterialTheme.typography.titleLarge)
            EstadoChip(documento.estado)
            Text("Tipo: ${documento.tipo.etiqueta}")
            Text("Archivo: ${documento.nombreArchivo}")
            Text("Fecha de carga: ${documento.fechaCarga}")
            Text("Cargado por: ${documento.cargadoPor}")
            documento.fechaVencimiento?.let {
                Text(
                    "Vencimiento: $it" + if (documento.estaVencido()) " (vencido)" else "",
                    color = if (documento.estaVencido()) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                )
            }
            documento.observacion?.let { Text("Observación: $it") }
            // Vista previa solo para imágenes; los PDF se abren con el botón "Abrir archivo".
            documento.rutaImagen?.takeIf { TiposArchivo.esImagen(documento.nombreArchivo) }?.let { ImagenDocumento(it) }
        }
    }
}
