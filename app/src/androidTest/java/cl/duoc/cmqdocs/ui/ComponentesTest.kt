package cl.duoc.cmqdocs.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import cl.duoc.cmqdocs.data.model.EstadoDocumento
import cl.duoc.cmqdocs.ui.components.AvisoSinConexion
import cl.duoc.cmqdocs.ui.components.BotonPrincipal
import cl.duoc.cmqdocs.ui.components.EstadoChip
import cl.duoc.cmqdocs.ui.theme.CMQDocsTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Pruebas de interfaz de componentes compartidos. */
@RunWith(AndroidJUnit4::class)
class ComponentesTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun avisoSinConexionExplicaQueLosDatosPuedenEstarDesactualizados() {
        compose.setContent { CMQDocsTheme { AvisoSinConexion() } }

        compose.onNodeWithText("Sin conexión", substring = true).assertIsDisplayed()
    }

    @Test
    fun estadoChipMuestraElEstadoConTexto() {
        // El estado no depende solo del color: también se lee (accesibilidad).
        compose.setContent { CMQDocsTheme { EstadoChip(EstadoDocumento.RECHAZADO) } }

        compose.onNodeWithText(EstadoDocumento.RECHAZADO.etiqueta).assertIsDisplayed()
    }

    @Test
    fun botonDeshabilitadoNoSePuedePresionar() {
        compose.setContent { CMQDocsTheme { BotonPrincipal("Guardar documento", onClick = {}, habilitado = false) } }

        compose.onNodeWithText("Guardar documento").assertIsNotEnabled()
    }
}
