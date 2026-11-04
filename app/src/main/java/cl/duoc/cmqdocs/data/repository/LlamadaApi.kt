package cl.duoc.cmqdocs.data.repository

import cl.duoc.cmqdocs.data.network.ApiException
import retrofit2.HttpException
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

/** Falla por falta de red: es el único caso en que el Repository recurre a la base local. */
class SinConexionException : Exception("Sin conexión. Revisa tu Wi-Fi o datos móviles.")

/** Datos entregados por el Repository e indicación de si vienen de la base local. */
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
        Result.failure(Exception(e.message))
    } catch (e: HttpException) {
        Result.failure(Exception(mensajePorCodigo(e.code())))
    } catch (e: IOException) {
        Result.failure(SinConexionException())
    } catch (e: Exception) {
        Result.failure(Exception("Ocurrió un error inesperado. Intenta nuevamente."))
    }

/**
 * Decisión central del Repository: ¿red o base local?
 * 1. Intenta la red. Si responde, guarda el resultado en Room y lo entrega.
 * 2. Si NO hay conexión, entrega lo guardado en Room (marcado como desdeCache).
 * 3. Cualquier otro error (sin permiso, sesión expirada, etc.) se informa tal cual:
 *    la caché nunca se usa para saltarse un permiso denegado por el servidor.
 */
suspend fun <T> redOCache(
    desdeRed: suspend () -> T,
    guardarEnCache: suspend (T) -> Unit,
    leerCache: suspend () -> T?
): Result<Respuesta<T>> {
    val red = llamarApi(desdeRed)
    if (red.isSuccess) {
        val datos = red.getOrThrow()
        try {
            guardarEnCache(datos)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Si falla la caché, el usuario igual recibe los datos de la red.
        }
        return Result.success(Respuesta(datos))
    }

    val error = red.exceptionOrNull() ?: Exception("Ocurrió un error inesperado.")
    if (error is SinConexionException) {
        val guardado = leerCache()
        if (guardado != null) return Result.success(Respuesta(guardado, desdeCache = true))
    }
    return Result.failure(error)
}

private fun mensajePorCodigo(codigo: Int): String = when (codigo) {
    401 -> "Tu sesión expiró. Inicia sesión nuevamente."
    403 -> "No tienes permiso para esta acción."
    404 -> "No se encontró la información solicitada."
    409 -> "La información ya existe o fue modificada por otra persona."
    else -> "Error del servidor ($codigo). Intenta más tarde."
}
