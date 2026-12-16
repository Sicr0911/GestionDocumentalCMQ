package cl.duoc.cmqdocs.data.network

import okhttp3.Interceptor
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import org.junit.Assert.assertEquals
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever

/** Solo un 401 a una solicitud con token significa que la sesión ya no sirve. */
class TokenRechazadoInterceptorTest {

    private val rechazados = mutableListOf<String>()

    private fun responder(codigo: Int, token: String?) {
        val solicitud = Request.Builder().url("http://localhost/api/prueba")
            .apply { if (token != null) header("Authorization", token) }
            .build()
        val cadena = mock<Interceptor.Chain>()
        whenever(cadena.request()).thenReturn(solicitud)
        whenever(cadena.proceed(any())).thenReturn(
            Response.Builder().request(solicitud).protocol(Protocol.HTTP_1_1).code(codigo).message("").build()
        )
        val respuesta = TokenRechazadoInterceptor { rechazados += it }.intercept(cadena)
        assertEquals(codigo, respuesta.code)
    }

    @Test
    fun un401ConTokenAvisa() {
        responder(401, "Bearer vencido")
        assertEquals(listOf("Bearer vencido"), rechazados)
    }

    @Test
    fun elLoginConClaveIncorrectaNoAvisa() {
        responder(401, token = null)
        assertEquals(emptyList<String>(), rechazados)
    }

    @Test
    fun sinPermisoNoCierraLaSesion() {
        responder(403, "Bearer vigente")
        responder(200, "Bearer vigente")
        assertEquals(emptyList<String>(), rechazados)
    }
}
