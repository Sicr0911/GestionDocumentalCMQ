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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Card
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.cmqdocs.ui.components.ProtegerPantalla
import cl.duoc.cmqdocs.data.model.Funcionario
import cl.duoc.cmqdocs.ui.components.AvisoSinConexion
import cl.duoc.cmqdocs.ui.components.BarraSuperior
import cl.duoc.cmqdocs.ui.components.PantallaCarga
import cl.duoc.cmqdocs.ui.components.PantallaMensaje
import cl.duoc.cmqdocs.ui.components.TarjetaDocumento
import cl.duoc.cmqdocs.viewmodel.ExpedienteViewModel

/** Expediente del funcionario: datos laborales, resumen y lista de documentos. */
@Composable
fun ExpedienteScreen(
    funcionarioId: Int,
    onVerDocumento: (Int) -> Unit,
    onCargarDocumento: (Int) -> Unit,
    onVolver: () -> Unit,
    viewModel: ExpedienteViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // Datos personales: sin capturas de pantalla ni vista previa en apps recientes.
    ProtegerPantalla()

    LaunchedEffect(funcionarioId) { viewModel.cargar(funcionarioId) }

    Scaffold(
        topBar = { BarraSuperior("Expediente", onVolver) },
        floatingActionButton = {
            if (state.puedeCargar) {
                ExtendedFloatingActionButton(
                    onClick = { onCargarDocumento(funcionarioId) },
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text("Cargar documento") }
                )
            }
        }
    ) { padding ->
        val error = state.error
        val funcionario = state.funcionario
        when {
            state.cargando -> PantallaCarga(Modifier.padding(padding))
            error != null -> PantallaMensaje(error, Modifier.padding(padding), "Reintentar", viewModel::reintentar)
            funcionario == null -> PantallaMensaje("No se encontró el funcionario", Modifier.padding(padding))
            else -> LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(16.dp)
            ) {
                if (state.desdeCache) item { AvisoSinConexion() }
                item { DatosFuncionario(funcionario) }
                item {
                    Text(
                        "Documentos (${state.documentos.size}) · ${state.pendientes} pendientes · " +
                            "${state.porVencer} por vencer · ${state.vencidos} vencidos",
                        style = MaterialTheme.typography.titleSmall
                    )
                }
                if (state.documentos.isEmpty()) {
                    item { Text("Este expediente aún no tiene documentos.") }
                }
                items(state.documentos, key = { it.id }) { documento ->
                    // animateItem: la tarjeta se desliza al agregarse o eliminarse un documento.
                    TarjetaDocumento(documento, onClick = onVerDocumento, modifier = Modifier.animateItem())
                }
            }
        }
    }
}

@Composable
private fun DatosFuncionario(funcionario: Funcionario) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(funcionario.nombre, style = MaterialTheme.typography.titleLarge)
            Text("RUT: ${funcionario.rut}")
            Text("Cargo: ${funcionario.cargo}")
            Text("Profesión: ${funcionario.profesion}")
            Text("Centro: ${funcionario.centroSalud}")
            Text("Contrato: ${funcionario.tipoContrato.etiqueta} · ingreso ${funcionario.fechaIngreso}")
            Text("Situación: ${if (funcionario.activo) "Activo" else "Inactivo"}")
        }
    }
}
