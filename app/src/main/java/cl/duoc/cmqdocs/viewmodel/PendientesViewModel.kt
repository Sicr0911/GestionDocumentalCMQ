package cl.duoc.cmqdocs.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.cmqdocs.data.model.Documento
import cl.duoc.cmqdocs.data.repository.AuthRepository
import cl.duoc.cmqdocs.data.repository.DocumentoRepository
import cl.duoc.cmqdocs.data.repository.RepositoryProvider
import cl.duoc.cmqdocs.data.repository.SinConexionException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PendientesUiState(
    val cargando: Boolean = true,
    val documentos: List<Documento> = emptyList(),
    /** true mientras se actualiza al deslizar hacia abajo. */
    val actualizando: Boolean = false,
    /** true si no se pudo llegar al servidor: se muestra lo guardado en Room. */
    val sinConexion: Boolean = false,
    val error: String? = null
)

/** Bandeja de documentos que la jefatura o RRHH debe revisar. */
class PendientesViewModel(
    private val documentoRepository: DocumentoRepository = RepositoryProvider.documentoRepository,
    private val authRepository: AuthRepository = RepositoryProvider.authRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(PendientesUiState())
    val uiState: StateFlow<PendientesUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            if (authRepository.usuarioActual?.rol?.puedeValidar != true) {
                _uiState.update { it.copy(cargando = false, error = "No tienes permiso para esta acción.") }
                return@launch
            }
            sincronizar()
            // Queda observando Room: al aprobar o rechazar, el documento sale de la lista.
            documentoRepository.observarPendientes().collect { lista ->
                _uiState.update { it.copy(cargando = false, documentos = lista) }
            }
        }
    }

    /** Deslizar hacia abajo: vuelve a pedir los pendientes al servidor. */
    fun actualizar() {
        if (_uiState.value.actualizando || _uiState.value.error != null) return
        viewModelScope.launch {
            _uiState.update { it.copy(actualizando = true) }
            sincronizar()
            _uiState.update { it.copy(actualizando = false) }
        }
    }

    /** Trae funcionarios y documentos del servidor; sin red se usan los ya guardados en Room. */
    private suspend fun sincronizar() {
        val resultado = documentoRepository.sincronizar()
        _uiState.update { it.copy(sinConexion = resultado.exceptionOrNull() is SinConexionException) }
    }
}
