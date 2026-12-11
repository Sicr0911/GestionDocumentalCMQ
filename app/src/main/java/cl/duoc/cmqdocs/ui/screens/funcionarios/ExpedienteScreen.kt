package cl.duoc.cmqdocs.ui.screens.funcionarios

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.cmqdocs.data.model.Funcionario
import cl.duoc.cmqdocs.ui.components.AvisoSinConexion
import cl.duoc.cmqdocs.ui.components.BarraSuperior
import cl.duoc.cmqdocs.ui.components.ContenedorActualizable
import cl.duoc.cmqdocs.ui.components.FilaDato
import cl.duoc.cmqdocs.ui.components.Iniciales
import cl.duoc.cmqdocs.ui.components.PantallaCarga
import cl.duoc.cmqdocs.ui.components.PantallaMensaje
import cl.duoc.cmqdocs.ui.components.ProtegerPantalla
import cl.duoc.cmqdocs.ui.components.Tarjeta
import cl.duoc.cmqdocs.ui.components.TarjetaDocumento
import cl.duoc.cmqdocs.ui.components.TituloSeccion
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
            // Deslizar hacia abajo vuelve a pedir los documentos al servidor.
            else -> ContenedorActualizable(
                actualizando = state.actualizando,
                onActualizar = viewModel::actualizar,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    // Espacio inferior para que el botón flotante no tape el último documento.
                    contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 96.dp)
                ) {
                    if (state.desdeCache) item { AvisoSinConexion() }
                    item { DatosFuncionario(funcionario) }
                    item {
                        Column(Modifier.padding(top = 8.dp)) {
                            TituloSeccion("Documentos (${state.documentos.size})")
                            Text(
                                "${state.pendientes} pendientes · ${state.porVencer} por vencer · ${state.vencidos} vencidos",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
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
}

@Composable
private fun DatosFuncionario(funcionario: Funcionario) {
    Tarjeta {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Iniciales(funcionario.nombre)
                Text(funcionario.nombre, style = MaterialTheme.typography.titleLarge)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            FilaDato("RUT", funcionario.rut)
            FilaDato("Cargo", funcionario.cargo)
            FilaDato("Profesión", funcionario.profesion)
            FilaDato("Centro", funcionario.centroSalud)
            FilaDato("Contrato", funcionario.tipoContrato.etiqueta)
            FilaDato("Ingreso", funcionario.fechaIngreso)
            FilaDato("Situación", if (funcionario.activo) "Activo" else "Inactivo")
        }
    }
}
