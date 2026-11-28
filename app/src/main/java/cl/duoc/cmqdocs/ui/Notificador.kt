package cl.duoc.cmqdocs.ui

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import cl.duoc.cmqdocs.MainActivity
import cl.duoc.cmqdocs.viewmodel.Aviso

/**
 * Recurso nativo: notificaciones del sistema.
 * En Android 13+ requiere el permiso POST_NOTIFICATIONS, que se pide en tiempo de ejecución (HomeScreen).
 */
object Notificador {

    private const val CANAL = "avisos_documentos"

    /** Se crea una vez al iniciar la app (CMQDocsApp). */
    fun crearCanal(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val canal = NotificationChannel(CANAL, "Avisos de documentos", NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "Documentos rechazados, vencidos, por vencer y pendientes de validación"
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(canal)
    }

    fun tienePermiso(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    /** Publica un aviso por notificación. Si no hay permiso no hace nada: los avisos siguen visibles en el inicio. */
    fun mostrar(context: Context, avisos: List<Aviso>) {
        if (!tienePermiso(context)) return
        val abrirApp = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE
        )
        val gestor = NotificationManagerCompat.from(context)
        avisos.forEach { aviso ->
            val notificacion = NotificationCompat.Builder(context, CANAL)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(aviso.titulo)
                .setContentText(aviso.mensaje)
                .setStyle(NotificationCompat.BigTextStyle().bigText(aviso.mensaje))
                // En la pantalla bloqueada solo se ve "CMQ Docs: contenido oculto" (datos personales).
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .setPublicVersion(
                    NotificationCompat.Builder(context, CANAL)
                        .setSmallIcon(android.R.drawable.ic_dialog_info)
                        .setContentTitle("CMQ Docs")
                        .setContentText("Tienes un aviso sobre tus documentos")
                        .build()
                )
                .setContentIntent(abrirApp)
                .setAutoCancel(true)
                .build()
            try {
                gestor.notify(aviso.clave.hashCode(), notificacion)
            } catch (e: SecurityException) {
                return // el permiso se revocó entre la verificación y la publicación
            }
        }
    }
}
