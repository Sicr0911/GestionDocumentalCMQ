package cl.duoc.cmqdocs.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.cmqdocs.data.model.Funcionario
import cl.duoc.cmqdocs.data.model.TipoDocumento
import cl.duoc.cmqdocs.data.repository.AuthRepository
import cl.duoc.cmqdocs.data.repository.DocumentoRepository
import cl.duoc.cmqdocs.data.repository.FuncionarioRepository
import cl.duoc.cmqdocs.data.repository.RepositoryProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SubirDocumentoUiState(
    val sinPermiso: Boolean = false,
    val puedeElegirFuncionario: Boolean = false,
    val funcionarios: List<Funcionario> = emptyList(),
    val funcionarioId: Int? = null,
    val titulo: String = "",
    val tipo: TipoDocumento? = null,
    val fechaVencimiento: String = "",
    val nombreArchivo: String? = null,
    val errorFuncionario: String? = null,
    val errorTitulo: String? = null,
    val errorTipo: String? = null,
    val errorFecha: String? = null,
    val errorArchivo: String? = null,
    val errorGeneral: String? = null,
    val enviando: Boolean = false,
    val documentoCreadoId: Int? = null
) {
    val requiereVencimiento: Boolean get() = tipo?.requiereVencimiento == true

    val nombreFuncionario: String?
        get() = funcionarios.firstOrNull { it.id == funcionarioId }?.nombre

    /** Validez mínima para habilitar el botón; la validación completa ocurre al enviar. */
    val formularioCompleto: Boolean
        get() = funcionarioId != null && titulo.isNotBlank() && tipo != null && nombreArchivo != null
}

/**
 * Formulario de carga de documentos. Lo comparten SubirDocumentoScreen y ScannerScreen
 * (el escáner entrega la captura a este mismo ViewModel).
 */
class SubirDocumentoViewModel(
    private val documentoRepository: DocumentoRepository = RepositoryProvider.documentoRepository,
    private val funcionarioRepository: FuncionarioRepository = RepositoryProvider.funcionarioRepository,
    private val authRepository: AuthRepository = RepositoryProvider.authRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SubirDocumentoUiState())
    val uiState: StateFlow<SubirDocumentoUiState> = _uiState.asStateFlow()

    private var iniciado = false

    /** [funcionarioIdInicial] = 0 significa "sin funcionario preseleccionado". */
    fun iniciar(funcionarioIdInicial: Int) {
        if (iniciado) return
        iniciado = true
        val usuario = authRepository.usuarioActual ?: return

        when {
            usuario.rol.puedeCargarParaOtros -> {
                _uiState.update {
                    it.copy(puedeElegirFuncionario = true, funcionarioId = funcionarioIdInicial.takeIf { id -> id > 0 })
                }
                viewModelScope.launch {
                    funcionarioRepository.obtenerFuncionarios()
                        .onSuccess { r -> _uiState.update { it.copy(funcionarios = r.datos.filter { f -> f.activo }) } }
                        .onFailure { e -> _uiState.update { it.copy(errorGeneral = e.message) } }
                }
            }
            usuario.rol.puedeCargar && usuario.funcionarioId != null -> {
                // Un funcionario solo puede cargar documentos en su propio expediente.
                _uiState.update { it.copy(puedeElegirFuncionario = false, funcionarioId = usuario.funcionarioId) }
            }
            else -> _uiState.update { it.copy(sinPermiso = true) }
        }
    }

    fun onFuncionarioChange(id: Int) {
        _uiState.update { it.copy(funcionarioId = id, errorFuncionario = null, errorGeneral = null) }
    }

    fun onTituloChange(valor: String) {
        _uiState.update { it.copy(titulo = valor, errorTitulo = null, errorGeneral = null) }
    }

    fun onTipoChange(valor: TipoDocumento) {
        _uiState.update { it.copy(tipo = valor, errorTipo = null, errorFecha = null, errorGeneral = null) }
    }

    fun onFechaChange(valor: String) {
        _uiState.update { it.copy(fechaVencimiento = valor, errorFecha = null, errorGeneral = null) }
    }

    /** Lo llaman el selector de archivos y el escáner. */
    fun onArchivoSeleccionado(nombre: String) {
        _uiState.update { it.copy(nombreArchivo = nombre, errorArchivo = Validaciones.archivo(nombre), errorGeneral = null) }
    }

    fun quitarArchivo() {
        _uiState.update { it.copy(nombreArchivo = null) }
    }

    fun enviar() {
        val estado = _uiState.value
        if (estado.enviando) return

        val errorFuncionario = if (estado.funcionarioId == null) "Selecciona el funcionario" else null
        val errorTitulo = Validaciones.titulo(estado.titulo)
        val errorTipo = if (estado.tipo == null) "Selecciona el tipo de documento" else null
        val errorFecha = Validaciones.fechaVencimiento(estado.fechaVencimiento, estado.requiereVencimiento)
        val errorArchivo = Validaciones.archivo(estado.nombreArchivo)

        if (listOf(errorFuncionario, errorTitulo, errorTipo, errorFecha, errorArchivo).any { it != null }) {
            // Se muestran todos los errores a la vez y no se borra lo escrito.
            _uiState.update {
                it.copy(
                    errorFuncionario = errorFuncionario,
                    errorTitulo = errorTitulo,
                    errorTipo = errorTipo,
                    errorFecha = errorFecha,
                    errorArchivo = errorArchivo
                )
            }
            return
        }

        // Aquí ya se validó que ninguno es null.
        val funcionarioId = estado.funcionarioId ?: return
        val tipo = estado.tipo ?: return
        val archivo = estado.nombreArchivo ?: return
        val fechaIso = Validaciones.parsearFecha(estado.fechaVencimiento)?.toString()

        viewModelScope.launch {
            _uiState.update { it.copy(enviando = true, errorGeneral = null) }
            documentoRepository.subirDocumento(funcionarioId, estado.titulo.trim(), tipo, archivo, fechaIso)
                .onSuccess { doc -> _uiState.update { it.copy(enviando = false, documentoCreadoId = doc.id) } }
                .onFailure { e -> _uiState.update { it.copy(enviando = false, errorGeneral = e.message) } }
        }
    }
}
