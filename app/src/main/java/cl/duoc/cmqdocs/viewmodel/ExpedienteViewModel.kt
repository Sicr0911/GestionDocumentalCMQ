package cl.duoc.cmqdocs.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.cmqdocs.data.model.Documento
import cl.duoc.cmqdocs.data.model.EstadoDocumento
import cl.duoc.cmqdocs.data.model.Funcionario
import cl.duoc.cmqdocs.data.repository.AuthRepository
import cl.duoc.cmqdocs.data.repository.DocumentoRepository
import cl.duoc.cmqdocs.data.repository.FuncionarioRepository
import cl.duoc.cmqdocs.data.repository.RepositoryProvider
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ExpedienteUiState(
    val cargando: Boolean = true,
    val funcionario: Funcionario? = null,
    val documentos: List<Documento> = emptyList(),
    val puedeCargar: Boolean = false,
    val desdeCache: Boolean = false,
    val error: String? = null
) {
    val pendientes: Int get() = documentos.count { it.estado == EstadoDocumento.PENDIENTE }
    val porVencer: Int get() = documentos.count { it.venceProximamente() }
    val vencidos: Int get() = documentos.count { it.estaVencido() }
}

/** Expediente de un funcionario: sus datos laborales y sus documentos. */
class ExpedienteViewModel(
    private val funcionarioRepository: FuncionarioRepository = RepositoryProvider.funcionarioRepository,
    private val documentoRepository: DocumentoRepository = RepositoryProvider.documentoRepository,
    private val authRepository: AuthRepository = RepositoryProvider.authRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ExpedienteUiState())
    val uiState: StateFlow<ExpedienteUiState> = _uiState.asStateFlow()

    private var funcionarioId: Int? = null
    private var observacion: Job? = null

    /** La pantalla lo llama al mostrarse; solo carga una vez por expediente. */
    fun cargar(id: Int) {
        if (funcionarioId == id) return
        funcionarioId = id
        abrir(id)
    }

    fun reintentar() {
        funcionarioId?.let { abrir(it) }
    }

    private fun abrir(id: Int) {
        val puedeCargar = authRepository.usuarioActual?.puedeCargarEn(id) == true
        observacion?.cancel()
        observacion = viewModelScope.launch {
            _uiState.update { it.copy(cargando = true, error = null, puedeCargar = puedeCargar) }
            val expediente = funcionarioRepository.abrirExpediente(id)
            val respuesta = expediente.getOrNull()
            if (respuesta == null) {
                _uiState.update { it.copy(cargando = false, error = expediente.exceptionOrNull()?.message) }
                return@launch
            }
            _uiState.update { it.copy(funcionario = respuesta.datos, desdeCache = respuesta.desdeCache) }
            // Con backend trae los documentos del servidor; sin red se muestran los guardados en Room.
            if (!respuesta.desdeCache) documentoRepository.actualizarDeFuncionario(id)
            // Queda observando Room: cualquier cambio en los documentos actualiza la pantalla.
            documentoRepository.observarDeFuncionario(id).collect { lista ->
                _uiState.update { it.copy(cargando = false, documentos = lista) }
            }
        }
    }
}
