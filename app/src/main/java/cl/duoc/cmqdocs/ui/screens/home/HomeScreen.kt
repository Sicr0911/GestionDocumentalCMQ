package cl.duoc.cmqdocs.ui.screens.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import cl.duoc.cmqdocs.data.model.Usuario
import cl.duoc.cmqdocs.ui.components.AvisoDatosFicticios
import cl.duoc.cmqdocs.ui.components.BarraSuperior
import cl.duoc.cmqdocs.ui.components.PantallaCarga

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
    onCuenta: () -> Unit
) {
    Scaffold(topBar = { BarraSuperior("CMQ Docs") }) { padding ->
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
            Text("Hola, ${usuario.nombre}", style = MaterialTheme.typography.headlineSmall)
            Text("Perfil: ${rol.etiqueta}", style = MaterialTheme.typography.bodyMedium)
            AvisoDatosFicticios()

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
                OpcionMenu(Icons.Filled.Warning, "Auditoría de accesos", "Trazabilidad e intentos de acceso sospechosos", onAuditoria)
            }
            OpcionMenu(Icons.Filled.DateRange, "Feriados y plazos", "Feriados de Chile y cálculo de días hábiles", onFeriados)
            OpcionMenu(Icons.Filled.AccountCircle, "Mi cuenta", "Datos de tu perfil y cierre de sesión", onCuenta)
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
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(icono, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column(modifier = Modifier.weight(1f)) {
                Text(titulo, style = MaterialTheme.typography.titleMedium)
                Text(descripcion, style = MaterialTheme.typography.bodySmall)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
        }
    }
}
