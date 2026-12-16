package cl.duoc.cmqdocs.data.repository

import android.content.Context
import cl.duoc.cmqdocs.data.database.AppDatabase
import cl.duoc.cmqdocs.data.network.RetrofitClient
import cl.duoc.cmqdocs.notificaciones.PreferenciasAvisos
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Crea una sola instancia de cada repositorio para toda la app.
 * Así todos los ViewModel comparten la misma sesión y la misma base local.
 * Se inicializa una vez en CMQDocsApp.onCreate().
 */
object RepositoryProvider {

    private lateinit var appContext: Context

    /** Para tareas que no dependen de una pantalla abierta. */
    private val alcance = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    fun init(context: Context) {
        appContext = context.applicationContext
        // Si el servidor ya no acepta el token, la app vuelve al login (AppNavigation observa la sesión).
        RetrofitClient.alRechazarToken = { encabezado ->
            alcance.launch { authRepository.cerrarPorRechazo(encabezado) }
        }
    }

    private val api by lazy { RetrofitClient.crear(appContext) }
    /** null con la API simulada (USE_FAKE_API = true): documentos y auditoría quedan solo en Room. */
    private val backend by lazy { RetrofitClient.crearBackend() }
    private val database by lazy { AppDatabase.obtener(appContext) }

    /** Carpetas privadas con los adjuntos y las fotos de la cámara. */
    private val carpetaArchivos by lazy { File(appContext.filesDir, "archivos") }
    private val carpetaCapturas by lazy { File(appContext.filesDir, "capturas") }

    /** Perfil mínimo y avisos ya notificados, para la revisión en segundo plano (RevisionAvisosWorker). */
    val preferenciasAvisos: PreferenciasAvisos by lazy { PreferenciasAvisos(appContext) }

    val auditoriaRepository: AuditoriaRepository by lazy {
        AuditoriaRepository(database.auditoriaDao(), backend) { authRepository.encabezadoAutorizacion() }
    }
    val authRepository: AuthRepository by lazy {
        AuthRepository(
            api,
            auditoriaRepository,
            alIniciarSesion = { preferenciasAvisos.guardarPerfil(it) }
        ) {
            // Al cerrar sesión se olvidan el perfil de avisos y las notificaciones ya enviadas.
            preferenciasAvisos.borrar()
            if (backend != null) limpiarCopiaLocal()
        }
    }
    val funcionarioRepository by lazy {
        FuncionarioRepository(api, database.funcionarioDao(), authRepository, auditoriaRepository)
    }
    val feriadoRepository by lazy { FeriadoRepository(RetrofitClient.feriadosApi) }
    val documentoRepository by lazy {
        DocumentoRepository(
            database.documentoDao(),
            funcionarioRepository,
            authRepository,
            auditoriaRepository,
            backend,
            carpetaArchivos
        )
    }

    /**
     * Con backend, Room y los archivos son solo una copia de lo que hay en el servidor: al cerrar sesión
     * se borran para que el siguiente usuario del teléfono no vea datos personales ajenos.
     * La auditoría local NO se borra (un registro de auditoría nunca se elimina).
     * Sin backend no se llama: ahí Room es el almacenamiento principal.
     */
    private suspend fun limpiarCopiaLocal() {
        database.documentoDao().eliminarTodos()
        database.funcionarioDao().eliminarTodos()
        withContext(Dispatchers.IO) {
            listOf(carpetaArchivos, carpetaCapturas).forEach { carpeta -> carpeta.listFiles()?.forEach { it.delete() } }
        }
    }
}
