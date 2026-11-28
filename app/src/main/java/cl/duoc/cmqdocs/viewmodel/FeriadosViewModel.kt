package cl.duoc.cmqdocs.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.cmqdocs.data.model.Feriado
import cl.duoc.cmqdocs.data.repository.FeriadoRepository
import cl.duoc.cmqdocs.data.repository.RepositoryProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Estado de la pantalla: Cargando / Datos / Error, más la calculadora de plazos. */
data class FeriadosUiState(
    val cargando: Boolean = false,
    val feriados: List<Feriado> = emptyList(),
    val error: String? = null,
    val hoy: LocalDate = LocalDate.now(),
    val diasTexto: String = "5",
    val errorDias: String? = null
) {
    val proximo: Feriado? get() = Plazos.proximoFeriado(feriados, hoy)

    /** Fecha de vencimiento del plazo, o null si el texto no es válido o aún no hay datos. */
    val vencimiento: LocalDate?
        get() {
            if (feriados.isEmpty() || Validaciones.diasHabiles(diasTexto) != null) return null
            return Plazos.sumarDiasHabiles(hoy, diasTexto.trim().toInt(), Plazos.fechasDe(feriados))
        }
}

/**
 * Consulta los feriados de Chile en la API pública y calcula plazos hábiles
 * para la entrega de documentos.
 */
class FeriadosViewModel(
    private val repository: FeriadoRepository = RepositoryProvider.feriadoRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(FeriadosUiState())
    val uiState: StateFlow<FeriadosUiState> = _uiState.asStateFlow()

    init {
        cargar()
    }

    fun cargar() {
        viewModelScope.launch {
            _uiState.update { it.copy(cargando = true, error = null) }
            val hoy = LocalDate.now()
            // Se piden dos años para que un plazo de fin de año considere los feriados de enero.
            val resultado = repository.obtenerFeriados(hoy.year).mapCatching { actual ->
                actual + repository.obtenerFeriados(hoy.year + 1).getOrThrow()
            }
            resultado
                .onSuccess { lista ->
                    _uiState.update { it.copy(cargando = false, feriados = lista, hoy = hoy) }
                }
                .onFailure { e ->
                    _uiState.update { it.copy(cargando = false, error = e.message ?: "No fue posible cargar los feriados") }
                }
        }
    }

    fun onDiasChange(valor: String) {
        _uiState.update { it.copy(diasTexto = valor, errorDias = Validaciones.diasHabiles(valor)) }
    }
}
