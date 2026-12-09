package cl.duoc.cmqdocs.ui.screens.feriados

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.cmqdocs.data.model.Feriado
import cl.duoc.cmqdocs.ui.components.BarraSuperior
import cl.duoc.cmqdocs.ui.components.CampoFormulario
import cl.duoc.cmqdocs.ui.components.PantallaCarga
import cl.duoc.cmqdocs.ui.components.PantallaMensaje
import cl.duoc.cmqdocs.ui.components.Tarjeta
import cl.duoc.cmqdocs.ui.components.TituloSeccion
import cl.duoc.cmqdocs.viewmodel.FeriadosUiState
import cl.duoc.cmqdocs.viewmodel.FeriadosViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val formatoLargo = DateTimeFormatter.ofPattern("EEEE dd/MM/yyyy", Locale.forLanguageTag("es-CL"))

/** Feriados de Chile obtenidos desde una API REST pública + cálculo de plazos hábiles. */
@Composable
fun FeriadosScreen(
    onVolver: () -> Unit,
    viewModel: FeriadosViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(topBar = { BarraSuperior("Feriados y plazos", onVolver) }) { padding ->
        val error = state.error
        when {
            state.cargando -> PantallaCarga(Modifier.padding(padding))
            error != null -> PantallaMensaje(
                mensaje = error,
                modifier = Modifier.padding(padding),
                textoBoton = "Reintentar",
                onBoton = viewModel::cargar
            )
            else -> ContenidoFeriados(state, viewModel::onDiasChange, viewModel::cargar, Modifier.padding(padding))
        }
    }
}

@Composable
private fun ContenidoFeriados(
    state: FeriadosUiState,
    onDiasChange: (String) -> Unit,
    onRecargar: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Tarjeta(modifier = Modifier.padding(top = 16.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Calcular plazo de entrega", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Desde hoy, ${state.hoy.format(formatoLargo)}. No cuenta sábados, domingos ni feriados.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    CampoFormulario(
                        valor = state.diasTexto,
                        etiqueta = "Plazo en días hábiles",
                        error = state.errorDias,
                        onValorChange = onDiasChange,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    state.vencimiento?.let { fecha ->
                        Text(
                            "Vence el ${fecha.format(formatoLargo)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
        state.proximo?.let { proximo ->
            item {
                Tarjeta {
                    Column(Modifier.padding(16.dp)) {
                        TituloSeccion("Próximo feriado")
                        Text(proximo.localName, style = MaterialTheme.typography.titleMedium)
                        Text(
                            LocalDate.parse(proximo.date).format(formatoLargo),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TituloSeccion("Feriados nacionales ${state.hoy.year}")
                TextButton(onClick = onRecargar) { Text("Recargar") }
            }
        }
        items(state.feriados.filter { it.date.startsWith(state.hoy.year.toString()) }, key = { it.date + it.localName }) { feriado ->
            FilaFeriado(feriado, pasado = LocalDate.parse(feriado.date).isBefore(state.hoy))
        }
        item {
            Text(
                "Fuente: date.nager.at (API pública).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 16.dp)
            )
        }
    }
}

@Composable
private fun FilaFeriado(feriado: Feriado, pasado: Boolean) {
    val color = if (pasado) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onSurface
    Column {
        Text(feriado.localName, style = MaterialTheme.typography.bodyLarge, color = color)
        Text(
            LocalDate.parse(feriado.date).format(formatoLargo),
            style = MaterialTheme.typography.bodySmall,
            color = color
        )
        HorizontalDivider(Modifier.padding(top = 12.dp), color = MaterialTheme.colorScheme.outlineVariant)
    }
}
