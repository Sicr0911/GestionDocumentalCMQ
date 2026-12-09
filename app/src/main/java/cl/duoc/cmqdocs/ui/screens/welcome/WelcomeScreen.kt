package cl.duoc.cmqdocs.ui.screens.welcome

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import cl.duoc.cmqdocs.R
import cl.duoc.cmqdocs.ui.components.AvisoDatosFicticios
import cl.duoc.cmqdocs.ui.components.BotonPrincipal
import cl.duoc.cmqdocs.ui.theme.Verde40

@Composable
fun WelcomeScreen(onComenzar: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize().padding(24.dp)) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Mismo símbolo y fondo que el ícono de la app.
            Surface(color = Verde40, shape = MaterialTheme.shapes.extraLarge) {
                Icon(
                    painterResource(R.drawable.ic_launcher_foreground),
                    contentDescription = null,
                    tint = Color.Unspecified,
                    modifier = Modifier.size(96.dp)
                )
            }
            Text(
                "Gestión documental de funcionarios",
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center
            )
            Text(
                "Corporación Municipal de Quilpué · Área Salud",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center
            )
            Text(
                "Consulta, carga y valida los documentos del expediente de cada funcionario desde un solo lugar, " +
                    "con acceso según tu perfil.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
        BotonPrincipal(texto = "Comenzar", onClick = onComenzar)
        AvisoDatosFicticios(Modifier.padding(top = 16.dp))
    }
}
