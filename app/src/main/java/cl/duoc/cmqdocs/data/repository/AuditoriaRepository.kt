package cl.duoc.cmqdocs.data.repository

import cl.duoc.cmqdocs.data.dao.AuditoriaDao
import cl.duoc.cmqdocs.data.database.AuditoriaEntity
import cl.duoc.cmqdocs.data.database.aModelo
import cl.duoc.cmqdocs.data.model.AccionAuditoria
import cl.duoc.cmqdocs.data.model.RegistroAcceso
import cl.duoc.cmqdocs.data.network.BackendApiService
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** Página del registro del servidor: los registros, si quedan más y el total que hay en el servidor. */
data class PaginaRegistros(val registros: List<RegistroAcceso>, val hayMas: Boolean, val total: Long)

/**
 * Trazabilidad: cada acción relevante queda guardada en SQLite (registro de este teléfono).
 * Con backend, el perfil TI consulta además el registro del servidor, que reúne todos los dispositivos.
 */
class AuditoriaRepository(
    private val auditoriaDao: AuditoriaDao,
    private val backend: BackendApiService? = null,
    /** Entrega el header Authorization de la sesión activa (lo aporta AuthRepository). */
    private val encabezado: () -> String = { "" }
) {

    private val formato = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")

    /** true si existe un registro en el servidor que consultar. */
    val hayServidor: Boolean get() = backend != null

    fun observarRegistros(): Flow<List<RegistroAcceso>> =
        auditoriaDao.observarTodos().map { lista -> lista.map { it.aModelo() } }

    /**
     * Una página del registro del servidor, del más reciente al más antiguo.
     * Se pide de a [TAMANO_PAGINA] para no descargar miles de registros de una vez.
     * [soloIncidentes]: el filtro lo aplica el servidor, así el total considera todo el registro.
     */
    suspend fun obtenerDelServidor(pagina: Int = 0, soloIncidentes: Boolean = false): Result<PaginaRegistros> {
        val api = backend ?: return Result.failure(IllegalStateException("Sin backend"))
        return llamarApi { api.getAuditoria(encabezado(), pagina, TAMANO_PAGINA, soloIncidentes) }.map { respuesta ->
            PaginaRegistros(
                registros = respuesta.contenido.map {
                    RegistroAcceso(it.id.toInt(), it.fechaHora, it.usuario, it.accion, it.detalle)
                },
                hayMas = pagina + 1 < respuesta.totalPaginas,
                total = respuesta.totalElementos
            )
        }
    }

    companion object {
        const val TAMANO_PAGINA = 50
    }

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
