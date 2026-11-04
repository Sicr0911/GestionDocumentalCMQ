package cl.duoc.cmqdocs.data.repository

import cl.duoc.cmqdocs.data.dao.DocumentoDao
import cl.duoc.cmqdocs.data.database.aEntity
import cl.duoc.cmqdocs.data.database.aModelo
import cl.duoc.cmqdocs.data.model.Documento
import cl.duoc.cmqdocs.data.model.EstadoDocumento
import cl.duoc.cmqdocs.data.model.TipoDocumento
import cl.duoc.cmqdocs.data.network.ApiService
import cl.duoc.cmqdocs.data.network.CambioEstadoRequest
import cl.duoc.cmqdocs.data.network.NuevoDocumentoRequest

/**
 * Documentos del expediente.
 * - Consultas: red primero; sin conexión se muestran los metadatos guardados en Room.
 * - Cargar, aprobar y rechazar: SIEMPRE requieren red, porque deben quedar registradas
 *   en el servidor (trazabilidad). Si funcionan, se actualiza también la base local.
 */
class DocumentoRepository(
    private val api: ApiService,
    private val documentoDao: DocumentoDao,
    private val authRepository: AuthRepository
) {

    suspend fun obtenerDocumentosDeFuncionario(funcionarioId: Int): Result<Respuesta<List<Documento>>> =
        redOCache(
            desdeRed = { api.getDocumentosDeFuncionario(authRepository.encabezadoAutorizacion(), funcionarioId) },
            guardarEnCache = { lista -> documentoDao.reemplazarDeFuncionario(funcionarioId, lista.map { it.aEntity() }) },
            leerCache = {
                documentoDao.obtenerDeFuncionario(funcionarioId).takeIf { it.isNotEmpty() }?.map { it.aModelo() }
            }
        )

    suspend fun obtenerDocumento(id: Int): Result<Respuesta<Documento>> =
        redOCache(
            desdeRed = { api.getDocumento(authRepository.encabezadoAutorizacion(), id) },
            guardarEnCache = { documentoDao.guardar(it.aEntity()) },
            leerCache = { documentoDao.obtenerPorId(id)?.aModelo() }
        )

    suspend fun obtenerPendientes(): Result<Respuesta<List<Documento>>> =
        redOCache(
            desdeRed = { api.getPendientes(authRepository.encabezadoAutorizacion()) },
            guardarEnCache = { lista -> documentoDao.guardarTodos(lista.map { it.aEntity() }) },
            leerCache = { documentoDao.obtenerPendientes().takeIf { it.isNotEmpty() }?.map { it.aModelo() } }
        )

    suspend fun subirDocumento(
        funcionarioId: Int,
        titulo: String,
        tipo: TipoDocumento,
        nombreArchivo: String,
        fechaVencimiento: String?
    ): Result<Documento> = llamarApi {
        api.subirDocumento(
            authRepository.encabezadoAutorizacion(),
            NuevoDocumentoRequest(funcionarioId, titulo, tipo, nombreArchivo, fechaVencimiento)
        )
    }.onSuccess { documentoDao.guardar(it.aEntity()) }

    suspend fun aprobar(id: Int): Result<Documento> =
        cambiarEstado(id, CambioEstadoRequest(EstadoDocumento.APROBADO, null))

    suspend fun rechazar(id: Int, motivo: String): Result<Documento> =
        cambiarEstado(id, CambioEstadoRequest(EstadoDocumento.RECHAZADO, motivo))

    private suspend fun cambiarEstado(id: Int, cambio: CambioEstadoRequest): Result<Documento> =
        llamarApi { api.cambiarEstado(authRepository.encabezadoAutorizacion(), id, cambio) }
            .onSuccess { documentoDao.guardar(it.aEntity()) }
}
