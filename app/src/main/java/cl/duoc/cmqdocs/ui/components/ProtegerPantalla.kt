package cl.duoc.cmqdocs.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext

/**
 * Protección de datos personales: mientras esta pantalla está visible no se permiten
 * capturas ni grabaciones de pantalla, y el contenido se oculta en "apps recientes".
 * Se usa en las pantallas que muestran expedientes, documentos o auditoría.
 */
@Composable
fun ProtegerPantalla() {
    val activity = LocalContext.current.buscarActivity() ?: return
    DisposableEffect(activity) {
        activity.window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        onDispose { activity.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE) }
    }
}

private tailrec fun Context.buscarActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.buscarActivity()
    else -> null
}
