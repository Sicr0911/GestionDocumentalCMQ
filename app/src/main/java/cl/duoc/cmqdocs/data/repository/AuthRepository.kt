package cl.duoc.cmqdocs.data.repository

import cl.duoc.cmqdocs.data.model.AccionAuditoria
import cl.duoc.cmqdocs.data.model.Sesion
import cl.duoc.cmqdocs.data.model.Usuario
import cl.duoc.cmqdocs.data.network.ApiException
import cl.duoc.cmqdocs.data.network.ApiService
import cl.duoc.cmqdocs.data.network.LoginRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Maneja la autenticación y guarda la sesión activa.
 * El token vive solo en memoria: al cerrar la app hay que volver a ingresar.
 */
class AuthRepository(
    private val api: ApiService,
    private val auditoriaRepository: AuditoriaRepository
) {

    private val _sesion = MutableStateFlow<Sesion?>(null)
    val sesion: StateFlow<Sesion?> = _sesion.asStateFlow()

    val usuarioActual: Usuario?
        get() = _sesion.value?.usuario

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
        auditoriaRepository.registrar(respuesta.usuario.nombre, AccionAuditoria.INICIO_SESION, "Ingreso a la app móvil")
        return Result.success(respuesta.usuario)
    }

    suspend fun logout() {
        val usuario = usuarioActual
        if (usuario != null) {
            auditoriaRepository.registrar(usuario.nombre, AccionAuditoria.CIERRE_SESION, "Cierre de sesión")
            llamarApi { api.logout(encabezadoAutorizacion()) }
        }
        // La sesión se borra aunque el servidor no responda.
        _sesion.value = null
    }
}
