package cl.duoc.cmqdocs.data.network

import okhttp3.Interceptor
import okhttp3.Response

/**
 * Avisa cuando el backend responde 401 a una solicitud que llevaba token: la sesión venció o el
 * servidor ya no la reconoce. El 401 del login (clave incorrecta) no lleva token, así que no avisa.
 * [alRechazar] recibe el header Authorization rechazado y se ejecuta fuera del hilo principal.
 */
class TokenRechazadoInterceptor(private val alRechazar: (encabezado: String) -> Unit) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val solicitud = chain.request()
        val respuesta = chain.proceed(solicitud)
        val encabezado = solicitud.header("Authorization")
        if (respuesta.code == 401 && encabezado != null) alRechazar(encabezado)
        return respuesta
    }
}
