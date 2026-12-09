package cl.duoc.cmqdocs.data.network

import cl.duoc.cmqdocs.data.model.Funcionario
import cl.duoc.cmqdocs.data.model.Usuario
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Endpoints del backend institucional: autenticación y datos de funcionarios.
 * Los documentos se guardan en Room; sincronizarlos con SharePoint es la siguiente etapa.
 * Las rutas protegidas reciben el token en el header Authorization ("Bearer <token>").
 */
interface ApiService {

    @POST("auth/login")
    suspend fun login(@Body body: LoginRequest): LoginResponse

    /** [motivo] opcional queda en la auditoría del servidor, por ejemplo el cierre por inactividad. */
    @POST("auth/logout")
    suspend fun logout(
        @Header("Authorization") token: String,
        @Query("motivo") motivo: String?
    ): Response<Unit>

    @GET("funcionarios")
    suspend fun getFuncionarios(@Header("Authorization") token: String): List<Funcionario>

    @GET("funcionarios/{id}")
    suspend fun getFuncionario(
        @Header("Authorization") token: String,
        @Path("id") id: Int
    ): Funcionario
}

data class LoginRequest(val correo: String, val clave: String)

data class LoginResponse(val token: String, val usuario: Usuario)

/** Error con código HTTP. Lo usa la API simulada; Retrofit real lanza HttpException. */
class ApiException(val codigo: Int, mensaje: String) : Exception(mensaje)
