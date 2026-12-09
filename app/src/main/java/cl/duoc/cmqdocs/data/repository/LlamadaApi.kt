package cl.duoc.cmqdocs.data.repository

import cl.duoc.cmqdocs.data.network.ApiException
import com.google.gson.JsonParser
import retrofit2.HttpException
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

/**
 * No se pudo llegar al servidor: sin internet o con el backend apagado (la app no puede distinguirlo).
 * Es el único caso en que el Repository recurre a la base local.
 */
class SinConexionException :
    Exception("No se pudo conectar con el servidor. Revisa tu conexión o intenta más tarde.")

/** El perfil no puede realizar la acción. Nunca se resuelve con datos locales. */
class SinPermisoException : Exception("No tienes permiso para esta acción.")

/** Datos entregados por el Repository e indicación de si vienen solo de la base local. */
data class Respuesta<T>(
    val datos: T,
    val desdeCache: Boolean = false
)

/**
 * Ejecuta una llamada a la red y convierte cualquier error técnico en un mensaje
 * entendible para el usuario. Los ViewModel solo reciben Result.success o Result.failure.
 */
suspend fun <T> llamarApi(bloque: suspend () -> T): Result<T> =
    try {
        Result.success(bloque())
    } catch (e: CancellationException) {
        throw e // no se debe ocultar la cancelación de la corrutina
    } catch (e: ApiException) {
        Result.failure(if (e.codigo == 403) SinPermisoException() else Exception(e.message))
    } catch (e: HttpException) {
        val cuerpo = runCatching { e.response()?.errorBody()?.string() }.getOrNull()
        Result.failure(if (e.code() == 403) SinPermisoException() else Exception(mensajeDeError(e.code(), cuerpo)))
    } catch (e: IOException) {
        Result.failure(SinConexionException())
    } catch (e: Exception) {
        Result.failure(Exception("Ocurrió un error inesperado. Intenta nuevamente."))
    }

/**
 * Mensaje para el usuario ante un error HTTP del backend.
 * El backend responde siempre {"codigo", "mensaje", ...}: si trae "mensaje" se muestra ese texto
 * (por ejemplo "Correo o contraseña incorrectos" en un 401 del login). Si no, uno según el código.
 */
internal fun mensajeDeError(codigo: Int, cuerpo: String?): String =
    mensajeDelServidor(cuerpo) ?: mensajePorCodigo(codigo)

private fun mensajeDelServidor(cuerpo: String?): String? =
    runCatching {
        JsonParser.parseString(cuerpo.orEmpty()).asJsonObject.get("mensaje")?.asString
    }.getOrNull()?.takeIf { it.isNotBlank() }

private fun mensajePorCodigo(codigo: Int): String = when (codigo) {
    401 -> "Tu sesión expiró. Inicia sesión nuevamente."
    404 -> "No se encontró la información solicitada."
    409 -> "La información ya existe o fue modificada por otra persona."
    423 -> "Cuenta bloqueada temporalmente por intentos fallidos. Contacta a TI."
    else -> "Error del servidor ($codigo). Intenta más tarde."
}
