package cl.duoc.cmqdocs.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.cmqdocs.data.model.AccionAuditoria
import cl.duoc.cmqdocs.data.model.RegistroAcceso
import cl.duoc.cmqdocs.data.repository.AuditoriaRepository
import cl.duoc.cmqdocs.data.repository.AuthRepository
import cl.duoc.cmqdocs.data.repository.PaginaRegistros
import cl.duoc.cmqdocs.data.repository.RepositoryProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private val accionesIncidente = setOf(AccionAuditoria.INTENTO_FALLIDO, AccionAuditoria.ACCESO_DENEGADO)

/** Registros ya cargados de una lista que puede continuar en el servidor. */
data class ListaRegistros(
    val registros: List<RegistroAcceso> = emptyList(),
    /** Todos los que existen, aunque aún no se hayan cargado. */
    val total: Long = registros.size.toLong(),
    /** Última página del servidor ya cargada. */
    val pagina: Int = 0,
    /** Quedan páginas por pedir al servidor. */
    val hayMas: Boolean = false
) {
    /** Agrega al final la página siguiente. */
    fun mas(nueva: PaginaRegistros) = ListaRegistros(
        // Si entraron registros nuevos mientras tanto, la página se corre: se evitan duplicados.
        registros = (registros + nueva.registros).distinctBy { it.id },
        total = nueva.total,
        pagina = pagina + 1,
        hayMas = nueva.hayMas
    )
}

data class AuditoriaUiState(
    val cargando: Boolean = true,
    val todos: ListaRegistros = ListaRegistros(),
    /** Con backend es una lista aparte: el servidor busca los incidentes en todo el registro. */
    val incidentes: ListaRegistros = ListaRegistros(),
    val soloIncidentes: Boolean = false,
    /** De dónde vienen los registros (servidor o este teléfono); null = solo registro local. */
    val origen: String? = null,
    val cargandoMas: Boolean = false,
    val error: String? = null,
    /** Error al pedir la página siguiente; no oculta lo que ya se cargó. */
    val errorCargarMas: String? = null
) {
    /** La lista que se está mostrando, según el interruptor "Solo incidentes". */
    val visible: ListaRegistros get() = if (soloIncidentes) incidentes else todos
}

/** Trazabilidad: quién consultó, cargó o validó documentos, e intentos sospechosos. */
class AuditoriaViewModel(
    private val auditoriaRepository: AuditoriaRepository = RepositoryProvider.auditoriaRepository,
    private val authRepository: AuthRepository = RepositoryProvider.authRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuditoriaUiState())
    val uiState: StateFlow<AuditoriaUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            if (authRepository.usuarioActual?.rol?.puedeVerAuditoria != true) {
                _uiState.update { it.copy(cargando = false, error = "No tienes permiso para esta acción.") }
                return@launch
            }
            // Con backend se muestra el registro del servidor (todos los dispositivos), por páginas.
            if (auditoriaRepository.hayServidor) {
                val todos = auditoriaRepository.obtenerDelServidor().getOrNull()
                val incidentes = auditoriaRepository.obtenerDelServidor(soloIncidentes = true).getOrNull()
                if (todos != null && incidentes != null) {
                    _uiState.update {
                        it.copy(
                            cargando = false,
                            todos = primeraPagina(todos),
                            incidentes = primeraPagina(incidentes),
                            origen = ORIGEN_SERVIDOR
                        )
                    }
                    return@launch
                }
                _uiState.update { it.copy(origen = ORIGEN_LOCAL_SIN_RED) }
            }
            // Sin backend, o si el servidor no responde: registro guardado en este teléfono.
            auditoriaRepository.observarRegistros().collect { lista ->
                _uiState.update {
                    it.copy(
                        cargando = false,
                        todos = ListaRegistros(lista),
                        incidentes = ListaRegistros(lista.filter { r -> r.accion in accionesIncidente })
                    )
                }
            }
        }
    }

    private fun primeraPagina(pagina: PaginaRegistros) =
        ListaRegistros(pagina.registros, pagina.total, pagina = 0, hayMas = pagina.hayMas)

    /** Pide al servidor la página siguiente de la lista visible y la agrega al final. */
    fun cargarMas() {
        val actual = _uiState.value
        if (!actual.visible.hayMas || actual.cargandoMas) return
        // Se recuerda qué lista se pidió: el usuario puede mover el interruptor mientras espera.
        val soloIncidentes = actual.soloIncidentes
        _uiState.update { it.copy(cargandoMas = true, errorCargarMas = null) }
        viewModelScope.launch {
            auditoriaRepository.obtenerDelServidor(actual.visible.pagina + 1, soloIncidentes)
                .onSuccess { pagina ->
                    _uiState.update {
                        if (soloIncidentes) {
                            it.copy(cargandoMas = false, incidentes = it.incidentes.mas(pagina))
                        } else {
                            it.copy(cargandoMas = false, todos = it.todos.mas(pagina))
                        }
                    }
                }
                .onFailure { e ->
                    _uiState.update { it.copy(cargandoMas = false, errorCargarMas = e.message) }
                }
        }
    }

    private companion object {
        const val ORIGEN_SERVIDOR = "Registro del servidor: incluye los accesos desde todos los dispositivos."
        const val ORIGEN_LOCAL_SIN_RED = "Sin conexión con el servidor: se muestra el registro de este teléfono."
    }

    fun onSoloIncidentesChange(valor: Boolean) {
        _uiState.update { it.copy(soloIncidentes = valor, errorCargarMas = null) }
    }
}
