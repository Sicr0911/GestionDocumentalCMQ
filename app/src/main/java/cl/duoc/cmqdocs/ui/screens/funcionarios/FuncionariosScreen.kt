package cl.duoc.cmqdocs.ui.screens.funcionarios

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import cl.duoc.cmqdocs.ui.components.LocalRegistrarActividad
import cl.duoc.cmqdocs.ui.components.PantallaCarga
import cl.duoc.cmqdocs.ui.components.PantallaMensaje
import cl.duoc.cmqdocs.ui.components.ProtegerPantalla
import cl.duoc.cmqdocs.ui.components.TarjetaFuncionario
import cl.duoc.cmqdocs.viewmodel.FuncionarioViewModel

@Composable
fun FuncionariosScreen(
    onVerExpediente: (Int) -> Unit,
    onVolver: () -> Unit,
    viewModel: FuncionarioViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // Datos personales: sin capturas de pantalla ni vista previa en apps recientes.
    ProtegerPantalla()

    val registrarActividad = LocalRegistrarActividad.current

    Scaffold(topBar = { BarraSuperior("Funcionarios", onVolver) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            OutlinedTextField(
                value = state.busqueda,
                onValueChange = {
                    registrarActividad()
                    viewModel.onBusquedaChange(it)
                },
                label = { Text("Buscar por nombre, RUT, cargo o centro") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
            )
            if (state.desdeCache) AvisoSinConexion(Modifier.padding(top = 8.dp))
            val error = state.error
            when {
                state.cargando -> PantallaCarga()
                error != null -> PantallaMensaje(error, textoBoton = "Reintentar", onBoton = viewModel::cargar)
                state.filtrados.isEmpty() -> PantallaMensaje("No hay funcionarios que coincidan con la búsqueda")
                else -> LazyColumn(
                    contentPadding = PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(top = 12.dp)
                ) {
                    items(state.filtrados, key = { it.id }) { funcionario ->
                        TarjetaFuncionario(funcionario, onClick = onVerExpediente, modifier = Modifier.animateItem())
                    }
                }
            }
        }
    }
}
