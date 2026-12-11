package cl.duoc.cmqdocs.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.cmqdocs.data.model.AccionAuditoria
import cl.duoc.cmqdocs.data.model.RegistroAcceso
import cl.duoc.cmqdocs.data.repository.AuditoriaRepository
import cl.duoc.cmqdocs.data.repository.AuthRepository
import cl.duoc.cmqdocs.data.repository.RepositoryProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private val accionesIncidente = setOf(AccionAuditoria.INTENTO_FALLIDO, AccionAuditoria.ACCESO_DENEGADO)

data class AuditoriaUiState(
    val cargando: Boolean = true,
    val registros: List<RegistroAcceso> = emptyList(),
    val soloIncidentes: Boolean = false,
    /** De dónde vienen los registros (servidor o este teléfono); null = solo registro local. */
    val origen: String? = null,
    /** Con backend: quedan páginas por pedir al servidor. */
    val hayMas: Boolean = false,
    val cargandoMas: Boolean = false,
    /** Total de registros en el servidor (null = registro local). */
    val totalServidor: Long? = null,
    val error: String? = null,
    /** Error al pedir la página siguiente; no oculta lo que ya se cargó. */
    val errorCargarMas: String? = null
) {
    val visibles: List<RegistroAcceso>
        get() = if (soloIncidentes) registros.filter { it.accion in accionesIncidente } else registros

    val totalIncidentes: Int get() = registros.count { it.accion in accionesIncidente }
}

/** Trazabilidad: quién consultó, cargó o validó documentos, e intentos sospechosos. */
class AuditoriaViewModel(
    private val auditoriaRepository: AuditoriaRepository = RepositoryProvider.auditoriaRepository,
    private val authRepository: AuthRepository = RepositoryProvider.authRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuditoriaUiState())
    val uiState: StateFlow<AuditoriaUiState> = _uiState.asStateFlow()

    /** Última página del servidor ya cargada. */
    private var paginaActual = 0

    init {
        viewModelScope.launch {
            if (authRepository.usuarioActual?.rol?.puedeVerAuditoria != true) {
                _uiState.update { it.copy(cargando = false, error = "No tienes permiso para esta acción.") }
                return@launch
            }
            // Con backend se muestra el registro del servidor (todos los dispositivos), por páginas.
            if (auditoriaRepository.hayServidor) {
                val primera = auditoriaRepository.obtenerDelServidor(0).getOrNull()
                if (primera != null) {
                    _uiState.update {
                        it.copy(
                            cargando = false,
                            registros = primera.registros,
                            hayMas = primera.hayMas,
                            totalServidor = primera.total,
                            origen = ORIGEN_SERVIDOR
                        )
                    }
                    return@launch
                }
                _uiState.update { it.copy(origen = ORIGEN_LOCAL_SIN_RED) }
            }
            // Sin backend, o si el servidor no responde: registro guardado en este teléfono.
            auditoriaRepository.observarRegistros().collect { lista ->
                _uiState.update { it.copy(cargando = false, registros = lista) }
            }
        }
    }

    /** Pide al servidor la página siguiente y la agrega al final de la lista. */
    fun cargarMas() {
        val actual = _uiState.value
        if (!actual.hayMas || actual.cargandoMas) return
        _uiState.update { it.copy(cargandoMas = true, errorCargarMas = null) }
        viewModelScope.launch {
            auditoriaRepository.obtenerDelServidor(paginaActual + 1)
                .onSuccess { pagina ->
                    paginaActual++
                    _uiState.update {
                        it.copy(
                            cargandoMas = false,
                            // Si entraron registros nuevos mientras tanto, la página se corre: se evitan duplicados.
                            registros = (it.registros + pagina.registros).distinctBy { r -> r.id },
                            hayMas = pagina.hayMas,
                            totalServidor = pagina.total
                        )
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
        _uiState.update { it.copy(soloIncidentes = valor) }
    }
}
