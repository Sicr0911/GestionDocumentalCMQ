package cl.duoc.cmqdocs.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.cmqdocs.data.model.Documento
import cl.duoc.cmqdocs.data.model.EstadoDocumento
import cl.duoc.cmqdocs.data.repository.AuthRepository
import cl.duoc.cmqdocs.data.repository.DocumentoRepository
import cl.duoc.cmqdocs.data.repository.RepositoryProvider
import kotlinx.coroutines.Job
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
    val puedeGestionar: Boolean = false,
    val mostrandoRechazo: Boolean = false,
    val motivoRechazo: String = "",
    val errorMotivo: String? = null,
    /** El rechazo falló (sin red, sin permiso): se muestra dentro del diálogo, que sigue abierto. */
    val errorRechazo: String? = null,
    val confirmandoEliminar: Boolean = false,
    val procesando: Boolean = false,
    val eliminado: Boolean = false,
    val mensaje: String? = null,
    val mensajeEsError: Boolean = false
) {
    /** Solo se ofrecen los botones si el perfil valida y el documento aún está pendiente. */
    val mostrarValidacion: Boolean
        get() = puedeValidar && documento?.estado == EstadoDocumento.PENDIENTE
}

/** Detalle de un documento: validar (aprobar / rechazar), editar y eliminar. */
class DocumentoViewModel(
    private val documentoRepository: DocumentoRepository = RepositoryProvider.documentoRepository,
    private val authRepository: AuthRepository = RepositoryProvider.authRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(DocumentoUiState())
    val uiState: StateFlow<DocumentoUiState> = _uiState.asStateFlow()

    private var documentoId: Int? = null
    private var observacion: Job? = null

    /** La pantalla lo llama al mostrarse; solo carga una vez por documento. */
    fun cargar(id: Int, recienCreado: Boolean = false) {
        if (documentoId == id) return
        documentoId = id
        if (recienCreado) mostrarMensaje("Documento guardado")
        abrir(id)
    }

    fun reintentar() {
        documentoId?.let { abrir(it) }
    }

    private fun abrir(id: Int) {
        val usuario = authRepository.usuarioActual
        observacion?.cancel()
        observacion = viewModelScope.launch {
            _uiState.update { it.copy(cargando = true, error = null, puedeValidar = usuario?.rol?.puedeValidar == true) }
            val apertura = documentoRepository.abrirDocumento(id)
            if (apertura.isFailure) {
                _uiState.update { it.copy(cargando = false, error = apertura.exceptionOrNull()?.message) }
                return@launch
            }
            // Queda observando Room: al aprobar, rechazar o editar, la pantalla se actualiza sola.
            documentoRepository.observarDocumento(id).collect { documento ->
                if (documento != null) {
                    _uiState.update {
                        it.copy(
                            cargando = false,
                            documento = documento,
                            puedeGestionar = usuario?.puedeGestionar(documento) == true
                        )
                    }
                }
            }
        }
    }

    fun aprobar() {
        val id = documentoId ?: return
        if (_uiState.value.procesando) return
        viewModelScope.launch {
            _uiState.update { it.copy(procesando = true) }
            documentoRepository.aprobar(id)
                .onSuccess { mostrarMensaje("Documento aprobado") }
                .onFailure { e -> mostrarMensaje(e.message, esError = true) }
            _uiState.update { it.copy(procesando = false) }
        }
    }

    fun abrirRechazo() {
        _uiState.update { it.copy(mostrandoRechazo = true, motivoRechazo = "", errorMotivo = null, errorRechazo = null) }
    }

    fun cerrarRechazo() {
        _uiState.update { it.copy(mostrandoRechazo = false) }
    }

    fun onMotivoChange(valor: String) {
        _uiState.update { it.copy(motivoRechazo = valor, errorMotivo = null, errorRechazo = null) }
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
            _uiState.update { it.copy(procesando = true, errorRechazo = null) }
            documentoRepository.rechazar(id, estado.motivoRechazo.trim())
                .onSuccess {
                    _uiState.update { it.copy(mostrandoRechazo = false) }
                    mostrarMensaje("Documento rechazado")
                }
                .onFailure { e ->
                    if (_uiState.value.mostrandoRechazo) {
                        _uiState.update { it.copy(errorRechazo = e.message) }
                    } else {
                        // El diálogo se cerró mientras se esperaba la respuesta.
                        mostrarMensaje(e.message, esError = true)
                    }
                }
            _uiState.update { it.copy(procesando = false) }
        }
    }

    fun pedirEliminar() {
        _uiState.update { it.copy(confirmandoEliminar = true) }
    }

    fun cancelarEliminar() {
        _uiState.update { it.copy(confirmandoEliminar = false) }
    }

    fun confirmarEliminar() {
        val id = documentoId ?: return
        if (_uiState.value.procesando) return
        viewModelScope.launch {
            _uiState.update { it.copy(procesando = true, confirmandoEliminar = false) }
            documentoRepository.eliminar(id)
                .onSuccess { _uiState.update { it.copy(eliminado = true) } }
                .onFailure { e -> mostrarMensaje(e.message, esError = true) }
            _uiState.update { it.copy(procesando = false) }
        }
    }

    /** La pantalla abre el visor; aquí solo se deja el registro de auditoría. */
    fun registrarApertura() {
        val documento = _uiState.value.documento ?: return
        viewModelScope.launch { documentoRepository.registrarApertura(documento) }
    }

    fun avisarNoSePudoAbrir() {
        mostrarMensaje("No hay una app para abrir este archivo", esError = true)
    }

    fun mensajeMostrado() {
        _uiState.update { it.copy(mensaje = null) }
    }

    private fun mostrarMensaje(texto: String?, esError: Boolean = false) {
        _uiState.update { it.copy(mensaje = texto, mensajeEsError = esError) }
    }
}
