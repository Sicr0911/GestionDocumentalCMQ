package cl.duoc.cmqdocs.data.repository

import android.content.Context
import cl.duoc.cmqdocs.data.database.AppDatabase
import cl.duoc.cmqdocs.data.network.RetrofitClient
import java.io.File

/**
 * Crea una sola instancia de cada repositorio para toda la app.
 * Así todos los ViewModel comparten la misma sesión y la misma base local.
 * Se inicializa una vez en CMQDocsApp.onCreate().
 */
object RepositoryProvider {

    private lateinit var appContext: Context

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    private val api by lazy { RetrofitClient.crear(appContext) }
    /** null con la API simulada (USE_FAKE_API = true): documentos y auditoría quedan solo en Room. */
    private val backend by lazy { RetrofitClient.crearBackend() }
    private val database by lazy { AppDatabase.obtener(appContext) }

    val auditoriaRepository: AuditoriaRepository by lazy {
        AuditoriaRepository(database.auditoriaDao(), backend) { authRepository.encabezadoAutorizacion() }
    }
    val authRepository: AuthRepository by lazy { AuthRepository(api, auditoriaRepository) }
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
            File(appContext.filesDir, "archivos")
        )
    }
}
