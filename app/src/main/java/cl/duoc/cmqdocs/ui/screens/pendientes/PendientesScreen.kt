package cl.duoc.cmqdocs.ui.screens.pendientes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.cmqdocs.ui.components.AvisoSinConexion
import cl.duoc.cmqdocs.ui.components.BarraSuperior
import cl.duoc.cmqdocs.ui.components.PantallaCarga
import cl.duoc.cmqdocs.ui.components.PantallaMensaje
import cl.duoc.cmqdocs.ui.components.TarjetaDocumento
import cl.duoc.cmqdocs.viewmodel.PendientesViewModel

@Composable
fun PendientesScreen(
    onVerDocumento: (Int) -> Unit,
    onVolver: () -> Unit,
    viewModel: PendientesViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    // Se recarga al volver desde el detalle, donde el documento pudo ser aprobado o rechazado.
    LaunchedEffect(Unit) { viewModel.cargar() }

    Scaffold(topBar = { BarraSuperior("Pendientes de validación", onVolver) }) { padding ->
        val error = state.error
        when {
            state.cargando -> PantallaCarga(Modifier.padding(padding))
            error != null -> PantallaMensaje(error, Modifier.padding(padding), "Reintentar", viewModel::cargar)
            state.documentos.isEmpty() -> PantallaMensaje("No hay documentos pendientes. ¡Todo al día!", Modifier.padding(padding))
            else -> LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (state.desdeCache) item { AvisoSinConexion() }
                items(state.documentos, key = { it.id }) { documento ->
                    TarjetaDocumento(documento, onClick = onVerDocumento)
                }
            }
        }
    }
}
