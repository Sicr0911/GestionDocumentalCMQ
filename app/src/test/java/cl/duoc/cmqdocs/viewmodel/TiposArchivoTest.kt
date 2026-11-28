package cl.duoc.cmqdocs.viewmodel

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Reglas de archivos adjuntos: tipo MIME, vista previa y tamaño máximo. */
class TiposArchivoTest {

    @Test fun pdfEnMayusculasSeReconoce() = assertEquals("application/pdf", TiposArchivo.mimeDe("Contrato.PDF"))
    @Test fun jpegConCuatroLetras() = assertEquals("image/jpeg", TiposArchivo.mimeDe("foto.jpeg"))
    @Test fun extensionDesconocida() = assertEquals("application/octet-stream", TiposArchivo.mimeDe("datos.xyz"))
    @Test fun sinExtension() = assertEquals("", TiposArchivo.extension("archivo"))
    @Test fun nombreConVariosPuntos() = assertEquals("png", TiposArchivo.extension("cert.2026.v2.png"))

    @Test fun pngTieneVistaPrevia() = assertTrue(TiposArchivo.esImagen("foto.png"))
    @Test fun pdfNoTieneVistaPrevia() = assertFalse(TiposArchivo.esImagen("contrato.pdf"))

    @Test fun archivoVacioEsInvalido() = assertNotNull(TiposArchivo.validarTamano(0))
    @Test fun tamanoDesconocidoSeAcepta() = assertNull(TiposArchivo.validarTamano(-1))
    @Test fun exactamenteDiezMegasSeAcepta() = assertNull(TiposArchivo.validarTamano(TiposArchivo.TAMANO_MAXIMO_BYTES))
    @Test fun unByteSobreElLimiteSeRechaza() =
        assertEquals("El archivo supera los 10 MB", TiposArchivo.validarTamano(TiposArchivo.TAMANO_MAXIMO_BYTES + 1))
}
