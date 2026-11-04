package cl.duoc.cmqdocs.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.cmqdocs.data.model.Documento
import cl.duoc.cmqdocs.data.repository.DocumentoRepository
import cl.duoc.cmqdocs.data.repository.RepositoryProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PendientesUiState(
    val cargando: Boolean = true,
    val documentos: List<Documento> = emptyList(),
    val desdeCache: Boolean = false,
    val error: String? = null
)

/** Bandeja de documentos que la jefatura o RRHH debe revisar. */
class PendientesViewModel(
    private val documentoRepository: DocumentoRepository = RepositoryProvider.documentoRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(PendientesUiState())
    val uiState: StateFlow<PendientesUiState> = _uiState.asStateFlow()

    fun cargar() {
        viewModelScope.launch {
            _uiState.update { it.copy(cargando = true, error = null) }
            documentoRepository.obtenerPendientes()
                .onSuccess { r ->
                    _uiState.update { it.copy(cargando = false, documentos = r.datos, desdeCache = r.desdeCache) }
                }
                .onFailure { e -> _uiState.update { it.copy(cargando = false, error = e.message) } }
        }
    }
}
