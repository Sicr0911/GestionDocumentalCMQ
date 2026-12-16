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
import cl.duoc.cmqdocs.data.network.BackendApiService
import cl.duoc.cmqdocs.data.network.DocumentoRemoto
import cl.duoc.cmqdocs.data.network.EdicionDocumentoRequest
import cl.duoc.cmqdocs.data.network.RechazoRequest
import cl.duoc.cmqdocs.viewmodel.TiposArchivo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.time.LocalDate

/**
 * CRUD de documentos con permisos y trazabilidad. Funciona de dos formas:
 *
 * - Con backend ([backend] != null): cada acción se envía al servidor (Spring Boot) y lo que responde
 *   se guarda en Room. Flujo: ViewModel -> este Repository -> BackendApiService (Retrofit) -> API,
 *   y luego DocumentoDao -> Room. Sin conexión se muestran los documentos ya guardados.
 * - Sin backend (USE_FAKE_API = true): todo ocurre solo en Room/SQLite, como en la versión anterior.
 *
 * Las pantallas siempre leen desde Room con Flow: al cambiar la tabla, Compose se actualiza solo.
 */
class DocumentoRepository(
    private val documentoDao: DocumentoDao,
    private val funcionarioRepository: FuncionarioRepository,
    private val authRepository: AuthRepository,
    private val auditoriaRepository: AuditoriaRepository,
    private val backend: BackendApiService? = null,
    /** Carpeta privada donde se guardan los archivos descargados del servidor. */
    private val carpetaArchivos: File? = null
) {

    private val conBackend: Boolean get() = backend != null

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

    // ---------- Sincronizar con el backend ----------

    /**
     * Actualiza desde la red lo que el usuario ve en el inicio y en la bandeja de pendientes:
     * - los funcionarios visibles (los pendientes se cruzan con esa tabla);
     * - con backend, su propio expediente (para sus avisos) y los pendientes que puede validar.
     * No recorre todos los expedientes: en el servidor cada uno cuenta como una consulta auditada.
     * Si falla (por ejemplo sin conexión) Room queda como estaba.
     */
    suspend fun sincronizar(): Result<Unit> {
        val usuario = authRepository.usuarioActual ?: return Result.failure(SinPermisoException())
        if (usuario.rol.puedeVerFuncionarios) funcionarioRepository.actualizarDesdeRed()
        val api = backend ?: return Result.success(Unit)
        usuario.funcionarioId?.let { propio ->
            actualizarDeFuncionario(propio).onFailure { return Result.failure(it) }
        }
        if (usuario.rol.puedeValidar) {
            // El token se pide dentro de llamarApi: si la sesión venció recién, es un error y no una caída.
            val pendientes = llamarApi { api.getPendientes(authRepository.encabezadoAutorizacion()) }
                .getOrElse { return Result.failure(it) }
            documentoDao.reemplazarPendientes(aEntidades(pendientes))
        }
        return Result.success(Unit)
    }

    /** Actualiza desde el servidor el expediente de un funcionario (el servidor registra la consulta). */
    suspend fun actualizarDeFuncionario(funcionarioId: Int): Result<Unit> {
        val api = backend ?: return Result.success(Unit)
        val token = runCatching { authRepository.encabezadoAutorizacion() }
            .getOrElse { return Result.failure(it) }
        return llamarApi { api.getDocumentos(token, funcionarioId) }.map { remotos ->
            documentoDao.reemplazarDeFuncionario(funcionarioId, aEntidades(remotos))
        }
    }

    /** Convierte lo recibido conservando las rutas de los archivos ya guardados en el teléfono. */
    private suspend fun aEntidades(remotos: List<DocumentoRemoto>): List<DocumentoEntity> {
        val locales = documentoDao.obtenerPorIds(remotos.map { it.id }).associateBy { it.id }
        return remotos.map { it.aEntity(locales[it.id]) }
    }

    /** Verifica el permiso y deja registro de la consulta. */
    suspend fun abrirDocumento(id: Int): Result<Documento> {
        val usuario = authRepository.usuarioActual ?: return Result.failure(SinPermisoException())
        if (backend != null) {
            val red = llamarApi { backend.getDocumento(authRepository.encabezadoAutorizacion(), id) }
            val remoto = red.getOrNull()
            if (remoto != null) {
                val guardado = guardarRemoto(remoto)
                auditoriaRepository.registrar(usuario.nombre, AccionAuditoria.CONSULTA, "Documento \"${guardado.titulo}\"")
                return Result.success(descargarSiFalta(remoto, guardado))
            }
            val error = red.exceptionOrNull()
            if (error is SinPermisoException) return denegar(usuario, "Documento #$id")
            // Sin conexión se sigue con la copia local; cualquier otro error se informa.
            if (error !is SinConexionException) return Result.failure(error ?: Exception("Documento no encontrado"))
        }
        val documento = documentoDao.obtenerPorId(id)?.aModelo()
            ?: return Result.failure(Exception("Documento no encontrado"))
        val dueno = funcionarioRepository.buscar(documento.funcionarioId)
        if (dueno == null || !usuario.puedeVerExpediente(dueno)) {
            return denegar(usuario, "Documento #$id")
        }
        auditoriaRepository.registrar(usuario.nombre, AccionAuditoria.CONSULTA, "Documento \"${documento.titulo}\"")
        return Result.success(documento)
    }

    /**
     * Trazabilidad de descargas: cada vez que se abre el archivo adjunto queda registrado, también en el
     * servidor. Sin conexión queda solo en la auditoría de este teléfono.
     */
    suspend fun registrarApertura(documento: Documento) {
        val usuario = authRepository.usuarioActual ?: return
        auditoriaRepository.registrar(
            usuario.nombre,
            AccionAuditoria.APERTURA_ARCHIVO,
            "\"${documento.titulo}\" (${documento.nombreArchivo})"
        )
        backend?.let { api ->
            llamarApi { api.registrarApertura(authRepository.encabezadoAutorizacion(), documento.id) }
        }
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

        if (backend != null) {
            // El servidor valida el duplicado, el formato real del archivo y el tamaño.
            val archivo = archivoLocal(rutaImagen) ?: return Result.failure(errorSinArchivo())
            return llamarApi {
                backend.cargarDocumento(
                    token = authRepository.encabezadoAutorizacion(),
                    funcionarioId = funcionarioId,
                    titulo = texto(titulo),
                    tipo = texto(tipo.name),
                    fechaVencimiento = fechaVencimiento?.let(::texto),
                    archivo = parteArchivo(archivo, nombreArchivo)
                )
            }.map { remoto ->
                val guardado = guardarRemoto(remoto, rutaImagen)
                auditoriaRepository.registrar(usuario.nombre, AccionAuditoria.CARGA, "\"$titulo\" en expediente #$funcionarioId")
                guardado
            }.recoverCatching { e -> throw siNoHayRed(e, "cargar") }
        }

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

        if (backend != null) {
            val archivoNuevo = if (rutaImagen != actual.rutaImagen) {
                archivoLocal(rutaImagen) ?: return Result.failure(errorSinArchivo())
            } else {
                null
            }
            return llamarApi {
                val token = authRepository.encabezadoAutorizacion()
                val editado = backend.editarDocumento(token, id, EdicionDocumentoRequest(titulo, tipo, fechaVencimiento))
                // Si se cambió el adjunto, se envía también el archivo nuevo.
                archivoNuevo?.let { backend.reemplazarArchivo(token, id, parteArchivo(it, nombreArchivo)) } ?: editado
            }.map { remoto ->
                val guardado = guardarRemoto(remoto, rutaImagen)
                if (actual.rutaImagen != rutaImagen) descartarImagen(actual.rutaImagen)
                auditoriaRepository.registrar(usuario.nombre, AccionAuditoria.EDICION, "\"$titulo\"")
                guardado
            }.recoverCatching { e -> throw siNoHayRed(e, "editar") }
        }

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

        if (backend != null) {
            return llamarApi {
                val token = authRepository.encabezadoAutorizacion()
                if (estado == EstadoDocumento.APROBADO) {
                    backend.aprobar(token, id)
                } else {
                    backend.rechazar(token, id, RechazoRequest(observacion.orEmpty()))
                }
            }.map { remoto ->
                auditoriaRepository.registrar(usuario.nombre, accion, "\"${actual.titulo}\"")
                guardarRemoto(remoto)
            }.recoverCatching { e -> throw siNoHayRed(e, "validar") }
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
        if (backend != null) {
            val respuesta = llamarApi { backend.eliminar(authRepository.encabezadoAutorizacion(), id) }
            respuesta.exceptionOrNull()?.let { return Result.failure(siNoHayRed(it, "eliminar")) }
        }
        documentoDao.eliminar(actual.aEntity())
        descartarImagen(actual.rutaImagen)
        auditoriaRepository.registrar(usuario.nombre, AccionAuditoria.ELIMINACION, "\"${actual.titulo}\"")
        return Result.success(Unit)
    }

    /** Borra del almacenamiento privado una foto que ya no se usa. */
    fun descartarImagen(ruta: String?) {
        ruta?.let { File(it).delete() }
    }

    // ---------- Utilidades del backend ----------

    /** Guarda en Room lo que respondió el servidor. Conserva la copia local del archivo si sigue siendo el mismo. */
    private suspend fun guardarRemoto(remoto: DocumentoRemoto, rutaNueva: String? = null): Documento {
        val local = documentoDao.obtenerPorId(remoto.id)
        val entidad = remoto.aEntity(local, rutaNueva)
        documentoDao.guardar(entidad)
        return entidad.aModelo()
    }

    /** Si el servidor tiene el archivo y no está en el teléfono, lo descarga para poder abrirlo. */
    private suspend fun descargarSiFalta(remoto: DocumentoRemoto, documento: Documento): Documento {
        val api = backend ?: return documento
        val carpeta = carpetaArchivos ?: return documento
        if (!remoto.tieneArchivo || archivoLocal(documento.rutaImagen) != null) return documento
        val destino = File(carpeta, "documento_${remoto.id}.${TiposArchivo.extension(documento.nombreArchivo)}")
        val descargado = llamarApi {
            val cuerpo = api.descargarArchivo(authRepository.encabezadoAutorizacion(), remoto.id)
            withContext(Dispatchers.IO) {
                carpeta.mkdirs()
                cuerpo.byteStream().use { entrada -> destino.outputStream().use { entrada.copyTo(it) } }
            }
        }
        if (descargado.isFailure) {
            destino.delete()
            return documento // el detalle se muestra igual, solo sin el archivo
        }
        val conArchivo = documento.copy(rutaImagen = destino.absolutePath)
        documentoDao.guardar(conArchivo.aEntity())
        return conArchivo
    }

    private fun archivoLocal(ruta: String?): File? = ruta?.let(::File)?.takeIf { it.isFile }

    private fun texto(valor: String) = valor.toRequestBody("text/plain; charset=utf-8".toMediaType())

    private fun parteArchivo(archivo: File, nombre: String): MultipartBody.Part =
        MultipartBody.Part.createFormData(
            "archivo",
            nombre,
            archivo.asRequestBody(TiposArchivo.mimeDe(nombre).toMediaType())
        )

    /** Sin conexión no se puede guardar en el servidor: se explica en vez de guardar solo en el teléfono. */
    private fun siNoHayRed(error: Throwable, accion: String): Throwable =
        if (error is SinConexionException) {
            Exception("Sin conexión con el servidor. No se pudo $accion el documento; intenta nuevamente.")
        } else {
            error
        }

    private fun errorSinArchivo() = Exception("No se encontró el archivo adjunto. Vuelve a adjuntarlo.")

    // ---------- Utilidades ----------

    private suspend fun hayDuplicado(funcionarioId: Int, tipo: TipoDocumento, titulo: String, excluirId: Int): Boolean =
        documentoDao.contarDuplicados(funcionarioId, tipo.name, titulo, excluirId) > 0

    private fun errorDuplicado() = Exception("Ya existe un documento igual en este expediente")

    private suspend fun <T> denegar(usuario: Usuario, recurso: String): Result<T> {
        auditoriaRepository.registrar(usuario.nombre, AccionAuditoria.ACCESO_DENEGADO, recurso)
        return Result.failure(SinPermisoException())
    }
}

/**
 * Convierte la respuesta del servidor en una fila de Room. La ruta del archivo en el teléfono no la
 * conoce el servidor: se usa [rutaNueva] o se conserva la de la copia [local] si el archivo es el mismo.
 */
internal fun DocumentoRemoto.aEntity(local: DocumentoEntity?, rutaNueva: String? = null): DocumentoEntity {
    val nombre = nombreArchivo ?: "archivo"
    val ruta = rutaNueva ?: local?.rutaImagen?.takeIf { local.nombreArchivo == nombre }
    return DocumentoEntity(
        id = id,
        funcionarioId = funcionarioId,
        titulo = titulo,
        tipo = tipo,
        estado = estado,
        nombreArchivo = nombre,
        fechaCarga = fechaCarga,
        cargadoPor = cargadoPor.orEmpty(),
        fechaVencimiento = fechaVencimiento,
        observacion = observacion,
        rutaImagen = ruta
    )
}
