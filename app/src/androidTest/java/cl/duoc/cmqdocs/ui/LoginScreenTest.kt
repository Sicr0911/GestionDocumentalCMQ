package cl.duoc.cmqdocs.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import cl.duoc.cmqdocs.data.database.AppDatabase
import cl.duoc.cmqdocs.data.network.FakeApiService
import cl.duoc.cmqdocs.data.repository.AuditoriaRepository
import cl.duoc.cmqdocs.data.repository.AuthRepository
import cl.duoc.cmqdocs.ui.screens.login.LoginScreen
import cl.duoc.cmqdocs.ui.theme.CMQDocsTheme
import cl.duoc.cmqdocs.viewmodel.LoginViewModel
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Prueba de interfaz de la pantalla de login (se ejecuta en el emulador).
 * Usa la API simulada y una base Room en memoria: no necesita el backend ni toca los datos de la app.
 */
@RunWith(AndroidJUnit4::class)
class LoginScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private lateinit var db: AppDatabase
    private var ingreso = false

    @Before
    fun preparar() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        val auth = AuthRepository(FakeApiService(context), AuditoriaRepository(db.auditoriaDao()))
        compose.setContent {
            CMQDocsTheme { LoginScreen(onIngresoExitoso = { ingreso = true }, viewModel = LoginViewModel(auth)) }
        }
    }

    @After
    fun cerrar() = db.close()

    @Test
    fun camposVaciosMuestranLosErrores() {
        compose.onNodeWithText("Ingresar").performClick()

        compose.onNodeWithText("El correo es obligatorio").assertIsDisplayed()
        compose.onNodeWithText("La contraseña es obligatoria").assertIsDisplayed()
    }

    @Test
    fun correoMalEscritoSeExplica() {
        compose.onNodeWithText("Correo institucional").performTextInput("ana.cmq.cl")
        compose.onNodeWithText("Ingresar").performClick()

        compose.onNodeWithText("Ingresa un correo válido, por ejemplo nombre@dominio.cl").assertIsDisplayed()
    }

    @Test
    fun botonMuestraYOcultaLaContrasena() {
        compose.onNodeWithText("Mostrar contraseña").performClick()
        compose.onNodeWithText("Ocultar contraseña").assertIsDisplayed()
    }

    @Test
    fun claveIncorrectaMuestraMensajeGenerico() {
        compose.onNodeWithText("Correo institucional").performTextInput("funcionario@demo.test")
        compose.onNodeWithText("Contraseña").performTextInput("Incorrecta1")
        compose.onNodeWithText("Ingresar").performClick()

        compose.waitUntil(timeoutMillis = 5_000) {
            compose.onAllNodesWithText("Correo o contraseña incorrectos").fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(!ingreso)
    }

    @Test
    fun credencialesCorrectasIngresan() {
        compose.onNodeWithText("Correo institucional").performTextInput("funcionario@demo.test")
        compose.onNodeWithText("Contraseña").performTextInput("Demo1234")
        compose.onNodeWithText("Ingresar").performClick()

        compose.waitUntil(timeoutMillis = 5_000) { ingreso }
    }
}
