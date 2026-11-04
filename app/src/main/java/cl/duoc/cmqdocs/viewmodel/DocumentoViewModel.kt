package cl.duoc.cmqdocs.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.cmqdocs.data.model.Documento
import cl.duoc.cmqdocs.data.model.EstadoDocumento
import cl.duoc.cmqdocs.data.repository.AuthRepository
import cl.duoc.cmqdocs.data.repository.DocumentoRepository
import cl.duoc.cmqdocs.data.repository.RepositoryProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DocumentoUiState(
    val cargando: Boolean = true,
    val documento: Documento? = null,
    val error: String? = null,
    val puedeValidar: Boolean = false,
    val mostrandoRechazo: Boolean = false,
    val motivoRechazo: String = "",
    val errorMotivo: String? = null,
    val procesando: Boolean = false,
    val desdeCache: Boolean = false,
    val mensaje: String? = null
) {
    /**
     * Solo se ofrecen los botones si el perfil valida, el documento aún está pendiente
     * y hay conexión (una validación debe quedar registrada en el servidor).
     */
    val mostrarAcciones: Boolean
        get() = puedeValidar && documento?.estado == EstadoDocumento.PENDIENTE && !desdeCache
}

/** Detalle de un documento y su validación (aprobar / rechazar). */
class DocumentoViewModel(
    private val documentoRepository: DocumentoRepository = RepositoryProvider.documentoRepository,
    private val authRepository: AuthRepository = RepositoryProvider.authRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(DocumentoUiState())
    val uiState: StateFlow<DocumentoUiState> = _uiState.asStateFlow()

    private var documentoId: Int? = null

    fun cargar(id: Int) {
        documentoId = id
        val puedeValidar = authRepository.usuarioActual?.rol?.puedeValidar == true
        viewModelScope.launch {
            _uiState.update { it.copy(cargando = true, error = null, puedeValidar = puedeValidar) }
            documentoRepository.obtenerDocumento(id)
                .onSuccess { r ->
                    _uiState.update { it.copy(cargando = false, documento = r.datos, desdeCache = r.desdeCache) }
                }
                .onFailure { e -> _uiState.update { it.copy(cargando = false, error = e.message) } }
        }
    }

    fun reintentar() {
        documentoId?.let { cargar(it) }
    }

    fun aprobar() {
        val id = documentoId ?: return
        if (_uiState.value.procesando) return
        viewModelScope.launch {
            _uiState.update { it.copy(procesando = true) }
            documentoRepository.aprobar(id)
                .onSuccess { doc ->
                    _uiState.update { it.copy(procesando = false, documento = doc, mensaje = "Documento aprobado") }
                }
                .onFailure { e -> _uiState.update { it.copy(procesando = false, mensaje = e.message) } }
        }
    }

    fun abrirRechazo() {
        _uiState.update { it.copy(mostrandoRechazo = true, motivoRechazo = "", errorMotivo = null) }
    }

    fun cerrarRechazo() {
        _uiState.update { it.copy(mostrandoRechazo = false) }
    }

    fun onMotivoChange(valor: String) {
        _uiState.update { it.copy(motivoRechazo = valor, errorMotivo = null) }
    }

    fun confirmarRechazo() {
        val id = documentoId ?: return
        val estado = _uiState.value
        if (estado.procesando) return
        val error = Validaciones.motivoRechazo(estado.motivoRechazo)
        if (error != null) {
            _uiState.update { it.copy(errorMotivo = error) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(procesando = true) }
            documentoRepository.rechazar(id, estado.motivoRechazo.trim())
                .onSuccess { doc ->
                    _uiState.update {
                        it.copy(procesando = false, mostrandoRechazo = false, documento = doc, mensaje = "Documento rechazado")
                    }
                }
                .onFailure { e -> _uiState.update { it.copy(procesando = false, mensaje = e.message) } }
        }
    }

    fun mensajeMostrado() {
        _uiState.update { it.copy(mensaje = null) }
    }
}
