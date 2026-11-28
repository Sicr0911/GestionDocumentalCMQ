package cl.duoc.cmqdocs.viewmodel

import cl.duoc.cmqdocs.data.model.Feriado
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Reglas de plazos hábiles: casos válidos, inválidos y de borde. */
class PlazosTest {

    // Feriados reales de 2026 tomados de la respuesta de la API
    private val feriados = listOf(
        Feriado("2026-09-18", "Independencia Nacional", true),
        Feriado("2026-09-19", "Día de las Glorias del Ejército", true),
        Feriado("2026-12-08", "Inmaculada Concepción", true),
        Feriado("2026-12-25", "Navidad", true)
    )
    private val fechas = Plazos.fechasDe(feriados)

    // ---------- Día hábil ----------
    @Test fun lunesSinFeriadoEsHabil() = assertTrue(Plazos.esDiaHabil(LocalDate.of(2026, 11, 30), fechas))
    @Test fun sabadoNoEsHabil() = assertFalse(Plazos.esDiaHabil(LocalDate.of(2026, 11, 28), fechas))
    @Test fun feriadoEnDiaDeSemanaNoEsHabil() = assertFalse(Plazos.esDiaHabil(LocalDate.of(2026, 12, 8), fechas))

    // ---------- Sumar días hábiles ----------
    @Test fun plazoDentroDeLaSemana() =
        // lunes 30/11 + 3 hábiles = jueves 03/12
        assertEquals(LocalDate.of(2026, 12, 3), Plazos.sumarDiasHabiles(LocalDate.of(2026, 11, 30), 3, fechas))

    @Test fun plazoSaltaFinDeSemana() =
        // viernes 27/11 + 1 hábil = lunes 30/11 (borde: el siguiente día hábil)
        assertEquals(LocalDate.of(2026, 11, 30), Plazos.sumarDiasHabiles(LocalDate.of(2026, 11, 27), 1, fechas))

    @Test fun plazoSaltaFeriado() =
        // lunes 07/12 + 1 hábil: el martes 08/12 es feriado → miércoles 09/12
        assertEquals(LocalDate.of(2026, 12, 9), Plazos.sumarDiasHabiles(LocalDate.of(2026, 12, 7), 1, fechas))

    @Test fun plazoSaltaFiestasPatrias() =
        // jueves 17/09 + 1 hábil: 18 y 19 feriados, 20 domingo → lunes 21/09
        assertEquals(LocalDate.of(2026, 9, 21), Plazos.sumarDiasHabiles(LocalDate.of(2026, 9, 17), 1, fechas))

    @Test(expected = IllegalArgumentException::class)
    fun plazoCeroNoSePermite() {
        Plazos.sumarDiasHabiles(LocalDate.of(2026, 11, 30), 0, fechas)
    }

    // ---------- Próximo feriado ----------
    @Test fun proximoFeriadoDesdeNoviembre() =
        assertEquals("Inmaculada Concepción", Plazos.proximoFeriado(feriados, LocalDate.of(2026, 11, 28))?.localName)

    @Test fun proximoFeriadoIncluyeElMismoDia() =
        assertEquals("Navidad", Plazos.proximoFeriado(feriados, LocalDate.of(2026, 12, 25))?.localName)

    @Test fun sinFeriadosRestantesDevuelveNull() =
        assertNull(Plazos.proximoFeriado(feriados, LocalDate.of(2026, 12, 26)))

    // ---------- Validación del campo "días hábiles" ----------
    @Test fun diasVacioEsObligatorio() = assertNotNull(Validaciones.diasHabiles(" "))
    @Test fun diasConLetrasEsInvalido() = assertEquals("Ingresa solo números", Validaciones.diasHabiles("cinco"))
    @Test fun diasCeroEsInvalido() = assertNotNull(Validaciones.diasHabiles("0"))
    @Test fun diasUnoEsValido() = assertNull(Validaciones.diasHabiles("1"))
    @Test fun diasSesentaEsValido() = assertNull(Validaciones.diasHabiles("60"))
    @Test fun diasSesentaYUnoEsInvalido() = assertNotNull(Validaciones.diasHabiles("61"))
}
