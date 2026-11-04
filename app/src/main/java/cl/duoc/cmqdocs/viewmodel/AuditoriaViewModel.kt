package cl.duoc.cmqdocs.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.cmqdocs.data.model.AccionAuditoria
import cl.duoc.cmqdocs.data.model.RegistroAcceso
import cl.duoc.cmqdocs.data.repository.AuditoriaRepository
import cl.duoc.cmqdocs.data.repository.RepositoryProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private val accionesIncidente = setOf(AccionAuditoria.INTENTO_FALLIDO, AccionAuditoria.ACCESO_DENEGADO)

data class AuditoriaUiState(
    val cargando: Boolean = true,
    val registros: List<RegistroAcceso> = emptyList(),
    val soloIncidentes: Boolean = false,
    val error: String? = null
) {
    val visibles: List<RegistroAcceso>
        get() = if (soloIncidentes) registros.filter { it.accion in accionesIncidente } else registros

    val totalIncidentes: Int get() = registros.count { it.accion in accionesIncidente }
}

/** Trazabilidad: quién consultó, cargó o validó documentos, e intentos sospechosos. */
class AuditoriaViewModel(
    private val auditoriaRepository: AuditoriaRepository = RepositoryProvider.auditoriaRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuditoriaUiState())
    val uiState: StateFlow<AuditoriaUiState> = _uiState.asStateFlow()

    fun cargar() {
        viewModelScope.launch {
            _uiState.update { it.copy(cargando = true, error = null) }
            auditoriaRepository.obtenerRegistros()
                .onSuccess { lista -> _uiState.update { it.copy(cargando = false, registros = lista) } }
                .onFailure { e -> _uiState.update { it.copy(cargando = false, error = e.message) } }
        }
    }

    fun onSoloIncidentesChange(valor: Boolean) {
        _uiState.update { it.copy(soloIncidentes = valor) }
    }
}
