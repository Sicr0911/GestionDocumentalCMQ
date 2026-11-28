package cl.duoc.cmqdocs.data.repository

import android.content.Context
import cl.duoc.cmqdocs.data.database.AppDatabase
import cl.duoc.cmqdocs.data.network.RetrofitClient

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
    private val database by lazy { AppDatabase.obtener(appContext) }

    val auditoriaRepository by lazy { AuditoriaRepository(database.auditoriaDao()) }
    val authRepository by lazy { AuthRepository(api, auditoriaRepository) }
    val funcionarioRepository by lazy {
        FuncionarioRepository(api, database.funcionarioDao(), authRepository, auditoriaRepository)
    }
    val feriadoRepository by lazy { FeriadoRepository(RetrofitClient.feriadosApi) }
    val documentoRepository by lazy {
        DocumentoRepository(database.documentoDao(), funcionarioRepository, authRepository, auditoriaRepository)
    }
}
