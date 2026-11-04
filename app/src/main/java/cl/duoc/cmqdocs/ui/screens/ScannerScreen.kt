package cl.duoc.cmqdocs.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import cl.duoc.cmqdocs.ui.components.BarraSuperior
import cl.duoc.cmqdocs.ui.components.BotonPrincipal
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * Digitaliza un documento físico con la app de cámara del sistema.
 * La imagen solo se mantiene en memoria: no se guarda una copia en la galería del teléfono.
 * (Cuando exista backend real, aquí se enviarían los bytes; hoy solo se registra el nombre.)
 */
@Composable
fun ScannerScreen(
    onUsarCaptura: (nombreArchivo: String) -> Unit,
    onVolver: () -> Unit
) {
    var captura by remember { mutableStateOf<Bitmap?>(null) }
    val camara = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
        if (bitmap != null) captura = bitmap
    }

    Scaffold(topBar = { BarraSuperior("Digitalizar documento", onVolver) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "Ubica el documento sobre una superficie plana, con buena luz y sin otros papeles alrededor.",
                style = MaterialTheme.typography.bodyMedium
            )

            val imagen = captura
            if (imagen != null) {
                Image(
                    bitmap = imagen.asImageBitmap(),
                    contentDescription = "Vista previa del documento capturado",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 400.dp)
                )
                BotonPrincipal(
                    texto = "Usar esta captura",
                    onClick = {
                        val marca = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"))
                        onUsarCaptura("captura_$marca.jpg")
                    }
                )
                OutlinedButton(onClick = { camara.launch(null) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Tomar otra")
                }
            } else {
                BotonPrincipal(texto = "Abrir cámara", onClick = { camara.launch(null) })
            }
        }
    }
}
