package cl.duoc.cmqdocs.data.network

import cl.duoc.cmqdocs.data.model.Documento
import cl.duoc.cmqdocs.data.model.EstadoDocumento
import cl.duoc.cmqdocs.data.model.Funcionario
import cl.duoc.cmqdocs.data.model.RegistroAcceso
import cl.duoc.cmqdocs.data.model.TipoDocumento
import cl.duoc.cmqdocs.data.model.Usuario
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path

/**
 * Endpoints del backend. El backend es quien se conecta a SharePoint / Microsoft 365:
 * la app nunca guarda credenciales de esos sistemas.
 * Todas las rutas protegidas reciben el token en el header Authorization ("Bearer <token>").
 */
interface ApiService {

    @POST("auth/login")
    suspend fun login(@Body body: LoginRequest): LoginResponse

    @POST("auth/logout")
    suspend fun logout(@Header("Authorization") token: String): Response<Unit>

    @GET("funcionarios")
    suspend fun getFuncionarios(@Header("Authorization") token: String): List<Funcionario>

    @GET("funcionarios/{id}")
    suspend fun getFuncionario(
        @Header("Authorization") token: String,
        @Path("id") id: Int
    ): Funcionario

    @GET("funcionarios/{id}/documentos")
    suspend fun getDocumentosDeFuncionario(
        @Header("Authorization") token: String,
        @Path("id") funcionarioId: Int
    ): List<Documento>

    @GET("documentos/{id}")
    suspend fun getDocumento(
        @Header("Authorization") token: String,
        @Path("id") id: Int
    ): Documento

    @GET("documentos/pendientes")
    suspend fun getPendientes(@Header("Authorization") token: String): List<Documento>

    @POST("documentos")
    suspend fun subirDocumento(
        @Header("Authorization") token: String,
        @Body body: NuevoDocumentoRequest
    ): Documento

    @PATCH("documentos/{id}/estado")
    suspend fun cambiarEstado(
        @Header("Authorization") token: String,
        @Path("id") id: Int,
        @Body body: CambioEstadoRequest
    ): Documento

    @GET("auditoria")
    suspend fun getAuditoria(@Header("Authorization") token: String): List<RegistroAcceso>
}

// ---------- Cuerpos de petición y respuesta ----------

data class LoginRequest(val correo: String, val clave: String)

data class LoginResponse(val token: String, val usuario: Usuario)

data class NuevoDocumentoRequest(
    val funcionarioId: Int,
    val titulo: String,
    val tipo: TipoDocumento,
    val nombreArchivo: String,
    /** Formato ISO yyyy-MM-dd */
    val fechaVencimiento: String?
)

data class CambioEstadoRequest(
    val estado: EstadoDocumento,
    val observacion: String?
)

/** Error con código HTTP. Lo usa la API simulada; Retrofit real lanza HttpException. */
class ApiException(val codigo: Int, mensaje: String) : Exception(mensaje)
