package cl.duoc.cmqdocs

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import cl.duoc.cmqdocs.ui.AppNavigation
import cl.duoc.cmqdocs.ui.theme.CMQDocsTheme

/** Solo inicia la composición; la app vive en ui/, viewmodel/ y data/. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Íconos de la barra de estado legibles en tema claro y oscuro
        enableEdgeToEdge()
        setContent {
            CMQDocsTheme {
                Surface(
                    // safeDrawingPadding: el contenido no queda bajo la barra de estado ni bajo el teclado
                    modifier = Modifier
                        .fillMaxSize()
                        .safeDrawingPadding(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppNavigation()
                }
            }
        }
    }
}
