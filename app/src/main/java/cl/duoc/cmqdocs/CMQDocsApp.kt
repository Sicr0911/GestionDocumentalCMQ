package cl.duoc.cmqdocs

import android.app.Application
import cl.duoc.cmqdocs.data.repository.RepositoryProvider
import cl.duoc.cmqdocs.notificaciones.RevisionAvisosWorker
import cl.duoc.cmqdocs.ui.Notificador

/** Se ejecuta antes que cualquier pantalla: entrega el Context a la capa de datos (Room). */
class CMQDocsApp : Application() {
    override fun onCreate() {
        super.onCreate()
        RepositoryProvider.init(this)
        Notificador.crearCanal(this)
        // Revisa los avisos cada 12 horas, aunque la app esté cerrada.
        RevisionAvisosWorker.programar(this)
    }
}
