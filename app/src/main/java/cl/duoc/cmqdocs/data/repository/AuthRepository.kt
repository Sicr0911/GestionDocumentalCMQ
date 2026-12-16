package cl.duoc.cmqdocs.data.repository

import cl.duoc.cmqdocs.data.model.AccionAuditoria
import cl.duoc.cmqdocs.data.model.Sesion
import cl.duoc.cmqdocs.data.model.Usuario
import cl.duoc.cmqdocs.data.network.ApiException
import cl.duoc.cmqdocs.data.network.ApiService
import cl.duoc.cmqdocs.data.network.LoginRequest
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/**
 * Maneja la autenticación y guarda la sesión activa.
 * El token vive solo en memoria: al cerrar la app hay que volver a ingresar.
 */
class AuthRepository(
    private val api: ApiService,
    private val auditoriaRepository: AuditoriaRepository,
    /** Se ejecuta al iniciar sesión. Guarda el perfil mínimo para los avisos en segundo plano. */
    private val alIniciarSesion: (Usuario) -> Unit = {},
    /**
     * Se ejecuta al cerrar la sesión (también por inactividad). Con backend borra la copia local de
     * documentos, funcionarios y archivos, para que el siguiente usuario del teléfono no la vea.
     */
    private val limpiarDatosLocales: suspend () -> Unit = {}
) {

    private val _sesion = MutableStateFlow<Sesion?>(null)
    val sesion: StateFlow<Sesion?> = _sesion.asStateFlow()

    val usuarioActual: Usuario?
        get() = _sesion.value?.usuario

    /** Momento (ms) del último toque del usuario. Lo actualiza MainActivity. */
    @Volatile
    private var ultimaActividadMs: Long = 0L

    private val _cierrePorInactividad = MutableStateFlow(false)
    /** true si la última sesión terminó por inactividad; el login lo informa al usuario. */
    val cierrePorInactividad: StateFlow<Boolean> = _cierrePorInactividad.asStateFlow()

    private val _sesionExpirada = MutableStateFlow(false)
    /** true si la última sesión terminó porque el servidor dejó de aceptar el token; el login lo informa. */
    val sesionExpirada: StateFlow<Boolean> = _sesionExpirada.asStateFlow()

    fun registrarActividad(ahoraMs: Long = System.currentTimeMillis()) {
        ultimaActividadMs = ahoraMs
    }

    /** Cierra la sesión si superó el tiempo de inactividad. Devuelve true si la cerró. */
    suspend fun cerrarSiInactivo(ahoraMs: Long = System.currentTimeMillis()): Boolean {
        if (_sesion.value == null) return false
        if (!ReglaInactividad.expirada(ultimaActividadMs, ahoraMs)) return false
        _cierrePorInactividad.value = true
        logout("Cierre automático por inactividad (5 min)")
        return true
    }

    /** Header Authorization para las llamadas protegidas. */
    fun encabezadoAutorizacion(): String =
        _sesion.value?.let { "Bearer ${it.token}" }
            ?: throw ApiException(401, "Tu sesión expiró. Inicia sesión nuevamente.")

    suspend fun login(correo: String, clave: String): Result<Usuario> {
        val correoNormalizado = correo.trim().lowercase()
        val resultado = llamarApi { api.login(LoginRequest(correoNormalizado, clave)) }
        val respuesta = resultado.getOrNull()
        if (respuesta == null) {
            val error = resultado.exceptionOrNull() ?: Exception("Ocurrió un error inesperado.")
            // Sin conexión no hubo intento real de autenticación.
            if (error !is SinConexionException) {
                auditoriaRepository.registrar(correoNormalizado, AccionAuditoria.INTENTO_FALLIDO, error.message.orEmpty())
            }
            return Result.failure(error)
        }
        _sesion.value = Sesion(respuesta.token, respuesta.usuario)
        alIniciarSesion(respuesta.usuario)
        registrarActividad()
        _cierrePorInactividad.value = false
        _sesionExpirada.value = false
        auditoriaRepository.registrar(respuesta.usuario.nombre, AccionAuditoria.INICIO_SESION, "Ingreso a la app móvil")
        return Result.success(respuesta.usuario)
    }

    /**
     * El servidor respondió 401 a una solicitud con este [encabezado]: la sesión venció o ya no existe allá.
     * Se cierra en el teléfono igual que al salir, sin avisar al servidor. Si el rechazo es de una sesión
     * anterior (por ejemplo, una respuesta que llegó tarde), la sesión actual no se toca.
     */
    suspend fun cerrarPorRechazo(encabezado: String) {
        val rechazada = _sesion.value ?: return
        if (encabezado != "Bearer ${rechazada.token}") return
        // compareAndSet: varias solicitudes pueden recibir el 401 a la vez; solo la primera cierra.
        if (!_sesion.compareAndSet(rechazada, null)) return
        _sesionExpirada.value = true
        withContext(NonCancellable) {
            limpiarDatosLocales()
            auditoriaRepository.registrar(
                rechazada.usuario.nombre,
                AccionAuditoria.CIERRE_SESION,
                "El servidor ya no reconoce la sesión"
            )
        }
    }

    /**
     * Primero se cierra en el teléfono y al final se avisa al servidor: si este demora en responder,
     * los expedientes no quedan a la vista. NonCancellable: salir de la app no deja el cierre a medias.
     */
    suspend fun logout(detalle: String = "Cierre de sesión") {
        val anterior = _sesion.value
        _sesion.value = null
        withContext(NonCancellable) {
            limpiarDatosLocales()
            if (anterior != null) {
                auditoriaRepository.registrar(anterior.usuario.nombre, AccionAuditoria.CIERRE_SESION, detalle)
                llamarApi { api.logout("Bearer ${anterior.token}", detalle) }
            }
        }
    }
}
