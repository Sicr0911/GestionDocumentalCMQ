package cl.duoc.cmqdocs.ui.screens.cuenta

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cl.duoc.cmqdocs.data.model.Usuario
import cl.duoc.cmqdocs.ui.components.BarraSuperior
import cl.duoc.cmqdocs.ui.components.BotonSecundario
import cl.duoc.cmqdocs.ui.components.FilaDato
import cl.duoc.cmqdocs.ui.components.Iniciales
import cl.duoc.cmqdocs.ui.components.PantallaCarga
import cl.duoc.cmqdocs.ui.components.Tarjeta
import cl.duoc.cmqdocs.ui.components.TituloSeccion

@Composable
fun CuentaScreen(
    usuario: Usuario?,
    onCerrarSesion: () -> Unit,
    onVolver: () -> Unit
) {
    var confirmar by rememberSaveable { mutableStateOf(false) }

    Scaffold(topBar = { BarraSuperior("Mi cuenta", onVolver) }) { padding ->
        if (usuario == null) {
            PantallaCarga(Modifier.padding(padding))
            return@Scaffold
        }
        val rol = usuario.rol
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Tarjeta {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Iniciales(usuario.nombre)
                        Text(usuario.nombre, style = MaterialTheme.typography.titleLarge)
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    FilaDato("Correo", usuario.correo)
                    FilaDato("Perfil", rol.etiqueta)
                    usuario.centroSalud?.let { FilaDato("Centro", it) }
                }
            }
            TituloSeccion("Permisos de tu perfil", Modifier.padding(top = 8.dp))
            Tarjeta {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Permiso("Ver tu propio expediente", usuario.funcionarioId != null)
                    Permiso("Ver expedientes de otros funcionarios", rol.puedeVerFuncionarios)
                    Permiso("Cargar documentos", rol.puedeCargar)
                    Permiso("Aprobar o rechazar documentos", rol.puedeValidar)
                    Permiso("Revisar auditoría de accesos", rol.puedeVerAuditoria)
                }
            }
            BotonSecundario("Cerrar sesión", onClick = { confirmar = true }, peligro = true)
        }
    }

    if (confirmar) {
        AlertDialog(
            onDismissRequest = { confirmar = false },
            title = { Text("¿Cerrar sesión?") },
            text = { Text("Tendrás que ingresar tu correo y contraseña nuevamente.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmar = false
                    onCerrarSesion()
                }) { Text("Cerrar sesión") }
            },
            dismissButton = { TextButton(onClick = { confirmar = false }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun Permiso(texto: String, permitido: Boolean) {
    // Se indica con texto ("Sí"/"No"), no solo con color.
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(texto, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(
            if (permitido) "Sí" else "No",
            style = MaterialTheme.typography.labelLarge,
            color = if (permitido) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
