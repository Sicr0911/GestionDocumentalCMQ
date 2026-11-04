package cl.duoc.cmqdocs.data.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Control de acceso: cada perfil solo accede a lo necesario para sus funciones. */
class PermisosTest {

    private val centroNorte = "CESFAM Norte"

    private fun usuario(rol: Rol, funcionarioId: Int? = null, centro: String? = null) =
        Usuario(1, "Prueba", "prueba@demo.test", rol, funcionarioId, centro)

    private fun funcionario(id: Int, centro: String) =
        Funcionario(id, "1-9", "Ficticio", "Cargo", "Profesión", centro, TipoContrato.PLANTA, "2020-01-01", true)

    private fun documento(estado: EstadoDocumento, funcionarioId: Int = 1) =
        Documento(1, funcionarioId, "Título", TipoDocumento.OTRO, estado, "a.pdf", "2026-01-01", "Prueba", null, null)

    @Test fun funcionarioVeSoloSuExpediente() {
        val ana = usuario(Rol.FUNCIONARIO, funcionarioId = 1)
        assertTrue(ana.puedeVerExpediente(funcionario(1, centroNorte)))
        assertFalse(ana.puedeVerExpediente(funcionario(2, centroNorte)))
    }

    @Test fun jefaturaVeSoloSuCentro() {
        val jefa = usuario(Rol.JEFATURA, centro = centroNorte)
        assertTrue(jefa.puedeVerExpediente(funcionario(2, centroNorte)))
        assertFalse(jefa.puedeVerExpediente(funcionario(3, "CECOSF Sur")))
    }

    @Test fun tiNoVeExpedientes() {
        assertFalse(usuario(Rol.ADMIN_TI).puedeVerExpediente(funcionario(1, centroNorte)))
    }

    @Test fun funcionarioCargaSoloEnSuExpediente() {
        val ana = usuario(Rol.FUNCIONARIO, funcionarioId = 1)
        assertTrue(ana.puedeCargarEn(1))
        assertFalse(ana.puedeCargarEn(2))
    }

    @Test fun jefaturaNoCargaDocumentos() {
        assertFalse(usuario(Rol.JEFATURA, centro = centroNorte).puedeCargarEn(1))
    }

    @Test fun documentoAprobadoNoSeEditaNiElimina() {
        val rrhh = usuario(Rol.RRHH)
        assertFalse(rrhh.puedeGestionar(documento(EstadoDocumento.APROBADO)))
        assertTrue(rrhh.puedeGestionar(documento(EstadoDocumento.PENDIENTE)))
        assertTrue(rrhh.puedeGestionar(documento(EstadoDocumento.RECHAZADO)))
    }

    @Test fun soloJefaturaYRrhhValidan() {
        assertTrue(Rol.JEFATURA.puedeValidar)
        assertTrue(Rol.RRHH.puedeValidar)
        assertFalse(Rol.FUNCIONARIO.puedeValidar)
        assertFalse(Rol.ADMIN_TI.puedeValidar)
    }
}
