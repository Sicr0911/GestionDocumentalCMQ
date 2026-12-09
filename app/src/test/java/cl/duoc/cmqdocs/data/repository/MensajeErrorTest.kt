package cl.duoc.cmqdocs.data.repository

import org.junit.Assert.assertEquals
import org.junit.Test

/** Mensajes que ve el usuario cuando el backend responde con un error HTTP. */
class MensajeErrorTest {

    @Test
    fun usaElMensajeQueEnviaElBackend() {
        val cuerpo = """{"codigo":401,"mensaje":"Correo o contraseña incorrectos","fechaHora":"2026-12-09 15:00:00"}"""
        assertEquals("Correo o contraseña incorrectos", mensajeDeError(401, cuerpo))
    }

    @Test
    fun cuentaBloqueadaSinCuerpoUsaMensajeDel423() {
        assertEquals(
            "Cuenta bloqueada temporalmente por intentos fallidos. Contacta a TI.",
            mensajeDeError(423, null)
        )
    }

    @Test
    fun cuerpoQueNoEsJsonUsaMensajeSegunCodigo() {
        assertEquals("No se encontró la información solicitada.", mensajeDeError(404, "<html>Not found</html>"))
    }

    @Test
    fun mensajeVacioUsaMensajeSegunCodigo() {
        assertEquals("Tu sesión expiró. Inicia sesión nuevamente.", mensajeDeError(401, """{"codigo":401,"mensaje":""}"""))
    }

    @Test
    fun codigoDesconocidoMuestraErrorDelServidor() {
        assertEquals("Error del servidor (500). Intenta más tarde.", mensajeDeError(500, ""))
    }
}
