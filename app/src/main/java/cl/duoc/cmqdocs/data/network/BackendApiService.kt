package cl.duoc.cmqdocs.data.network

import cl.duoc.cmqdocs.data.model.AccionAuditoria
import cl.duoc.cmqdocs.data.model.EstadoDocumento
import cl.duoc.cmqdocs.data.model.TipoDocumento
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Streaming

/**
 * Endpoints que solo existen en el backend Spring Boot (cmqdocs-backend): documentos con su archivo,
 * validación y auditoría. Con USE_FAKE_API = true no se crea y los documentos se manejan solo en Room.
 * Todas las rutas exigen el header Authorization ("Bearer <token>").
 */
interface BackendApiService {

    // ---------- Documentos ----------

    @GET("funcionarios/{id}/documentos")
    suspend fun getDocumentos(
        @Header("Authorization") token: String,
        @Path("id") funcionarioId: Int
    ): List<DocumentoRemoto>

    /** Pendientes de validación (jefatura: solo su centro). No cuenta como consulta de expediente. */
    @GET("documentos/pendientes")
    suspend fun getPendientes(@Header("Authorization") token: String): List<DocumentoRemoto>

    @GET("documentos/{id}")
    suspend fun getDocumento(
        @Header("Authorization") token: String,
        @Path("id") id: Int
    ): DocumentoRemoto

    /** Carga multipart: los campos de texto y el archivo (PDF, JPG o PNG, máximo 10 MB). */
    @Multipart
    @POST("funcionarios/{id}/documentos")
    suspend fun cargarDocumento(
        @Header("Authorization") token: String,
        @Path("id") funcionarioId: Int,
        @Part("titulo") titulo: RequestBody,
        @Part("tipo") tipo: RequestBody,
        @Part("fechaVencimiento") fechaVencimiento: RequestBody?,
        @Part archivo: MultipartBody.Part
    ): DocumentoRemoto

    /** Edita título, tipo y vencimiento. El documento vuelve a quedar pendiente. */
    @PUT("documentos/{id}")
    suspend fun editarDocumento(
        @Header("Authorization") token: String,
        @Path("id") id: Int,
        @Body cambios: EdicionDocumentoRequest
    ): DocumentoRemoto

    @Multipart
    @POST("documentos/{id}/archivo")
    suspend fun reemplazarArchivo(
        @Header("Authorization") token: String,
        @Path("id") id: Int,
        @Part archivo: MultipartBody.Part
    ): DocumentoRemoto

    /** @Streaming: el archivo se escribe en disco a medida que llega, sin cargarlo entero en memoria. */
    @Streaming
    @GET("documentos/{id}/archivo")
    suspend fun descargarArchivo(
        @Header("Authorization") token: String,
        @Path("id") id: Int
    ): ResponseBody

    /** Avisa que se abrió la copia ya descargada, para que quede en la auditoría del servidor. */
    @POST("documentos/{id}/apertura")
    suspend fun registrarApertura(
        @Header("Authorization") token: String,
        @Path("id") id: Int
    ): Response<Unit>

    @POST("documentos/{id}/aprobar")
    suspend fun aprobar(
        @Header("Authorization") token: String,
        @Path("id") id: Int
    ): DocumentoRemoto

    @POST("documentos/{id}/rechazar")
    suspend fun rechazar(
        @Header("Authorization") token: String,
        @Path("id") id: Int,
        @Body solicitud: RechazoRequest
    ): DocumentoRemoto

    @DELETE("documentos/{id}")
    suspend fun eliminar(
        @Header("Authorization") token: String,
        @Path("id") id: Int
    ): Response<Unit>

    // ---------- Auditoría (solo perfil TI) ----------

    /** [soloIncidentes] deja solo los intentos fallidos y los accesos denegados. */
    @GET("auditoria")
    suspend fun getAuditoria(
        @Header("Authorization") token: String,
        @Query("pagina") pagina: Int = 0,
        @Query("tamano") tamano: Int = 50,
        @Query("soloIncidentes") soloIncidentes: Boolean = false
    ): PaginaAuditoria
}

/** Documento tal como lo envía el backend. Los campos extra (funcionarioNombre, tamanoBytes) se ignoran. */
data class DocumentoRemoto(
    val id: Int,
    val funcionarioId: Int,
    val titulo: String,
    val tipo: TipoDocumento,
    val estado: EstadoDocumento,
    val nombreArchivo: String?,
    val fechaCarga: String,
    val cargadoPor: String?,
    val fechaVencimiento: String?,
    val observacion: String?,
    val tieneArchivo: Boolean
)

data class EdicionDocumentoRequest(val titulo: String, val tipo: TipoDocumento, val fechaVencimiento: String?)

data class RechazoRequest(val motivo: String)

data class PaginaAuditoria(
    val contenido: List<RegistroAuditoriaRemoto>,
    val pagina: Int = 0,
    val totalElementos: Long = 0,
    val totalPaginas: Int = 1
)

data class RegistroAuditoriaRemoto(
    val id: Long,
    val fechaHora: String,
    val usuario: String,
    val accion: AccionAuditoria,
    val detalle: String
)
