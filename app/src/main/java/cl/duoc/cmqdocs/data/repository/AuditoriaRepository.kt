package cl.duoc.cmqdocs.data.repository

import cl.duoc.cmqdocs.data.dao.AuditoriaDao
import cl.duoc.cmqdocs.data.database.AuditoriaEntity
import cl.duoc.cmqdocs.data.database.aModelo
import cl.duoc.cmqdocs.data.model.AccionAuditoria
import cl.duoc.cmqdocs.data.model.RegistroAcceso
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** Trazabilidad: cada acción relevante queda guardada en SQLite. */
class AuditoriaRepository(private val auditoriaDao: AuditoriaDao) {

    private val formato = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")

    fun observarRegistros(): Flow<List<RegistroAcceso>> =
        auditoriaDao.observarTodos().map { lista -> lista.map { it.aModelo() } }

    suspend fun registrar(usuario: String, accion: AccionAuditoria, detalle: String) {
        auditoriaDao.insertar(
            AuditoriaEntity(
                fechaHora = LocalDateTime.now().format(formato),
                usuario = usuario,
                accion = accion,
                detalle = detalle
            )
        )
    }
}
