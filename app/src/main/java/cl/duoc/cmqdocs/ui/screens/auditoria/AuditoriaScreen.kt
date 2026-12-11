package cl.duoc.cmqdocs.ui.screens.auditoria

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.cmqdocs.data.model.AccionAuditoria
import cl.duoc.cmqdocs.data.model.RegistroAcceso
import cl.duoc.cmqdocs.ui.components.BarraSuperior
import cl.duoc.cmqdocs.ui.components.BotonPrincipal
import cl.duoc.cmqdocs.ui.components.Etiqueta
import cl.duoc.cmqdocs.ui.components.PantallaCarga
import cl.duoc.cmqdocs.ui.components.PantallaMensaje
import cl.duoc.cmqdocs.ui.components.ProtegerPantalla
import cl.duoc.cmqdocs.ui.components.Tarjeta
import cl.duoc.cmqdocs.ui.components.TextoErrorAnimado
import cl.duoc.cmqdocs.ui.theme.coloresError
import cl.duoc.cmqdocs.viewmodel.AuditoriaViewModel

@Composable
fun AuditoriaScreen(
    onVolver: () -> Unit,
    viewModel: AuditoriaViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // Datos personales: sin capturas de pantalla ni vista previa en apps recientes.
    ProtegerPantalla()

    Scaffold(topBar = { BarraSuperior("Auditoría de accesos", onVolver) }) { padding ->
        val error = state.error
        when {
            state.cargando -> PantallaCarga(Modifier.padding(padding))
            error != null -> PantallaMensaje(error, Modifier.padding(padding))
            else -> LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                state.origen?.let { origen ->
                    item {
                        Text(
                            origen,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Solo incidentes (${state.totalIncidentes})", style = MaterialTheme.typography.titleSmall)
                        Switch(checked = state.soloIncidentes, onCheckedChange = viewModel::onSoloIncidentesChange)
                    }
                }
                if (state.visibles.isEmpty()) {
                    item { Text("Sin registros para mostrar.") }
                }
                items(state.visibles, key = { it.id }) { registro -> FilaRegistro(registro) }
                // Con backend el registro llega por páginas: se pide la siguiente solo si el usuario la quiere ver.
                if (state.hayMas) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            state.totalServidor?.let { total ->
                                Text(
                                    "Mostrando ${state.registros.size} de $total registros",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextoErrorAnimado(state.errorCargarMas)
                            BotonPrincipal("Cargar más", viewModel::cargarMas, cargando = state.cargandoMas)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilaRegistro(registro: RegistroAcceso) {
    val esIncidente = registro.accion == AccionAuditoria.INTENTO_FALLIDO ||
        registro.accion == AccionAuditoria.ACCESO_DENEGADO
    Tarjeta {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (esIncidente) {
                Etiqueta(registro.accion.etiqueta, Icons.Filled.Warning, coloresError())
            } else {
                Text(registro.accion.etiqueta, style = MaterialTheme.typography.titleSmall)
            }
            Text(registro.detalle, style = MaterialTheme.typography.bodyMedium)
            Text(
                "${registro.usuario} · ${registro.fechaHora}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
