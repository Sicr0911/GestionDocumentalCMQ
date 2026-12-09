package cl.duoc.cmqdocs.ui.screens.login

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.cmqdocs.ui.components.AvisoDatosFicticios
import cl.duoc.cmqdocs.ui.components.BotonPrincipal
import cl.duoc.cmqdocs.ui.components.CampoFormulario
import cl.duoc.cmqdocs.ui.components.MensajeAnimado
import cl.duoc.cmqdocs.ui.components.Tarjeta
import cl.duoc.cmqdocs.ui.components.TextoErrorAnimado
import cl.duoc.cmqdocs.ui.components.TituloSeccion
import cl.duoc.cmqdocs.viewmodel.LoginViewModel

@Composable
fun LoginScreen(
    onIngresoExitoso: () -> Unit,
    viewModel: LoginViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // Mostrar u ocultar la contraseña es estado puramente visual: puede quedarse en la UI.
    var verClave by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(state.ingresoExitoso) {
        if (state.ingresoExitoso) {
            viewModel.onIngresoConsumido()
            onIngresoExitoso()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            "CMQ Docs",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(top = 24.dp)
        )
        Text("Iniciar sesión", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Usa tu cuenta institucional. El acceso queda registrado.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 16.dp)
        )
        val porInactividad by viewModel.cierrePorInactividad.collectAsStateWithLifecycle()
        if (porInactividad) {
            MensajeAnimado(
                "Tu sesión se cerró tras 5 minutos sin uso, para proteger los datos. Ingresa nuevamente.",
                esError = true
            )
        }

        CampoFormulario(
            valor = state.correo,
            etiqueta = "Correo institucional",
            error = state.errorCorreo,
            onValorChange = viewModel::onCorreoChange,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next)
        )
        CampoFormulario(
            valor = state.clave,
            etiqueta = "Contraseña",
            error = state.errorClave,
            onValorChange = viewModel::onClaveChange,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            visualTransformation = if (verClave) VisualTransformation.None else PasswordVisualTransformation()
        )
        TextButton(onClick = { verClave = !verClave }, modifier = Modifier.align(Alignment.End)) {
            Text(if (verClave) "Ocultar contraseña" else "Mostrar contraseña")
        }

        TextoErrorAnimado(state.errorGeneral)

        BotonPrincipal(
            texto = "Ingresar",
            onClick = viewModel::ingresar,
            cargando = state.cargando
        )

        Tarjeta(modifier = Modifier.padding(top = 24.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                TituloSeccion("Cuentas de prueba (clave Demo1234)")
                listOf("funcionario", "administrativo", "jefatura", "rrhh", "ti").forEach {
                    Text("$it@demo.test", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        AvisoDatosFicticios(modifier = Modifier.padding(top = 8.dp))
    }
}
