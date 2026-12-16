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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.cmqdocs.data.archivos.AlmacenArchivos
import cl.duoc.cmqdocs.data.model.Documento
import cl.duoc.cmqdocs.ui.components.BarraSuperior
import cl.duoc.cmqdocs.ui.components.BotonPrincipal
import cl.duoc.cmqdocs.ui.components.BotonSecundario
import cl.duoc.cmqdocs.ui.components.CampoFormulario
import cl.duoc.cmqdocs.ui.components.EstadoChip
import cl.duoc.cmqdocs.ui.components.FilaDato
import cl.duoc.cmqdocs.ui.components.ImagenDocumento
import cl.duoc.cmqdocs.ui.components.MensajeAnimado
import cl.duoc.cmqdocs.ui.components.PantallaCarga
import cl.duoc.cmqdocs.ui.components.PantallaMensaje
import cl.duoc.cmqdocs.ui.components.ProtegerPantalla
import cl.duoc.cmqdocs.ui.components.Tarjeta
import cl.duoc.cmqdocs.ui.components.TextoErrorAnimado
import cl.duoc.cmqdocs.ui.components.TituloSeccion
import cl.duoc.cmqdocs.viewmodel.DocumentoViewModel
import cl.duoc.cmqdocs.viewmodel.TiposArchivo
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
                    BotonPrincipal(
                        texto = "Abrir archivo",
                        onClick = {
                            if (AlmacenArchivos.abrir(context, ruta, documento.nombreArchivo)) {
                                viewModel.registrarApertura()
                            } else {
                                viewModel.avisarNoSePudoAbrir()
                            }
                        }
                    )
                } else {
                    Text(
                        "El archivo original no está disponible en este teléfono.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                // Al aprobar o rechazar, estas acciones dejan de aplicar y salen con animación.
                AnimatedVisibility(visible = state.mostrarValidacion) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        TituloSeccion("Validación")
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                            BotonSecundario(
                                texto = "Rechazar",
                                onClick = viewModel::abrirRechazo,
                                habilitado = !state.procesando,
                                peligro = true,
                                modifier = Modifier.weight(1f)
                            )
                            BotonPrincipal(
                                texto = "Aprobar",
                                onClick = viewModel::aprobar,
                                habilitado = !state.procesando,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = state.puedeGestionar) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        TituloSeccion("Gestión")
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                            BotonSecundario(
                                texto = "Eliminar",
                                onClick = viewModel::pedirEliminar,
                                habilitado = !state.procesando,
                                peligro = true,
                                modifier = Modifier.weight(1f)
                            )
                            BotonSecundario(
                                texto = "Editar",
                                onClick = { onEditar(documento.id) },
                                habilitado = !state.procesando,
                                modifier = Modifier.weight(1f)
                            )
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
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CampoFormulario(
                        valor = state.motivoRechazo,
                        etiqueta = "Motivo del rechazo",
                        error = state.errorMotivo,
                        onValorChange = viewModel::onMotivoChange,
                        ayuda = "El funcionario verá este motivo",
                        singleLine = false
                    )
                    TextoErrorAnimado(state.errorRechazo)
                }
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
    Tarjeta {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(documento.titulo, style = MaterialTheme.typography.titleLarge)
            EstadoChip(documento.estado)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            FilaDato("Tipo", documento.tipo.etiqueta)
            FilaDato("Archivo", documento.nombreArchivo)
            FilaDato("Fecha de carga", documento.fechaCarga)
            FilaDato("Cargado por", documento.cargadoPor)
            documento.fechaVencimiento?.let {
                FilaDato("Vencimiento", it + if (documento.estaVencido()) " (vencido)" else "", destacarError = documento.estaVencido())
            }
            documento.observacion?.let { FilaDato("Observación", it) }
            // Vista previa solo para imágenes; los PDF se abren con el botón "Abrir archivo".
            documento.rutaImagen?.takeIf { TiposArchivo.esImagen(documento.nombreArchivo) }?.let { ImagenDocumento(it) }
        }
    }
}
