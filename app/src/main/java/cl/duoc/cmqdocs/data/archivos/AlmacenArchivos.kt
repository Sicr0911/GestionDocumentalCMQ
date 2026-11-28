package cl.duoc.cmqdocs.data.archivos

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import cl.duoc.cmqdocs.viewmodel.TiposArchivo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** Datos del archivo que el usuario eligió con el selector del sistema. */
data class ArchivoElegido(val nombre: String, val tamanoBytes: Long)

/**
 * Guarda los adjuntos en el almacenamiento privado de la app (filesDir/archivos).
 * Otras apps no pueden leerlos; solo se comparten con permiso temporal al abrirlos con el visor.
 */
object AlmacenArchivos {

    private const val CARPETA = "archivos"

    /** Nombre visible y tamaño del archivo elegido (el tamaño es -1 si el proveedor no lo informa). */
    fun leerDatos(context: Context, uri: Uri): ArchivoElegido {
        var nombre = uri.lastPathSegment ?: "archivo"
        var tamano = -1L
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val iNombre = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val iTamano = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (iNombre >= 0) nombre = cursor.getString(iNombre)
                    if (iTamano >= 0 && !cursor.isNull(iTamano)) tamano = cursor.getLong(iTamano)
                }
            }
        return ArchivoElegido(nombre, tamano)
    }

    /** Copia el contenido a la carpeta privada y devuelve la ruta, o null si no se pudo leer. */
    suspend fun copiar(context: Context, uri: Uri, nombre: String): String? = withContext(Dispatchers.IO) {
        val carpeta = File(context.filesDir, CARPETA).apply { mkdirs() }
        val marca = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"))
        val destino = File(carpeta, "adjunto_${marca}.${TiposArchivo.extension(nombre)}")
        try {
            val entrada = context.contentResolver.openInputStream(uri) ?: return@withContext null
            entrada.use { input -> destino.outputStream().use { output -> input.copyTo(output) } }
            destino.absolutePath
        } catch (e: Exception) {
            destino.delete()
            null
        }
    }

    /**
     * Abre el archivo con el visor del teléfono (PDF o imagen) dándole permiso de solo lectura temporal.
     * Devuelve false si no hay una app capaz de abrirlo.
     */
    fun abrir(context: Context, ruta: String, nombre: String): Boolean {
        val archivo = File(ruta)
        if (!archivo.exists()) return false
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", archivo)
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, TiposArchivo.mimeDe(nombre))
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        return try {
            context.startActivity(Intent.createChooser(intent, "Abrir documento"))
            true
        } catch (e: ActivityNotFoundException) {
            false
        }
    }
}
