package cl.duoc.cmqdocs.data.repository

import cl.duoc.cmqdocs.data.dao.AuditoriaDao
import cl.duoc.cmqdocs.data.model.AccionAuditoria
import cl.duoc.cmqdocs.data.network.BackendApiService
import cl.duoc.cmqdocs.data.network.PaginaAuditoria
import cl.duoc.cmqdocs.data.network.RegistroAuditoriaRemoto
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

/** El registro de auditoría del servidor se pide por páginas de 50 ("Cargar más"). */
class AuditoriaPaginacionTest {

    private val backend = mock<BackendApiService>()
    private val repo = AuditoriaRepository(mock<AuditoriaDao>(), backend) { "Bearer token-falso" }

    private fun registros(desde: Long, cantidad: Int) = (desde until desde + cantidad).map {
        RegistroAuditoriaRemoto(it, "2026-12-10 10:00:00", "ti@demo.test", AccionAuditoria.CONSULTA, "Registro $it")
    }

    @Test
    fun `la primera pagina avisa que quedan mas y pide 50 registros`() = runBlocking<Unit> {
        whenever(backend.getAuditoria(any(), eq(0), eq(50), eq(false)))
            .thenReturn(PaginaAuditoria(registros(1, 50), pagina = 0, totalElementos = 120, totalPaginas = 3))

        val pagina = repo.obtenerDelServidor(0).getOrThrow()

        assertEquals(50, pagina.registros.size)
        assertTrue(pagina.hayMas)
        assertEquals(120L, pagina.total)
        verify(backend).getAuditoria("Bearer token-falso", 0, 50, false)
    }

    @Test
    fun `la ultima pagina indica que no hay mas`() = runBlocking<Unit> {
        whenever(backend.getAuditoria(any(), eq(2), eq(50), eq(false)))
            .thenReturn(PaginaAuditoria(registros(101, 20), pagina = 2, totalElementos = 120, totalPaginas = 3))

        val pagina = repo.obtenerDelServidor(2).getOrThrow()

        assertEquals(20, pagina.registros.size)
        assertFalse(pagina.hayMas)
    }

    @Test
    fun `los incidentes los filtra el servidor y el total es de todo el registro`() = runBlocking<Unit> {
        whenever(backend.getAuditoria(any(), eq(0), eq(50), eq(true)))
            .thenReturn(PaginaAuditoria(registros(1, 50), pagina = 0, totalElementos = 73, totalPaginas = 2))

        val pagina = repo.obtenerDelServidor(soloIncidentes = true).getOrThrow()

        assertEquals(73L, pagina.total)
        assertTrue(pagina.hayMas)
    }

    @Test
    fun `sin backend no hay registro del servidor`() = runBlocking<Unit> {
        val local = AuditoriaRepository(mock<AuditoriaDao>())

        assertFalse(local.hayServidor)
        assertTrue(local.obtenerDelServidor().isFailure)
    }
}
