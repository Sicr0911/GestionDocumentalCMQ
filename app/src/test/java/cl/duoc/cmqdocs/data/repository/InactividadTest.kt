package cl.duoc.cmqdocs.data.repository

import cl.duoc.cmqdocs.data.model.AccionAuditoria
import cl.duoc.cmqdocs.data.model.Rol
import cl.duoc.cmqdocs.data.model.Usuario
import cl.duoc.cmqdocs.data.network.ApiService
import cl.duoc.cmqdocs.data.network.LoginResponse
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

/** Cierre de sesión por inactividad: regla pura + AuthRepository con dependencias simuladas (Mockito). */
class InactividadTest {

    private val minuto = 60_000L

    // ---------- Regla pura ----------
    @Test fun cuatroMinutosNoExpira() = assertFalse(ReglaInactividad.expirada(0, 4 * minuto))
    @Test fun exactamenteCincoMinutosExpira() = assertTrue(ReglaInactividad.expirada(0, 5 * minuto)) // borde
    @Test fun unMilisegundoAntesNoExpira() = assertFalse(ReglaInactividad.expirada(0, 5 * minuto - 1))

    // ---------- AuthRepository con Mockito ----------
    private val api = mock<ApiService>()
    private val auditoria = mock<AuditoriaRepository>()
    private val repo = AuthRepository(api, auditoria)
    private val usuario = Usuario(1, "Ana Pérez (ficticio)", "funcionario@demo.test", Rol.FUNCIONARIO, 1, "CESFAM Norte (ficticio)")

    private suspend fun iniciarSesion() {
        whenever(api.login(any())).thenReturn(LoginResponse("token-falso", usuario))
        repo.login("funcionario@demo.test", "Demo1234")
    }

    @Test
    fun conActividadRecienteLaSesionSigue() = runBlocking<Unit> {
        iniciarSesion()
        repo.registrarActividad(ahoraMs = 1_000_000)

        assertFalse(repo.cerrarSiInactivo(ahoraMs = 1_000_000 + 4 * minuto))
        assertNotNull(repo.usuarioActual)
        assertFalse(repo.cierrePorInactividad.value)
    }

    @Test
    fun trasCincoMinutosSinUsoSeCierraYQuedaAuditado() = runBlocking<Unit> {
        iniciarSesion()
        repo.registrarActividad(ahoraMs = 1_000_000)

        assertTrue(repo.cerrarSiInactivo(ahoraMs = 1_000_000 + 5 * minuto))
        assertNull(repo.usuarioActual)
        assertTrue(repo.cierrePorInactividad.value)
        verify(auditoria).registrar(eq(usuario.nombre), eq(AccionAuditoria.CIERRE_SESION), eq("Cierre automático por inactividad (5 min)"))
    }

    @Test
    fun sinSesionNoHaceNada() = runBlocking<Unit> {
        assertFalse(repo.cerrarSiInactivo(ahoraMs = Long.MAX_VALUE))
        verify(auditoria, never()).registrar(any(), any(), any())
    }
}
