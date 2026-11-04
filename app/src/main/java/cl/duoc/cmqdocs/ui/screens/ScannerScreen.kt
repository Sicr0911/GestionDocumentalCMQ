package cl.duoc.cmqdocs.ui.screens

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import cl.duoc.cmqdocs.ui.components.BarraSuperior
import cl.duoc.cmqdocs.ui.components.BotonPrincipal
import cl.duoc.cmqdocs.ui.components.ImagenDocumento
import cl.duoc.cmqdocs.ui.components.TextoErrorAnimado
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * Recurso nativo: digitaliza un documento físico con la cámara.
 * Flujo: botón -> ¿hay permiso? -> si no, se pide al usuario -> se abre la cámara -> la foto queda
 * en el almacenamiento privado de la app (no en la galería) -> se muestra aquí -> pasa al formulario.
 */
@Composable
fun ScannerScreen(
    onUsarCaptura: (nombreArchivo: String, ruta: String) -> Unit,
    onVolver: () -> Unit
) {
    val context = LocalContext.current
    // rememberSaveable: la cámara es otra app; Android podría recrear esta pantalla mientras está abierta.
    var rutaEnCurso by rememberSaveable { mutableStateOf<String?>(null) }
    var rutaCaptura by rememberSaveable { mutableStateOf<String?>(null) }
    var permisoRechazado by rememberSaveable { mutableStateOf(false) }
    var errorCamara by rememberSaveable { mutableStateOf<String?>(null) }

    val camara = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { exito ->
        val ruta = rutaEnCurso
        rutaEnCurso = null
        if (exito && ruta != null) {
            rutaCaptura?.let { File(it).delete() }
            rutaCaptura = ruta
        } else {
            // El usuario canceló: se borra el archivo vacío.
            ruta?.let { File(it).delete() }
        }
    }

    val abrirCamara = {
        val archivo = crearArchivoCaptura(context)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", archivo)
        rutaEnCurso = archivo.absolutePath
        try {
            camara.launch(uri)
        } catch (e: ActivityNotFoundException) {
            archivo.delete()
            rutaEnCurso = null
            errorCamara = "No se encontró una app de cámara. Adjunta un archivo existente."
        }
    }

    val permisoCamara = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { concedido ->
        permisoRechazado = !concedido
        if (concedido) abrirCamara()
    }

    val tomarFoto = {
        errorCamara = null
        when {
            !context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY) ->
                errorCamara = "Este dispositivo no tiene cámara. Adjunta un archivo existente."
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED -> {
                permisoRechazado = false
                abrirCamara()
            }
            else -> permisoCamara.launch(Manifest.permission.CAMERA)
        }
    }

    // Una foto que no se usó no debe quedar guardada en el teléfono.
    val salir = {
        rutaCaptura?.let { File(it).delete() }
        onVolver()
    }
    BackHandler(enabled = rutaCaptura != null, onBack = salir)

    Scaffold(topBar = { BarraSuperior("Digitalizar documento", salir) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "Ubica el documento sobre una superficie plana, con buena luz y sin otros papeles alrededor.",
                style = MaterialTheme.typography.bodyMedium
            )

            // Permiso rechazado: se explica la consecuencia y se ofrecen alternativas.
            AnimatedVisibility(visible = permisoRechazado) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Sin permiso de cámara", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "No podemos digitalizar el documento. Activa el permiso en Ajustes " +
                                "o vuelve al formulario y adjunta un archivo existente.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        OutlinedButton(
                            onClick = {
                                context.startActivity(
                                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                                        .setData(Uri.fromParts("package", context.packageName, null))
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Abrir Ajustes") }
                    }
                }
            }
            TextoErrorAnimado(errorCamara)

            val ruta = rutaCaptura
            AnimatedVisibility(visible = ruta != null) {
                if (ruta != null) ImagenDocumento(ruta)
            }

            if (ruta != null) {
                BotonPrincipal(
                    texto = "Usar esta captura",
                    onClick = { onUsarCaptura(File(ruta).name, ruta) }
                )
                OutlinedButton(onClick = tomarFoto, modifier = Modifier.fillMaxWidth()) {
                    Text("Tomar otra")
                }
            } else {
                BotonPrincipal(texto = "Abrir cámara", onClick = tomarFoto)
            }
        }
    }
}

/** Crea el archivo donde la cámara escribirá la foto, dentro del almacenamiento privado de la app. */
private fun crearArchivoCaptura(context: Context): File {
    val carpeta = File(context.filesDir, "capturas").apply { mkdirs() }
    val marca = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"))
    return File(carpeta, "captura_$marca.jpg")
}
