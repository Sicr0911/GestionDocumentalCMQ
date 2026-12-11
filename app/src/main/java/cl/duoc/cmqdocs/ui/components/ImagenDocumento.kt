package cl.duoc.cmqdocs.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Muestra una foto guardada: indicador mientras carga, imagen o mensaje si no se pudo leer. */
@Composable
fun ImagenDocumento(ruta: String, modifier: Modifier = Modifier) {
    var cargando by remember(ruta) { mutableStateOf(true) }
    var imagen by remember(ruta) { mutableStateOf<ImageBitmap?>(null) }
    // Leer el archivo es lento: se hace fuera del hilo principal para no congelar la pantalla.
    LaunchedEffect(ruta) {
        imagen = withContext(Dispatchers.IO) { leerImagen(ruta) }
        cargando = false
    }
    val forma = RoundedCornerShape(12.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 120.dp, max = 360.dp)
            .clip(forma)
            .border(1.dp, MaterialTheme.colorScheme.outline, forma),
        contentAlignment = Alignment.Center
    ) {
        Crossfade(targetState = cargando to imagen, label = "imagenDocumento") { (estaCargando, bitmap) ->
            when {
                estaCargando -> CircularProgressIndicator()
                bitmap != null -> Image(
                    bitmap = bitmap,
                    contentDescription = "Foto del documento",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth()
                )
                else -> Text("No se pudo cargar la imagen")
            }
        }
    }
}

/** Reduce la foto al tamaño de pantalla y respeta la orientación con que se tomó. */
private fun leerImagen(ruta: String): ImageBitmap? {
    val dimensiones = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(ruta, dimensiones)
    if (dimensiones.outWidth <= 0 || dimensiones.outHeight <= 0) return null

    var escala = 1
    while (maxOf(dimensiones.outWidth, dimensiones.outHeight) / (escala * 2) >= LADO_MAXIMO) escala *= 2
    val bitmap = BitmapFactory.decodeFile(ruta, BitmapFactory.Options().apply { inSampleSize = escala })
        ?: return null

    val grados = when (ExifInterface(ruta).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
        else -> 0f
    }
    val final = if (grados == 0f) {
        bitmap
    } else {
        Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, Matrix().apply { postRotate(grados) }, true)
    }
    return final.asImageBitmap()
}

private const val LADO_MAXIMO = 1280
