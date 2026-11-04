package cl.duoc.cmqdocs.ui.screens.cuenta

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cl.duoc.cmqdocs.data.model.Usuario
import cl.duoc.cmqdocs.ui.components.BarraSuperior
import cl.duoc.cmqdocs.ui.components.PantallaCarga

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
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(usuario.nombre, style = MaterialTheme.typography.titleLarge)
                    Text(usuario.correo)
                    Text("Perfil: ${rol.etiqueta}")
                    usuario.centroSalud?.let { Text("Centro: $it") }
                }
            }
            Text("Lo que tu perfil puede hacer", style = MaterialTheme.typography.titleMedium)
            Permiso("Ver tu propio expediente", usuario.funcionarioId != null)
            Permiso("Ver expedientes de otros funcionarios", rol.puedeVerFuncionarios)
            Permiso("Cargar documentos", rol.puedeCargar)
            Permiso("Aprobar o rechazar documentos", rol.puedeValidar)
            Permiso("Revisar auditoría de accesos", rol.puedeVerAuditoria)

            OutlinedButton(
                onClick = { confirmar = true },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Cerrar sesión") }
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
    Text("${if (permitido) "Sí" else "No"} · $texto", style = MaterialTheme.typography.bodyMedium)
}
