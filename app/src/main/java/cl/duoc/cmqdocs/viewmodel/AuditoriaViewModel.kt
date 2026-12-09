package cl.duoc.cmqdocs.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.cmqdocs.data.model.AccionAuditoria
import cl.duoc.cmqdocs.data.model.RegistroAcceso
import cl.duoc.cmqdocs.data.repository.AuditoriaRepository
import cl.duoc.cmqdocs.data.repository.AuthRepository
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
    /** De dónde vienen los registros (servidor o este teléfono); null = solo registro local. */
    val origen: String? = null,
    val error: String? = null
) {
    val visibles: List<RegistroAcceso>
        get() = if (soloIncidentes) registros.filter { it.accion in accionesIncidente } else registros

    val totalIncidentes: Int get() = registros.count { it.accion in accionesIncidente }
}

/** Trazabilidad: quién consultó, cargó o validó documentos, e intentos sospechosos. */
class AuditoriaViewModel(
    private val auditoriaRepository: AuditoriaRepository = RepositoryProvider.auditoriaRepository,
    private val authRepository: AuthRepository = RepositoryProvider.authRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuditoriaUiState())
    val uiState: StateFlow<AuditoriaUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            if (authRepository.usuarioActual?.rol?.puedeVerAuditoria != true) {
                _uiState.update { it.copy(cargando = false, error = "No tienes permiso para esta acción.") }
                return@launch
            }
            // Con backend se muestra el registro del servidor (todos los dispositivos).
            if (auditoriaRepository.hayServidor) {
                val servidor = auditoriaRepository.obtenerDelServidor().getOrNull()
                if (servidor != null) {
                    _uiState.update { it.copy(cargando = false, registros = servidor, origen = ORIGEN_SERVIDOR) }
                    return@launch
                }
                _uiState.update { it.copy(origen = ORIGEN_LOCAL_SIN_RED) }
            }
            // Sin backend, o si el servidor no responde: registro guardado en este teléfono.
            auditoriaRepository.observarRegistros().collect { lista ->
                _uiState.update { it.copy(cargando = false, registros = lista) }
            }
        }
    }

    private companion object {
        const val ORIGEN_SERVIDOR = "Registro del servidor: incluye los accesos desde todos los dispositivos."
        const val ORIGEN_LOCAL_SIN_RED = "Sin conexión con el servidor: se muestra el registro de este teléfono."
    }

    fun onSoloIncidentesChange(valor: Boolean) {
        _uiState.update { it.copy(soloIncidentes = valor) }
    }
}
