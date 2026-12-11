package cl.duoc.cmqdocs.ui.screens.home

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.cmqdocs.data.model.Usuario
import cl.duoc.cmqdocs.ui.Notificador
import cl.duoc.cmqdocs.ui.components.AvisoDatosFicticios
import cl.duoc.cmqdocs.ui.components.AvisoSinConexion
import cl.duoc.cmqdocs.ui.components.BarraSuperior
import cl.duoc.cmqdocs.ui.components.ContenedorActualizable
import cl.duoc.cmqdocs.ui.components.FlechaDetalle
import cl.duoc.cmqdocs.ui.components.Iniciales
import cl.duoc.cmqdocs.ui.components.PantallaCarga
import cl.duoc.cmqdocs.ui.components.Tarjeta
import cl.duoc.cmqdocs.ui.components.TituloSeccion
import cl.duoc.cmqdocs.ui.theme.coloresAtencion
import cl.duoc.cmqdocs.viewmodel.Aviso
import cl.duoc.cmqdocs.viewmodel.AvisosViewModel

/**
 * Menú principal. Solo muestra las opciones que el perfil del usuario tiene permitidas
 * (además, el backend vuelve a verificar cada permiso).
 */
@Composable
fun HomeScreen(
    usuario: Usuario?,
    onMiExpediente: (Int) -> Unit,
    onFuncionarios: () -> Unit,
    onSubirDocumento: () -> Unit,
    onPendientes: () -> Unit,
    onAuditoria: () -> Unit,
    onFeriados: () -> Unit,
    onCuenta: () -> Unit,
    avisosViewModel: AvisosViewModel = viewModel()
) {
    val context = LocalContext.current
    val avisos by avisosViewModel.avisos.collectAsStateWithLifecycle()
    val sinConexion by avisosViewModel.sinConexion.collectAsStateWithLifecycle()
    val actualizando by avisosViewModel.actualizando.collectAsStateWithLifecycle()
    var permisoPedido by rememberSaveable { mutableStateOf(false) }
    var conPermiso by remember { mutableStateOf(Notificador.tienePermiso(context)) }

    // Permiso en tiempo de ejecución (Android 13+). Si se rechaza, los avisos siguen visibles aquí.
    val pedirPermiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { concedido ->
        conPermiso = concedido
        // Si se rechaza, no se marcan como notificados: se enviarán si más adelante se concede el permiso.
        if (concedido) Notificador.mostrar(context, avisosViewModel.tomarNuevosParaNotificar())
    }

    LaunchedEffect(avisos) {
        if (avisos.isEmpty()) return@LaunchedEffect
        if (!conPermiso && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !permisoPedido) {
            permisoPedido = true
            pedirPermiso.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else if (conPermiso) {
            Notificador.mostrar(context, avisosViewModel.tomarNuevosParaNotificar())
        }
    }

    Scaffold(topBar = { BarraSuperior("CMQ Docs") }) { padding ->
        if (usuario == null) {
            PantallaCarga(Modifier.padding(padding))
            return@Scaffold
        }
        val rol = usuario.rol
        // Deslizar hacia abajo vuelve a consultar el servidor (avisos y pendientes).
        ContenedorActualizable(
            actualizando = actualizando,
            onActualizar = avisosViewModel::actualizar,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Iniciales(usuario.nombre)
                    Column {
                        Text(usuario.nombre, style = MaterialTheme.typography.titleLarge)
                        Text(
                            rol.etiqueta,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (sinConexion) AvisoSinConexion()

                if (avisos.isNotEmpty()) {
                    TarjetaAvisos(avisos, conPermiso)
                }

                TituloSeccion("Menú principal", Modifier.padding(top = 8.dp))
                usuario.funcionarioId?.let { id ->
                    OpcionMenu(Icons.Filled.Person, "Mi expediente", "Revisa tus documentos y su estado") { onMiExpediente(id) }
                }
                if (rol.puedeVerFuncionarios) {
                    OpcionMenu(Icons.Filled.Search, "Funcionarios", "Busca un funcionario y abre su expediente", onFuncionarios)
                }
                if (rol.puedeCargar) {
                    OpcionMenu(Icons.Filled.Add, "Cargar documento", "Adjunta un archivo o digitaliza con la cámara", onSubirDocumento)
                }
                if (rol.puedeValidar) {
                    OpcionMenu(Icons.Filled.Done, "Pendientes de validación", "Aprueba o rechaza documentos recibidos", onPendientes)
                }
                if (rol.puedeVerAuditoria) {
                    OpcionMenu(Icons.AutoMirrored.Filled.List, "Auditoría de accesos", "Trazabilidad e intentos de acceso sospechosos", onAuditoria)
                }
                OpcionMenu(Icons.Filled.DateRange, "Feriados y plazos", "Feriados de Chile y cálculo de días hábiles", onFeriados)
                OpcionMenu(Icons.Filled.AccountCircle, "Mi cuenta", "Datos de tu perfil y cierre de sesión", onCuenta)
                AvisoDatosFicticios(Modifier.padding(top = 8.dp))
            }
        }
    }
}

/** Avisos que requieren atención: rechazados, vencidos, por vencer y pendientes de validación. */
@Composable
private fun TarjetaAvisos(avisos: List<Aviso>, conPermiso: Boolean) {
    Tarjeta {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Notifications, contentDescription = null, tint = coloresAtencion().contenido)
                Text("Avisos (${avisos.size})", style = MaterialTheme.typography.titleMedium)
            }
            avisos.forEach { aviso ->
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Column {
                    Text(aviso.titulo, style = MaterialTheme.typography.labelLarge)
                    Text(aviso.mensaje, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (!conPermiso) {
                Text(
                    "Las notificaciones están desactivadas: actívalas en Ajustes para recibir estos avisos.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun OpcionMenu(
    icono: ImageVector,
    titulo: String,
    descripcion: String,
    onClick: () -> Unit
) {
    Tarjeta(onClick = onClick) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                shape = MaterialTheme.shapes.small
            ) {
                Icon(icono, contentDescription = null, modifier = Modifier.padding(8.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(titulo, style = MaterialTheme.typography.titleMedium)
                Text(descripcion, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            FlechaDetalle()
        }
    }
}
