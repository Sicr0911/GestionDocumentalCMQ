package cl.duoc.cmqdocs.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.cmqdocs.data.model.Documento
import cl.duoc.cmqdocs.data.repository.AuthRepository
import cl.duoc.cmqdocs.data.repository.DocumentoRepository
import cl.duoc.cmqdocs.data.repository.RepositoryProvider
import cl.duoc.cmqdocs.data.repository.SinConexionException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * Calcula los avisos del usuario observando Room: si un documento se rechaza o se aprueba,
 * la lista se actualiza sola. Vive mientras el inicio esté en la pila (toda la sesión).
 */
class AvisosViewModel(
    private val documentoRepository: DocumentoRepository = RepositoryProvider.documentoRepository,
    private val authRepository: AuthRepository = RepositoryProvider.authRepository
) : ViewModel() {

    private val _avisos = MutableStateFlow<List<Aviso>>(emptyList())
    val avisos: StateFlow<List<Aviso>> = _avisos.asStateFlow()

    private val _sinConexion = MutableStateFlow(false)
    /** true si no se pudo llegar al servidor: los avisos se calculan con lo guardado en Room. */
    val sinConexion: StateFlow<Boolean> = _sinConexion.asStateFlow()

    private val _actualizando = MutableStateFlow(false)
    /** true mientras se actualiza al deslizar hacia abajo en el inicio. */
    val actualizando: StateFlow<Boolean> = _actualizando.asStateFlow()

    /** Claves ya notificadas en esta sesión: cada aviso se notifica una sola vez. */
    private val notificados = mutableSetOf<String>()

    init {
        val usuario = authRepository.usuarioActual
        if (usuario != null) {
            val propios: Flow<List<Documento>> =
                usuario.funcionarioId?.let(documentoRepository::observarDeFuncionario) ?: flowOf(emptyList())
            val pendientes: Flow<List<Documento>> =
                if (usuario.rol.puedeValidar) documentoRepository.observarPendientes() else flowOf(emptyList())
            viewModelScope.launch {
                sincronizar()
                combine(propios, pendientes) { docs, porValidar ->
                    Avisos.deDocumentos(docs, LocalDate.now()) + listOfNotNull(Avisos.dePendientes(porValidar.size))
                }.collect { _avisos.value = it }
            }
        }
    }

    /** Deslizar hacia abajo en el inicio: vuelve a consultar el servidor. */
    fun actualizar() {
        if (_actualizando.value || authRepository.usuarioActual == null) return
        viewModelScope.launch {
            _actualizando.value = true
            sincronizar()
            _actualizando.value = false
        }
    }

    /**
     * Trae del servidor funcionarios y documentos (los pendientes se cruzan con los funcionarios).
     * Sin red los avisos se calculan con lo ya guardado en Room.
     */
    private suspend fun sincronizar() {
        _sinConexion.value = documentoRepository.sincronizar().exceptionOrNull() is SinConexionException
    }

    /** Devuelve los avisos que aún no se han notificado y los marca como notificados. */
    fun tomarNuevosParaNotificar(): List<Aviso> {
        val nuevos = _avisos.value.filter { it.clave !in notificados }
        notificados += nuevos.map { it.clave }
        return nuevos
    }
}
