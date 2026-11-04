package cl.duoc.cmqdocs.data.repository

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
 * [limpiarDatosLocales] vacía la base local para que un usuario nunca vea datos de otro.
 */
class AuthRepository(
    private val api: ApiService,
    private val limpiarDatosLocales: suspend () -> Unit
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
        val resultado = llamarApi { api.login(LoginRequest(correo.trim().lowercase(), clave)) }
        val respuesta = resultado.getOrNull() ?: return Result.failure(resultado.exceptionOrNull() ?: Exception())
        // Por si quedaron datos de una sesión anterior que no se cerró correctamente.
        limpiarDatosLocales()
        _sesion.value = Sesion(respuesta.token, respuesta.usuario)
        return Result.success(respuesta.usuario)
    }

    suspend fun logout() {
        if (_sesion.value != null) {
            llamarApi { api.logout(encabezadoAutorizacion()) }
        }
        // La sesión y los datos locales se borran aunque el servidor no responda.
        _sesion.value = null
        limpiarDatosLocales()
    }
}
