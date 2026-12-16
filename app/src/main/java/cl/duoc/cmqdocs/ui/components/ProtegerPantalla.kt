package cl.duoc.cmqdocs.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import java.util.WeakHashMap

/**
 * Cuántas pantallas protegidas hay en composición por Activity. Solo se usa desde el hilo principal.
 * Durante la transición entre dos pantallas conviven ambas: sin el conteo, la que sale quitaría
 * la protección que la nueva acaba de activar.
 */
private val pantallasProtegidas = WeakHashMap<Activity, Int>()

/**
 * Protección de datos personales: mientras esta pantalla está visible no se permiten
 * capturas ni grabaciones de pantalla, y el contenido se oculta en "apps recientes".
 * Se usa en las pantallas que muestran expedientes, documentos (también al cargarlos) o auditoría.
 */
@Composable
fun ProtegerPantalla() {
    val activity = LocalContext.current.buscarActivity() ?: return
    DisposableEffect(activity) {
        pantallasProtegidas[activity] = (pantallasProtegidas[activity] ?: 0) + 1
        activity.window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        onDispose {
            val restantes = (pantallasProtegidas[activity] ?: 1) - 1
            if (restantes > 0) {
                pantallasProtegidas[activity] = restantes
            } else {
                pantallasProtegidas.remove(activity)
                activity.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
        }
    }
}

private tailrec fun Context.buscarActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.buscarActivity()
    else -> null
}
