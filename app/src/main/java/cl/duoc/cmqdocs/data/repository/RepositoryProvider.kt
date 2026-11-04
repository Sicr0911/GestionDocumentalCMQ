package cl.duoc.cmqdocs.data.repository

import android.content.Context
import cl.duoc.cmqdocs.data.database.AppDatabase
import cl.duoc.cmqdocs.data.network.RetrofitClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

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

    val authRepository by lazy {
        AuthRepository(api) {
            withContext(Dispatchers.IO) { database.clearAllTables() }
        }
    }
    val funcionarioRepository by lazy { FuncionarioRepository(api, database.funcionarioDao(), authRepository) }
    val documentoRepository by lazy { DocumentoRepository(api, database.documentoDao(), authRepository) }
    val auditoriaRepository by lazy { AuditoriaRepository(api, authRepository) }
}
