package cl.duoc.cmqdocs.viewmodel

import cl.duoc.cmqdocs.data.model.Documento
import cl.duoc.cmqdocs.data.model.EstadoDocumento
import cl.duoc.cmqdocs.data.model.TipoDocumento
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Reglas de avisos y notificaciones: rechazados, vencidos, por vencer y pendientes. */
class AvisosTest {

    private val hoy = LocalDate.of(2026, 11, 28)

    private fun doc(
        id: Int,
        estado: EstadoDocumento = EstadoDocumento.APROBADO,
        vence: LocalDate? = null,
        observacion: String? = null
    ) = Documento(
        id, 1, "Doc $id", TipoDocumento.CERTIFICADO, estado, "doc.pdf", "2026-01-01",
        "Ana Pérez (ficticio)", vence?.toString(), observacion
    )

    @Test fun sinDocumentosNoHayAvisos() = assertTrue(Avisos.deDocumentos(emptyList(), hoy).isEmpty())

    @Test fun documentoSinVencimientoNoGeneraAviso() =
        assertTrue(Avisos.deDocumentos(listOf(doc(1)), hoy).isEmpty())

    @Test fun rechazadoGeneraAvisoConMotivo() {
        val avisos = Avisos.deDocumentos(listOf(doc(1, EstadoDocumento.RECHAZADO, observacion = "Falta firma")), hoy)
        assertEquals(TipoAviso.RECHAZADO, avisos.single().tipo)
        assertTrue(avisos.single().mensaje.contains("Falta firma"))
    }

    @Test fun venceEnTreintaDiasEsPorVencer() = // borde superior
        assertEquals(TipoAviso.POR_VENCER, Avisos.deDocumentos(listOf(doc(1, vence = hoy.plusDays(30))), hoy).single().tipo)

    @Test fun venceEnTreintaYUnDiasNoAvisa() =
        assertTrue(Avisos.deDocumentos(listOf(doc(1, vence = hoy.plusDays(31))), hoy).isEmpty())

    @Test fun venceHoyEsPorVencerNoVencido() { // borde inferior
        val aviso = Avisos.deDocumentos(listOf(doc(1, vence = hoy)), hoy).single()
        assertEquals(TipoAviso.POR_VENCER, aviso.tipo)
        assertTrue(aviso.mensaje.endsWith("vence hoy."))
    }

    @Test fun vencioAyerEsVencido() =
        assertEquals(TipoAviso.VENCIDO, Avisos.deDocumentos(listOf(doc(1, vence = hoy.minusDays(1))), hoy).single().tipo)

    @Test fun rechazadoYVencidoSoloAvisaRechazo() =
        assertEquals(
            listOf(TipoAviso.RECHAZADO),
            Avisos.deDocumentos(listOf(doc(1, EstadoDocumento.RECHAZADO, vence = hoy.minusDays(5))), hoy).map { it.tipo }
        )

    @Test fun ordenPorUrgencia() {
        val avisos = Avisos.deDocumentos(
            listOf(
                doc(1, vence = hoy.plusDays(20)),
                doc(2, vence = hoy.minusDays(3)),
                doc(3, EstadoDocumento.RECHAZADO),
                doc(4, vence = hoy.plusDays(2))
            ),
            hoy
        )
        assertEquals(
            listOf(TipoAviso.RECHAZADO, TipoAviso.VENCIDO, TipoAviso.POR_VENCER, TipoAviso.POR_VENCER),
            avisos.map { it.tipo }
        )
        // Entre los por vencer, primero el más cercano
        assertEquals("porvencer-4", avisos[2].clave)
    }

    @Test fun textoPlazoManana() =
        assertEquals("vence mañana", Avisos.textoPlazo(doc(1, vence = hoy.plusDays(1)), hoy))

    @Test fun ceroPendientesNoAvisa() = assertNull(Avisos.dePendientes(0))
    @Test fun unPendienteEnSingular() = assertEquals("Hay 1 documento esperando tu revisión.", Avisos.dePendientes(1)?.mensaje)
    @Test fun variosPendientesEnPlural() = assertEquals("Hay 4 documentos esperando tu revisión.", Avisos.dePendientes(4)?.mensaje)
}
