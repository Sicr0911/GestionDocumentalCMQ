package cl.duoc.cmqdocs.ui

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import cl.duoc.cmqdocs.ui.screens.ScannerScreen
import cl.duoc.cmqdocs.ui.screens.auditoria.AuditoriaScreen
import cl.duoc.cmqdocs.ui.screens.cuenta.CuentaScreen
import cl.duoc.cmqdocs.ui.screens.documento.DocumentoDetalleScreen
import cl.duoc.cmqdocs.ui.screens.documento.SubirDocumentoScreen
import cl.duoc.cmqdocs.ui.screens.feriados.FeriadosScreen
import cl.duoc.cmqdocs.ui.screens.funcionarios.ExpedienteScreen
import cl.duoc.cmqdocs.ui.screens.funcionarios.FuncionariosScreen
import cl.duoc.cmqdocs.ui.screens.home.HomeScreen
import cl.duoc.cmqdocs.ui.screens.login.LoginScreen
import cl.duoc.cmqdocs.ui.screens.pendientes.PendientesScreen
import cl.duoc.cmqdocs.ui.screens.welcome.WelcomeScreen
import cl.duoc.cmqdocs.viewmodel.SesionViewModel
import cl.duoc.cmqdocs.viewmodel.SubirDocumentoViewModel
import kotlinx.serialization.Serializable

// ---------------- Rutas tipadas ----------------

@Serializable data object Welcome
@Serializable data object Login
@Serializable data object Home
@Serializable data object Funcionarios
@Serializable data class Expediente(val funcionarioId: Int)
/** recienCreado = true muestra la confirmación de guardado al abrir el detalle. */
@Serializable data class DocumentoDetalle(val documentoId: Int, val recienCreado: Boolean = false)
/** Un valor 0 significa "sin funcionario preseleccionado" o "documento nuevo". */
@Serializable data class SubirDocumento(val funcionarioId: Int = 0, val documentoId: Int = 0)
@Serializable data object Scanner
@Serializable data object Pendientes
@Serializable data object Auditoria
@Serializable data object Cuenta
@Serializable data object Feriados

// ---------------- Grafo de navegación ----------------

@Composable
fun AppNavigation(
    navController: NavHostController = rememberNavController(),
    sesionViewModel: SesionViewModel = viewModel()
) {
    val usuario by sesionViewModel.usuario.collectAsStateWithLifecycle()

    // Si la sesión se pierde (cierre de sesión o proceso reiniciado), se vuelve al login
    // y se limpia el historial para que "Atrás" no muestre datos protegidos.
    LaunchedEffect(usuario) {
        if (usuario == null) {
            val actual = navController.currentDestination
            val enZonaPublica = actual == null || actual.hasRoute<Welcome>() || actual.hasRoute<Login>()
            if (!enZonaPublica) {
                navController.navigate(Login) {
                    popUpTo(navController.graph.id) { inclusive = true }
                }
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = Welcome,
        // Transición entre pantallas: la nueva entra deslizándose y la anterior se desvanece.
        enterTransition = { fadeIn(tween(250)) + slideInHorizontally(tween(250)) { it / 10 } },
        exitTransition = { fadeOut(tween(200)) },
        popEnterTransition = { fadeIn(tween(250)) },
        popExitTransition = { fadeOut(tween(200)) + slideOutHorizontally(tween(200)) { it / 10 } }
    ) {

        composable<Welcome> {
            WelcomeScreen(onComenzar = { navController.navigate(Login) })
        }

        composable<Login> {
            LoginScreen(
                onIngresoExitoso = {
                    navController.navigate(Home) {
                        popUpTo(navController.graph.id) { inclusive = true }
                    }
                }
            )
        }

        composable<Home> {
            HomeScreen(
                usuario = usuario,
                onMiExpediente = { id -> navController.navigate(Expediente(id)) },
                onFuncionarios = { navController.navigate(Funcionarios) },
                onSubirDocumento = { navController.navigate(SubirDocumento()) },
                onPendientes = { navController.navigate(Pendientes) },
                onAuditoria = { navController.navigate(Auditoria) },
                onFeriados = { navController.navigate(Feriados) },
                onCuenta = { navController.navigate(Cuenta) }
            )
        }

        composable<Feriados> {
            FeriadosScreen(onVolver = { navController.popBackStack() })
        }

        composable<Funcionarios> {
            FuncionariosScreen(
                onVerExpediente = { id -> navController.navigate(Expediente(id)) },
                onVolver = { navController.popBackStack() }
            )
        }

        composable<Expediente> { entry ->
            val ruta: Expediente = entry.toRoute()
            ExpedienteScreen(
                funcionarioId = ruta.funcionarioId,
                onVerDocumento = { id -> navController.navigate(DocumentoDetalle(id)) },
                onCargarDocumento = { id -> navController.navigate(SubirDocumento(funcionarioId = id)) },
                onVolver = { navController.popBackStack() }
            )
        }

        composable<DocumentoDetalle> { entry ->
            val ruta: DocumentoDetalle = entry.toRoute()
            DocumentoDetalleScreen(
                documentoId = ruta.documentoId,
                recienCreado = ruta.recienCreado,
                onEditar = { id -> navController.navigate(SubirDocumento(documentoId = id)) },
                onVolver = { navController.popBackStack() }
            )
        }

        composable<SubirDocumento> { entry ->
            val ruta: SubirDocumento = entry.toRoute()
            // ViewModel ligado a este destino; ScannerScreen obtiene esta misma instancia.
            val subirViewModel: SubirDocumentoViewModel = viewModel(entry)
            SubirDocumentoScreen(
                viewModel = subirViewModel,
                funcionarioIdInicial = ruta.funcionarioId,
                documentoIdEditar = ruta.documentoId,
                onEscanear = { navController.navigate(Scanner) },
                onDocumentoGuardado = { id, esEdicion ->
                    if (esEdicion) {
                        // Vuelve al detalle, que observa Room y ya muestra los cambios.
                        navController.popBackStack()
                    } else {
                        navController.navigate(DocumentoDetalle(id, recienCreado = true)) {
                            popUpTo<SubirDocumento> { inclusive = true }
                        }
                    }
                },
                onVolver = { navController.popBackStack() }
            )
        }

        composable<Scanner> { entry ->
            // Estado compartido: el escáner entrega la captura al ViewModel del formulario.
            val entradaFormulario = remember(entry) { navController.getBackStackEntry<SubirDocumento>() }
            val subirViewModel: SubirDocumentoViewModel = viewModel(entradaFormulario)
            ScannerScreen(
                onUsarCaptura = { nombre, ruta ->
                    subirViewModel.onCapturaLista(nombre, ruta)
                    navController.popBackStack()
                },
                onVolver = { navController.popBackStack() }
            )
        }

        composable<Pendientes> {
            PendientesScreen(
                onVerDocumento = { id -> navController.navigate(DocumentoDetalle(id)) },
                onVolver = { navController.popBackStack() }
            )
        }

        composable<Auditoria> {
            AuditoriaScreen(onVolver = { navController.popBackStack() })
        }

        composable<Cuenta> {
            CuentaScreen(
                usuario = usuario,
                onCerrarSesion = sesionViewModel::cerrarSesion,
                onVolver = { navController.popBackStack() }
            )
        }
    }
}
