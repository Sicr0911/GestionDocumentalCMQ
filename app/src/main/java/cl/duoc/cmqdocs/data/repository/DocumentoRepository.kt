package cl.duoc.cmqdocs.data.repository

import cl.duoc.cmqdocs.data.dao.DocumentoDao
import cl.duoc.cmqdocs.data.database.DocumentoEntity
import cl.duoc.cmqdocs.data.database.aEntity
import cl.duoc.cmqdocs.data.database.aModelo
import cl.duoc.cmqdocs.data.model.AccionAuditoria
import cl.duoc.cmqdocs.data.model.Documento
import cl.duoc.cmqdocs.data.model.EstadoDocumento
import cl.duoc.cmqdocs.data.model.Rol
import cl.duoc.cmqdocs.data.model.TipoDocumento
import cl.duoc.cmqdocs.data.model.Usuario
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.io.File
import java.time.LocalDate

/**
 * CRUD de documentos sobre Room/SQLite, con permisos y trazabilidad.
 * Flujo: ViewModel -> este Repository -> DocumentoDao -> Room -> SQLite.
 * Al cambiar la tabla, los Flow del DAO vuelven a emitir y Compose se actualiza solo.
 */
class DocumentoRepository(
    private val documentoDao: DocumentoDao,
    private val funcionarioRepository: FuncionarioRepository,
    private val authRepository: AuthRepository,
    private val auditoriaRepository: AuditoriaRepository
) {

    // ---------- Leer ----------

    fun observarDeFuncionario(funcionarioId: Int): Flow<List<Documento>> =
        documentoDao.observarDeFuncionario(funcionarioId).map { lista -> lista.map { it.aModelo() } }

    fun observarDocumento(id: Int): Flow<Documento?> =
        documentoDao.observarPorId(id).map { it?.aModelo() }

    /** Una jefatura solo ve los pendientes de su centro. */
    fun observarPendientes(): Flow<List<Documento>> {
        val usuario = authRepository.usuarioActual
        val centro = if (usuario?.rol == Rol.JEFATURA) usuario.centroSalud else null
        return documentoDao.observarPendientes(centro).map { lista -> lista.map { it.aModelo() } }
    }

    /** Verifica el permiso y deja registro de la consulta. */
    suspend fun abrirDocumento(id: Int): Result<Documento> {
        val usuario = authRepository.usuarioActual ?: return Result.failure(SinPermisoException())
        val documento = documentoDao.obtenerPorId(id)?.aModelo()
            ?: return Result.failure(Exception("Documento no encontrado"))
        val dueno = funcionarioRepository.buscar(documento.funcionarioId)
        if (dueno == null || !usuario.puedeVerExpediente(dueno)) {
            return denegar(usuario, "Documento #$id")
        }
        auditoriaRepository.registrar(usuario.nombre, AccionAuditoria.CONSULTA, "Documento \"${documento.titulo}\"")
        return Result.success(documento)
    }

    /** Trazabilidad de descargas: cada vez que se abre el archivo adjunto queda registrado. */
    suspend fun registrarApertura(documento: Documento) {
        val usuario = authRepository.usuarioActual ?: return
        auditoriaRepository.registrar(
            usuario.nombre,
            AccionAuditoria.APERTURA_ARCHIVO,
            "\"${documento.titulo}\" (${documento.nombreArchivo})"
        )
    }

    // ---------- Crear ----------

    suspend fun crearDocumento(
        funcionarioId: Int,
        titulo: String,
        tipo: TipoDocumento,
        nombreArchivo: String,
        fechaVencimiento: String?,
        rutaImagen: String?
    ): Result<Documento> {
        val usuario = authRepository.usuarioActual ?: return Result.failure(SinPermisoException())
        if (!usuario.puedeCargarEn(funcionarioId)) return denegar(usuario, "Carga en expediente #$funcionarioId")
        if (hayDuplicado(funcionarioId, tipo, titulo, excluirId = 0)) return Result.failure(errorDuplicado())

        val entidad = DocumentoEntity(
            funcionarioId = funcionarioId,
            titulo = titulo,
            tipo = tipo,
            estado = EstadoDocumento.PENDIENTE,
            nombreArchivo = nombreArchivo,
            fechaCarga = LocalDate.now().toString(),
            cargadoPor = usuario.nombre,
            fechaVencimiento = fechaVencimiento,
            observacion = null,
            rutaImagen = rutaImagen
        )
        val id = documentoDao.insertar(entidad).toInt()
        auditoriaRepository.registrar(usuario.nombre, AccionAuditoria.CARGA, "\"$titulo\" en expediente #$funcionarioId")
        return Result.success(entidad.copy(id = id).aModelo())
    }

    // ---------- Actualizar ----------

    /** Si el documento estaba rechazado, al corregirlo vuelve a quedar pendiente de revisión. */
    suspend fun editarDocumento(
        id: Int,
        titulo: String,
        tipo: TipoDocumento,
        nombreArchivo: String,
        fechaVencimiento: String?,
        rutaImagen: String?
    ): Result<Documento> {
        val usuario = authRepository.usuarioActual ?: return Result.failure(SinPermisoException())
        val actual = documentoDao.obtenerPorId(id)?.aModelo()
            ?: return Result.failure(Exception("Documento no encontrado"))
        if (!usuario.puedeGestionar(actual)) return denegar(usuario, "Edición de documento #$id")
        if (hayDuplicado(actual.funcionarioId, tipo, titulo, excluirId = id)) return Result.failure(errorDuplicado())

        val editado = actual.copy(
            titulo = titulo,
            tipo = tipo,
            nombreArchivo = nombreArchivo,
            fechaVencimiento = fechaVencimiento,
            rutaImagen = rutaImagen,
            estado = EstadoDocumento.PENDIENTE,
            observacion = null
        )
        documentoDao.actualizar(editado.aEntity())
        if (actual.rutaImagen != rutaImagen) descartarImagen(actual.rutaImagen)
        auditoriaRepository.registrar(usuario.nombre, AccionAuditoria.EDICION, "\"$titulo\"")
        return Result.success(editado)
    }

    suspend fun aprobar(id: Int): Result<Documento> =
        cambiarEstado(id, EstadoDocumento.APROBADO, null, AccionAuditoria.APROBACION)

    suspend fun rechazar(id: Int, motivo: String): Result<Documento> =
        cambiarEstado(id, EstadoDocumento.RECHAZADO, motivo, AccionAuditoria.RECHAZO)

    private suspend fun cambiarEstado(
        id: Int,
        estado: EstadoDocumento,
        observacion: String?,
        accion: AccionAuditoria
    ): Result<Documento> {
        val usuario = authRepository.usuarioActual ?: return Result.failure(SinPermisoException())
        val actual = documentoDao.obtenerPorId(id)?.aModelo()
            ?: return Result.failure(Exception("Documento no encontrado"))
        val dueno = funcionarioRepository.buscar(actual.funcionarioId)
        if (!usuario.rol.puedeValidar || dueno == null || !usuario.puedeVerExpediente(dueno)) {
            return denegar(usuario, "Validación de documento #$id")
        }
        if (actual.estado != EstadoDocumento.PENDIENTE) {
            return Result.failure(Exception("El documento ya fue revisado"))
        }
        val actualizado = actual.copy(estado = estado, observacion = observacion)
        documentoDao.actualizar(actualizado.aEntity())
        auditoriaRepository.registrar(usuario.nombre, accion, "\"${actual.titulo}\"")
        return Result.success(actualizado)
    }

    // ---------- Eliminar ----------

    suspend fun eliminar(id: Int): Result<Unit> {
        val usuario = authRepository.usuarioActual ?: return Result.failure(SinPermisoException())
        val actual = documentoDao.obtenerPorId(id)?.aModelo()
            ?: return Result.failure(Exception("Documento no encontrado"))
        if (!usuario.puedeGestionar(actual)) return denegar(usuario, "Eliminación de documento #$id")
        documentoDao.eliminar(actual.aEntity())
        descartarImagen(actual.rutaImagen)
        auditoriaRepository.registrar(usuario.nombre, AccionAuditoria.ELIMINACION, "\"${actual.titulo}\"")
        return Result.success(Unit)
    }

    /** Borra del almacenamiento privado una foto que ya no se usa. */
    fun descartarImagen(ruta: String?) {
        ruta?.let { File(it).delete() }
    }

    // ---------- Utilidades ----------

    private suspend fun hayDuplicado(funcionarioId: Int, tipo: TipoDocumento, titulo: String, excluirId: Int): Boolean =
        documentoDao.contarDuplicados(funcionarioId, tipo.name, titulo, excluirId) > 0

    private fun errorDuplicado() = Exception("Ya existe un documento igual en este expediente")

    private suspend fun <T> denegar(usuario: Usuario, recurso: String): Result<T> {
        auditoriaRepository.registrar(usuario.nombre, AccionAuditoria.ACCESO_DENEGADO, recurso)
        return Result.failure(SinPermisoException())
    }
}
