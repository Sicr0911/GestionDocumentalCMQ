package cl.duoc.cmqdocs.ui.screens.documento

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
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.cmqdocs.data.model.Documento
import cl.duoc.cmqdocs.ui.components.BarraSuperior
import cl.duoc.cmqdocs.ui.components.CampoFormulario
import cl.duoc.cmqdocs.ui.components.EstadoChip
import cl.duoc.cmqdocs.ui.components.PantallaCarga
import cl.duoc.cmqdocs.ui.components.PantallaMensaje
import cl.duoc.cmqdocs.viewmodel.DocumentoViewModel

@Composable
fun DocumentoDetalleScreen(
    documentoId: Int,
    recienCreado: Boolean,
    onEditar: (Int) -> Unit,
    onVolver: () -> Unit,
    viewModel: DocumentoViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(documentoId) { viewModel.cargar(documentoId, recienCreado) }

    LaunchedEffect(state.eliminado) {
        if (state.eliminado) onVolver()
    }

    LaunchedEffect(state.mensaje) {
        state.mensaje?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.mensajeMostrado()
        }
    }

    Scaffold(
        topBar = { BarraSuperior("Documento", onVolver) },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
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
                DatosDocumento(documento)

                if (state.mostrarValidacion) {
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

                if (state.puedeGestionar) {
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
        }
    }
}
