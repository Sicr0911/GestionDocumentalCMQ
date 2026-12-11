package cl.duoc.cmqdocs.notificaciones

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import cl.duoc.cmqdocs.data.database.AppDatabase
import cl.duoc.cmqdocs.data.database.aModelo
import cl.duoc.cmqdocs.data.repository.RepositoryProvider
import cl.duoc.cmqdocs.ui.Notificador
import cl.duoc.cmqdocs.viewmodel.Avisos
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.util.concurrent.TimeUnit

/**
 * Revisión en segundo plano (WorkManager): avisa por notificación aunque la app esté cerrada,
 * por ejemplo cuando un documento entra en el plazo de 30 días o vence.
 *
 * Trabaja solo con la copia guardada en Room: no llama al servidor, porque el token vive en memoria
 * y no se guarda en el teléfono. Lo nuevo del servidor llega la próxima vez que se abre la app.
 */
class RevisionAvisosWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        // Con la app abierta y sesión activa, el inicio ya notifica: no se duplica.
        if (RepositoryProvider.authRepository.usuarioActual != null) return Result.success()
        val preferencias = PreferenciasAvisos(applicationContext)
        val perfil = preferencias.leerPerfil() ?: return Result.success() // nadie ha iniciado sesión

        val dao = AppDatabase.obtener(applicationContext).documentoDao()
        val propios = perfil.funcionarioId
            ?.let { dao.observarDeFuncionario(it).first().map { doc -> doc.aModelo() } }
            .orEmpty()
        val pendientes = if (perfil.puedeValidar) dao.observarPendientes(perfil.centroJefatura).first().size else 0

        val nuevos = Avisos.sinNotificar(Avisos.calcular(propios, pendientes, LocalDate.now()), preferencias.notificados())
        if (nuevos.isNotEmpty() && Notificador.tienePermiso(applicationContext)) {
            Notificador.mostrar(applicationContext, nuevos)
            preferencias.marcarNotificados(nuevos.map { it.clave })
        }
        return Result.success()
    }

    companion object {
        private const val NOMBRE = "revision_avisos"

        /** Se programa al iniciar la app. KEEP: si ya estaba programada, no se reinicia el ciclo. */
        fun programar(context: Context) {
            val solicitud = PeriodicWorkRequestBuilder<RevisionAvisosWorker>(12, TimeUnit.HOURS).build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(NOMBRE, ExistingPeriodicWorkPolicy.KEEP, solicitud)
        }
    }
}
