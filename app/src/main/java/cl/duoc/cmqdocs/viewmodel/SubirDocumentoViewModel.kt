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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SubirDocumentoUiState(
    val sinPermiso: Boolean = false,
    val esEdicion: Boolean = false,
    val puedeElegirFuncionario: Boolean = false,
    val funcionarios: List<Funcionario> = emptyList(),
    val funcionarioId: Int? = null,
    val titulo: String = "",
    val tipo: TipoDocumento? = null,
    val fechaVencimiento: String = "",
    val nombreArchivo: String? = null,
    /** Ruta local del adjunto (foto de la cámara o archivo copiado). Se llama así por compatibilidad con la base. */
    val rutaImagen: String? = null,
    val errorFuncionario: String? = null,
    val errorTitulo: String? = null,
    val errorTipo: String? = null,
    val errorFecha: String? = null,
    val errorArchivo: String? = null,
    val errorGeneral: String? = null,
    val enviando: Boolean = false,
    val documentoGuardadoId: Int? = null
) {
    val requiereVencimiento: Boolean get() = tipo?.requiereVencimiento == true

    /** Validez mínima para habilitar el botón; la validación completa ocurre al enviar. */
    val formularioCompleto: Boolean
        get() = funcionarioId != null && titulo.isNotBlank() && tipo != null && nombreArchivo != null
}

/**
 * Formulario para crear o editar un documento. Lo comparten SubirDocumentoScreen y ScannerScreen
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
    private var documentoId: Int? = null
    private var rutaOriginal: String? = null

    /** Un valor 0 significa "sin funcionario preseleccionado" o "documento nuevo". */
    fun iniciar(funcionarioIdInicial: Int, documentoIdEditar: Int) {
        if (iniciado) return
        iniciado = true
        if (documentoIdEditar > 0) {
            cargarParaEditar(documentoIdEditar)
        } else {
            prepararNuevo(funcionarioIdInicial)
        }
    }

    private fun prepararNuevo(funcionarioIdInicial: Int) {
        val usuario = authRepository.usuarioActual ?: return
        when {
            usuario.rol.puedeCargarParaOtros -> {
                _uiState.update {
                    it.copy(puedeElegirFuncionario = true, funcionarioId = funcionarioIdInicial.takeIf { id -> id > 0 })
                }
                viewModelScope.launch {
                    // Si no hay red se usan los funcionarios ya guardados en Room.
                    funcionarioRepository.actualizarDesdeRed()
                    val lista = funcionarioRepository.observarFuncionarios().first().filter { it.activo }
                    _uiState.update {
                        it.copy(
                            funcionarios = lista,
                            errorGeneral = if (lista.isEmpty()) "No hay funcionarios disponibles. Revisa tu conexión." else null
                        )
                    }
                }
            }
            // Un funcionario solo puede cargar documentos en su propio expediente.
            usuario.rol.puedeCargar && usuario.funcionarioId != null ->
                _uiState.update { it.copy(puedeElegirFuncionario = false, funcionarioId = usuario.funcionarioId) }
            else -> _uiState.update { it.copy(sinPermiso = true) }
        }
    }

    private fun cargarParaEditar(id: Int) {
        documentoId = id
        _uiState.update { it.copy(esEdicion = true) }
        viewModelScope.launch {
            documentoRepository.abrirDocumento(id)
                .onSuccess { doc ->
                    rutaOriginal = doc.rutaImagen
                    _uiState.update {
                        it.copy(
                            sinPermiso = authRepository.usuarioActual?.puedeGestionar(doc) != true,
                            funcionarioId = doc.funcionarioId,
                            titulo = doc.titulo,
                            tipo = doc.tipo,
                            fechaVencimiento = doc.fechaVencimiento?.let(Validaciones::formatearFecha).orEmpty(),
                            nombreArchivo = doc.nombreArchivo,
                            rutaImagen = doc.rutaImagen
                        )
                    }
                }
                .onFailure { e -> _uiState.update { it.copy(errorGeneral = e.message) } }
        }
    }

    fun onFuncionarioChange(id: Int) {
        _uiState.update { it.copy(funcionarioId = id, errorFuncionario = null, errorGeneral = null) }
    }

    fun onTituloChange(valor: String) {
        _uiState.update { it.copy(titulo = valor, errorTitulo = null, errorGeneral = null) }
    }

    fun onTipoChange(valor: TipoDocumento) {
        _uiState.update {
            it.copy(
                tipo = valor,
                // Si el nuevo tipo no vence, se limpia la fecha para no guardar un dato oculto.
                fechaVencimiento = if (valor.requiereVencimiento) it.fechaVencimiento else "",
                errorTipo = null,
                errorFecha = null,
                errorGeneral = null
            )
        }
    }

    fun onFechaChange(valor: String) {
        _uiState.update { it.copy(fechaVencimiento = valor, errorFecha = null, errorGeneral = null) }
    }

    /**
     * Paso 1 del selector: valida formato y tamaño ANTES de copiar.
     * Devuelve true si el archivo se puede copiar al almacenamiento privado.
     */
    fun onArchivoElegido(nombre: String, tamanoBytes: Long): Boolean {
        val error = Validaciones.archivo(nombre) ?: TiposArchivo.validarTamano(tamanoBytes)
        _uiState.update { it.copy(errorArchivo = error, errorGeneral = null) }
        return error == null
    }

    /** Paso 2: el archivo ya quedó copiado en la carpeta privada (ruta null = no se pudo leer). */
    fun onArchivoCopiado(nombre: String, ruta: String?) {
        if (ruta == null) {
            _uiState.update { it.copy(errorArchivo = "No se pudo leer el archivo. Intenta con otro.") }
            return
        }
        descartarCapturaNueva()
        _uiState.update { it.copy(nombreArchivo = nombre, rutaImagen = ruta, errorArchivo = null, errorGeneral = null) }
    }

    /** Foto entregada por ScannerScreen. */
    fun onCapturaLista(nombre: String, ruta: String) {
        descartarCapturaNueva()
        _uiState.update { it.copy(nombreArchivo = nombre, rutaImagen = ruta, errorArchivo = null, errorGeneral = null) }
    }

    fun quitarArchivo() {
        descartarCapturaNueva()
        _uiState.update { it.copy(nombreArchivo = null, rutaImagen = null) }
    }

    /** Una foto recién tomada que no se usará se borra; la del documento original se conserva. */
    private fun descartarCapturaNueva() {
        val ruta = _uiState.value.rutaImagen
        if (ruta != rutaOriginal) documentoRepository.descartarImagen(ruta)
    }

    /** Si se abandona el formulario sin guardar, no queda una foto suelta en el teléfono. */
    override fun onCleared() {
        if (_uiState.value.documentoGuardadoId == null) descartarCapturaNueva()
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
        val titulo = estado.titulo.trim()
        val fechaIso = Validaciones.parsearFecha(estado.fechaVencimiento)?.toString()
        val idEdicion = documentoId

        viewModelScope.launch {
            _uiState.update { it.copy(enviando = true, errorGeneral = null) }
            val resultado = if (idEdicion != null) {
                documentoRepository.editarDocumento(idEdicion, titulo, tipo, archivo, fechaIso, estado.rutaImagen)
            } else {
                documentoRepository.crearDocumento(funcionarioId, titulo, tipo, archivo, fechaIso, estado.rutaImagen)
            }
            resultado
                .onSuccess { doc -> _uiState.update { it.copy(enviando = false, documentoGuardadoId = doc.id) } }
                .onFailure { e -> _uiState.update { it.copy(enviando = false, errorGeneral = e.message) } }
        }
    }
}
