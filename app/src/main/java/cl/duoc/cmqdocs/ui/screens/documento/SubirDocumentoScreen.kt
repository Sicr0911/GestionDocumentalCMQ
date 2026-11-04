package cl.duoc.cmqdocs.ui.screens.documento

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.duoc.cmqdocs.data.model.TipoDocumento
import cl.duoc.cmqdocs.ui.components.BarraSuperior
import cl.duoc.cmqdocs.ui.components.BotonPrincipal
import cl.duoc.cmqdocs.ui.components.CampoFormulario
import cl.duoc.cmqdocs.ui.components.ImagenDocumento
import cl.duoc.cmqdocs.ui.components.PantallaMensaje
import cl.duoc.cmqdocs.ui.components.SelectorOpciones
import cl.duoc.cmqdocs.ui.components.TextoErrorAnimado
import cl.duoc.cmqdocs.viewmodel.SubirDocumentoViewModel

/**
 * Formulario de carga. El ViewModel lo entrega Navigation.kt porque se comparte con ScannerScreen.
 */
@Composable
fun SubirDocumentoScreen(
    viewModel: SubirDocumentoViewModel,
    funcionarioIdInicial: Int,
    documentoIdEditar: Int,
    onEscanear: () -> Unit,
    onDocumentoGuardado: (id: Int, esEdicion: Boolean) -> Unit,
    onVolver: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(Unit) { viewModel.iniciar(funcionarioIdInicial, documentoIdEditar) }

    LaunchedEffect(state.documentoGuardadoId) {
        state.documentoGuardadoId?.let { onDocumentoGuardado(it, state.esEdicion) }
    }

    // Selector de archivos del sistema: no requiere permisos de almacenamiento.
    val selectorArchivo = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { viewModel.onArchivoSeleccionado(nombreDeArchivo(context, it)) }
    }

    val titulo = if (state.esEdicion) "Editar documento" else "Cargar documento"
    Scaffold(topBar = { BarraSuperior(titulo, onVolver) }) { padding ->
        if (state.sinPermiso) {
            PantallaMensaje("Tu perfil no tiene permiso para esta acción.", Modifier.padding(padding))
            return@Scaffold
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Completa los datos obligatorios", style = MaterialTheme.typography.bodyMedium)

            if (state.puedeElegirFuncionario) {
                SelectorOpciones(
                    etiqueta = "Funcionario",
                    seleccion = state.funcionarios.firstOrNull { it.id == state.funcionarioId },
                    opciones = state.funcionarios,
                    textoDe = { it.nombre },
                    onSeleccionar = { viewModel.onFuncionarioChange(it.id) },
                    error = state.errorFuncionario
                )
            } else if (!state.esEdicion) {
                Text("Se cargará en tu expediente.", style = MaterialTheme.typography.titleSmall)
            }

            CampoFormulario(
                valor = state.titulo,
                etiqueta = "Título del documento",
                error = state.errorTitulo,
                onValorChange = viewModel::onTituloChange,
                ayuda = "Ejemplo: Certificado curso IAAS 2026"
            )

            SelectorOpciones(
                etiqueta = "Tipo",
                seleccion = state.tipo,
                opciones = TipoDocumento.entries,
                textoDe = { it.etiqueta },
                onSeleccionar = viewModel::onTipoChange,
                error = state.errorTipo
            )

            // La fecha solo se pide cuando el tipo de documento vence: el campo aparece con animación.
            AnimatedVisibility(visible = state.requiereVencimiento) {
                CampoFormulario(
                    valor = state.fechaVencimiento,
                    etiqueta = "Fecha de vencimiento",
                    error = state.errorFecha,
                    onValorChange = viewModel::onFechaChange,
                    // Teclado de texto: el numérico no siempre incluye la tecla "/".
                    ayuda = "Formato dd/mm/aaaa"
                )
            }

            Text("Archivo", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { selectorArchivo.launch(arrayOf("application/pdf", "image/jpeg", "image/png")) },
                    modifier = Modifier.weight(1f)
                ) { Text("Elegir archivo") }
                OutlinedButton(onClick = onEscanear, modifier = Modifier.weight(1f)) { Text("Usar cámara") }
            }
            AnimatedVisibility(visible = state.nombreArchivo != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Adjunto: ${state.nombreArchivo.orEmpty()}", modifier = Modifier.weight(1f))
                    TextButton(onClick = viewModel::quitarArchivo) { Text("Quitar") }
                }
            }
            // Resultado del recurso nativo: la foto se ve dentro del formulario.
            val ruta = state.rutaImagen
            AnimatedVisibility(visible = ruta != null) {
                if (ruta != null) ImagenDocumento(ruta)
            }
            TextoErrorAnimado(state.errorArchivo)
            TextoErrorAnimado(state.errorGeneral)

            BotonPrincipal(
                texto = "Guardar documento",
                onClick = viewModel::enviar,
                habilitado = state.formularioCompleto,
                cargando = state.enviando
            )
            if (!state.formularioCompleto) {
                Text(
                    "Para guardar: elige funcionario, título, tipo y archivo.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

/** Obtiene el nombre visible del archivo elegido (por ejemplo "certificado.pdf"). */
private fun nombreDeArchivo(context: Context, uri: Uri): String {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
            val indice = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (indice >= 0) return cursor.getString(indice)
        }
    }
    return uri.lastPathSegment ?: "archivo"
}
