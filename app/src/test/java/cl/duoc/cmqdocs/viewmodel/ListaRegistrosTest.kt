package cl.duoc.cmqdocs.viewmodel

import cl.duoc.cmqdocs.data.model.AccionAuditoria
import cl.duoc.cmqdocs.data.model.RegistroAcceso
import cl.duoc.cmqdocs.data.repository.PaginaRegistros
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

/** "Cargar más" en la auditoría: agrega la página siguiente sin repetir registros. */
class ListaRegistrosTest {

    private fun registros(ids: IntProgression) =
        ids.map { RegistroAcceso(it, "2026-12-10 10:00:00", "ti@demo.test", AccionAuditoria.CONSULTA, "Registro $it") }

    @Test
    fun laPaginaSiguienteSeAgregaSinRepetir() {
        val primera = ListaRegistros(registros(10 downTo 6), total = 10, hayMas = true)

        // Entró un registro nuevo: la página siguiente vuelve a traer el 6.
        val lista = primera.mas(PaginaRegistros(registros(6 downTo 1), hayMas = false, total = 11))

        assertEquals((10 downTo 1).toList(), lista.registros.map { it.id })
        assertEquals(1, lista.pagina)
        assertEquals(11L, lista.total)
        assertFalse(lista.hayMas)
    }
}
