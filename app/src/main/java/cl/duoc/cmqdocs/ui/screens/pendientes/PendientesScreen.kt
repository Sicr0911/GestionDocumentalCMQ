package cl.duoc.cmqdocs.ui.screens.pendientes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.cmqdocs.ui.components.AvisoSinConexion
import cl.duoc.cmqdocs.ui.components.BarraSuperior
import cl.duoc.cmqdocs.ui.components.ContenedorActualizable
import cl.duoc.cmqdocs.ui.components.PantallaCarga
import cl.duoc.cmqdocs.ui.components.PantallaMensaje
import cl.duoc.cmqdocs.ui.components.ProtegerPantalla
import cl.duoc.cmqdocs.ui.components.TarjetaDocumento
import cl.duoc.cmqdocs.viewmodel.PendientesViewModel

@Composable
fun PendientesScreen(
    onVerDocumento: (Int) -> Unit,
    onVolver: () -> Unit,
    viewModel: PendientesViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // Datos personales: sin capturas de pantalla ni vista previa en apps recientes.
    ProtegerPantalla()

    Scaffold(topBar = { BarraSuperior("Pendientes de validación", onVolver) }) { padding ->
        val error = state.error
        when {
            state.cargando -> PantallaCarga(Modifier.padding(padding))
            error != null -> PantallaMensaje(error, Modifier.padding(padding))
            // Deslizar hacia abajo vuelve a consultar el servidor (también con la lista vacía).
            else -> ContenedorActualizable(
                actualizando = state.actualizando,
                onActualizar = viewModel::actualizar,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (state.sinConexion) item { AvisoSinConexion() }
                    if (state.documentos.isEmpty()) {
                        item {
                            Text(
                                "No hay documentos pendientes. Desliza hacia abajo para actualizar.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    items(state.documentos, key = { it.id }) { documento ->
                        TarjetaDocumento(documento, onClick = onVerDocumento, modifier = Modifier.animateItem())
                    }
                }
            }
        }
    }
}
