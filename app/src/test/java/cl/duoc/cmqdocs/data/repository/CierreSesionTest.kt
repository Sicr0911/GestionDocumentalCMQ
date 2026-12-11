package cl.duoc.cmqdocs.data.repository

import cl.duoc.cmqdocs.data.model.Rol
import cl.duoc.cmqdocs.data.model.Usuario
import cl.duoc.cmqdocs.data.network.ApiService
import cl.duoc.cmqdocs.data.network.LoginResponse
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.doAnswer
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
import java.io.IOException

/** Al cerrar sesión se borra la copia local de datos personales (protección de datos en teléfonos compartidos). */
class CierreSesionTest {

    private val api = mock<ApiService>()
    private val auditoria = mock<AuditoriaRepository>()
    private var limpiezas = 0
    private val repo = AuthRepository(api, auditoria) { limpiezas++ }
    private val usuario = Usuario(4, "Diego Rojas (ficticio)", "rrhh@demo.test", Rol.RRHH, null, null)

    private suspend fun iniciarSesion() {
        whenever(api.login(any())).thenReturn(LoginResponse("token-falso", usuario))
        repo.login(usuario.correo, "Demo1234")
    }

    @Test
    fun cerrarSesionBorraLaCopiaLocal() = runBlocking<Unit> {
        iniciarSesion()
        repo.logout()

        assertNull(repo.usuarioActual)
        assertEquals(1, limpiezas)
    }

    @Test
    fun seBorraAunqueElServidorNoResponda() = runBlocking<Unit> {
        iniciarSesion()
        whenever(api.logout(any(), any())).doAnswer { throw IOException("sin red") }

        repo.logout()

        assertEquals(1, limpiezas)
    }

    @Test
    fun elCierrePorInactividadTambienBorra() = runBlocking<Unit> {
        iniciarSesion()
        repo.registrarActividad(ahoraMs = 0)

        repo.cerrarSiInactivo(ahoraMs = 5 * 60_000L)

        assertEquals(1, limpiezas)
    }

    @Test
    fun alIniciarSesionSeGuardaElPerfilParaLosAvisos() = runBlocking<Unit> {
        var perfilGuardado: Usuario? = null
        val conAvisos = AuthRepository(api, auditoria, alIniciarSesion = { perfilGuardado = it })
        whenever(api.login(any())).thenReturn(LoginResponse("token-falso", usuario))

        conAvisos.login(usuario.correo, "Demo1234")

        assertEquals(usuario, perfilGuardado)
    }
}
