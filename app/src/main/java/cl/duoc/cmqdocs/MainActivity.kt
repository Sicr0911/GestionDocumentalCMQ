package cl.duoc.cmqdocs

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import cl.duoc.cmqdocs.data.repository.RepositoryProvider
import cl.duoc.cmqdocs.ui.AppNavigation
import cl.duoc.cmqdocs.ui.components.LocalRegistrarActividad
import cl.duoc.cmqdocs.ui.theme.CMQDocsTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Inicia la composición y vigila la inactividad de la sesión; la app vive en ui/, viewmodel/ y data/. */
class MainActivity : ComponentActivity() {

    private val authRepository get() = RepositoryProvider.authRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Íconos de la barra de estado legibles en tema claro y oscuro
        enableEdgeToEdge()

        // Mientras la app está visible se revisa cada 15 s si la sesión superó el tiempo de inactividad.
        // Al volver desde segundo plano también se revisa de inmediato.
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                while (true) {
                    authRepository.cerrarSiInactivo()
                    delay(15_000)
                }
            }
        }

        setContent {
            CMQDocsTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    // Los campos de texto también cuentan como actividad (ver CampoFormulario).
                    CompositionLocalProvider(LocalRegistrarActividad provides { authRepository.registrarActividad() }) {
                        // safeDrawingPadding: el contenido no queda bajo la barra de estado ni bajo el teclado,
                        // pero el color de fondo sí cubre toda la ventana.
                        Box(Modifier.safeDrawingPadding()) { AppNavigation() }
                    }
                }
            }
        }
    }

    /** Cualquier toque o tecla cuenta como actividad del usuario. */
    override fun onUserInteraction() {
        super.onUserInteraction()
        authRepository.registrarActividad()
    }
}
