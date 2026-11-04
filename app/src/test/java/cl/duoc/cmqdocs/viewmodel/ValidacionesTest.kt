package cl.duoc.cmqdocs.viewmodel

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

/** Casos válido, inválido y límite de cada regla del formulario. */
class ValidacionesTest {

    private val hoy = LocalDate.of(2026, 11, 3)

    // ---------- Correo ----------
    @Test fun correoVacioEsObligatorio() = assertEquals("El correo es obligatorio", Validaciones.correo("  "))
    @Test fun correoSinArrobaEsInvalido() = assertNotNull(Validaciones.correo("usuario.demo.test"))
    @Test fun correoValido() = assertNull(Validaciones.correo("rrhh@demo.test"))

    // ---------- Contraseña ----------
    @Test fun claveVaciaEsObligatoria() = assertEquals("La contraseña es obligatoria", Validaciones.clave(""))
    @Test fun claveDeSieteCaracteresEsCorta() = assertNotNull(Validaciones.clave("Demo123"))
    @Test fun claveDeOchoCaracteresEsValida() = assertNull(Validaciones.clave("Demo1234"))

    // ---------- Título (3 a 80) ----------
    @Test fun tituloSoloEspaciosEsObligatorio() = assertEquals("El título es obligatorio", Validaciones.titulo("   "))
    @Test fun tituloDeDosCaracteresEsCorto() = assertNotNull(Validaciones.titulo("ab"))
    @Test fun tituloDeTresCaracteresEsValido() = assertNull(Validaciones.titulo("abc"))
    @Test fun tituloDeOchentaCaracteresEsValido() = assertNull(Validaciones.titulo("a".repeat(80)))
    @Test fun tituloDeOchentaYUnoEsLargo() = assertNotNull(Validaciones.titulo("a".repeat(81)))

    // ---------- Archivo ----------
    @Test fun archivoNuloEsObligatorio() = assertNotNull(Validaciones.archivo(null))
    @Test fun archivoPdfEsValido() = assertNull(Validaciones.archivo("certificado.PDF"))
    @Test fun archivoExeNoSePermite() =
        assertEquals("Formato no permitido. Usa PDF, JPG o PNG", Validaciones.archivo("virus.exe"))

    // ---------- Fecha de vencimiento (regla de negocio) ----------
    @Test fun fechaOpcionalVaciaEsValida() = assertNull(Validaciones.fechaVencimiento("", obligatoria = false, hoy = hoy))
    @Test fun fechaObligatoriaVaciaEsError() = assertNotNull(Validaciones.fechaVencimiento("", obligatoria = true, hoy = hoy))
    @Test fun fechaConFormatoIncorrecto() = assertNotNull(Validaciones.fechaVencimiento("2026-12-31", true, hoy))
    @Test fun fechaImposibleEsInvalida() = assertNotNull(Validaciones.fechaVencimiento("31/02/2027", true, hoy))
    @Test fun fechaAyerEstaVencida() =
        assertEquals("No se pueden cargar documentos ya vencidos", Validaciones.fechaVencimiento("02/11/2026", true, hoy))
    @Test fun fechaHoyEsValida() = assertNull(Validaciones.fechaVencimiento("03/11/2026", true, hoy))

    @Test fun fechaIsoSeMuestraEnFormatoDelFormulario() = assertEquals("31/12/2027", Validaciones.formatearFecha("2027-12-31"))

    // ---------- Motivo de rechazo ----------
    @Test fun motivoVacioEsObligatorio() = assertNotNull(Validaciones.motivoRechazo(""))
    @Test fun motivoCortoEsInsuficiente() = assertNotNull(Validaciones.motivoRechazo("falta"))
    @Test fun motivoDetalladoEsValido() = assertNull(Validaciones.motivoRechazo("Falta la firma de la jefatura"))
}
