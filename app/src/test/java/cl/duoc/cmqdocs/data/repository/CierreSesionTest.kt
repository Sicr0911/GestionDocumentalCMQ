package cl.duoc.cmqdocs.data.repository

import cl.duoc.cmqdocs.data.model.Rol
import cl.duoc.cmqdocs.data.model.Usuario
import cl.duoc.cmqdocs.data.network.ApiService
import cl.duoc.cmqdocs.data.network.LoginResponse
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.doAnswer
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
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
    fun alAvisarAlServidorLaSesionYaEstaCerrada() = runBlocking<Unit> {
        iniciarSesion()
        var cerradaAntesDeAvisar = false
        whenever(api.logout(any(), any())).doAnswer {
            cerradaAntesDeAvisar = repo.usuarioActual == null && limpiezas == 1
            throw IOException("el servidor no respondió a tiempo")
        }

        repo.logout()

        assertTrue(cerradaAntesDeAvisar)
        verify(api).logout(eq("Bearer token-falso"), any())
    }

    @Test
    fun salirDeLaAppNoDejaElCierreAMedias() = runBlocking<Unit> {
        var borrado = false
        val repoLento = AuthRepository(api, auditoria) {
            yield() // punto donde una cancelación interrumpiría el borrado
            borrado = true
        }
        whenever(api.login(any())).thenReturn(LoginResponse("token-falso", usuario))
        repoLento.login(usuario.correo, "Demo1234")
        repoLento.registrarActividad(ahoraMs = 0)

        val cierre = launch(start = CoroutineStart.UNDISPATCHED) { repoLento.cerrarSiInactivo(ahoraMs = 5 * 60_000L) }
        cierre.cancelAndJoin()

        assertNull(repoLento.usuarioActual)
        assertTrue(borrado)
        assertTrue(repoLento.cierrePorInactividad.value)
        verify(api).logout(any(), any())
    }

    @Test
    fun siElServidorRechazaElTokenSeCierraLaSesionYSeInforma() = runBlocking<Unit> {
        iniciarSesion()

        repo.cerrarPorRechazo("Bearer token-falso")
        repo.cerrarPorRechazo("Bearer token-falso") // otra solicitud recibió el mismo 401

        assertNull(repo.usuarioActual)
        assertTrue(repo.sesionExpirada.value)
        assertEquals(1, limpiezas)
        verify(api, never()).logout(any(), any())

        iniciarSesion()
        assertFalse(repo.sesionExpirada.value)
    }

    @Test
    fun elRechazoDeUnaSesionAnteriorNoCierraLaActual() = runBlocking<Unit> {
        iniciarSesion()

        repo.cerrarPorRechazo("Bearer token-de-otra-sesion")

        assertEquals(usuario, repo.usuarioActual)
        assertFalse(repo.sesionExpirada.value)
        assertEquals(0, limpiezas)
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
