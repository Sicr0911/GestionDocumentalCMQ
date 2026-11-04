package cl.duoc.cmqdocs.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.cmqdocs.data.model.Documento
import cl.duoc.cmqdocs.data.repository.AuthRepository
import cl.duoc.cmqdocs.data.repository.DocumentoRepository
import cl.duoc.cmqdocs.data.repository.FuncionarioRepository
import cl.duoc.cmqdocs.data.repository.RepositoryProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PendientesUiState(
    val cargando: Boolean = true,
    val documentos: List<Documento> = emptyList(),
    val error: String? = null
)

/** Bandeja de documentos que la jefatura o RRHH debe revisar. */
class PendientesViewModel(
    private val documentoRepository: DocumentoRepository = RepositoryProvider.documentoRepository,
    private val funcionarioRepository: FuncionarioRepository = RepositoryProvider.funcionarioRepository,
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
            // La consulta cruza documentos con funcionarios; sin red se usan los ya guardados.
            funcionarioRepository.actualizarDesdeRed()
            // Queda observando Room: al aprobar o rechazar, el documento sale de la lista.
            documentoRepository.observarPendientes().collect { lista ->
                _uiState.update { it.copy(cargando = false, documentos = lista) }
            }
        }
    }
}
