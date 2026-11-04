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

    fun cargar(id: Int) {
        funcionarioId = id
        val usuario = authRepository.usuarioActual
        val puedeCargar = usuario != null &&
            (usuario.rol.puedeCargarParaOtros || (usuario.rol.puedeCargar && usuario.funcionarioId == id))

        viewModelScope.launch {
            _uiState.update { it.copy(cargando = true, error = null, puedeCargar = puedeCargar) }
            val funcionario = funcionarioRepository.obtenerFuncionario(id)
            val documentos = documentoRepository.obtenerDocumentosDeFuncionario(id)
            val error = funcionario.exceptionOrNull() ?: documentos.exceptionOrNull()
            _uiState.update {
                if (error != null) {
                    it.copy(cargando = false, error = error.message)
                } else {
                    val f = funcionario.getOrNull()
                    val d = documentos.getOrNull()
                    it.copy(
                        cargando = false,
                        funcionario = f?.datos,
                        documentos = d?.datos.orEmpty(),
                        desdeCache = f?.desdeCache == true || d?.desdeCache == true
                    )
                }
            }
        }
    }

    fun reintentar() {
        funcionarioId?.let { cargar(it) }
    }
}
