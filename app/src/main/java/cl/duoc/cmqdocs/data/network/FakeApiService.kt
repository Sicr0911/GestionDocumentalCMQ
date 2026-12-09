package cl.duoc.cmqdocs.data.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import cl.duoc.cmqdocs.data.model.Funcionario
import cl.duoc.cmqdocs.data.model.Rol
import cl.duoc.cmqdocs.data.model.TipoContrato
import cl.duoc.cmqdocs.data.model.Usuario
import kotlinx.coroutines.delay
import retrofit2.Response
import java.io.IOException
import java.util.UUID

/**
 * Backend simulado en memoria para el MVP. TODOS LOS DATOS SON FICTICIOS.
 * Imita lo que haría el servidor real: valida credenciales y token, y aplica permisos por perfil.
 * Revisa la conexión real del teléfono: con modo avión responde como un servidor inalcanzable,
 * lo que permite probar el uso de la base local sin conexión.
 */
class FakeApiService(private val context: Context) : ApiService {

    private data class Cuenta(val usuario: Usuario, val clave: String)

    // Contraseña de demostración para todas las cuentas ficticias: Demo1234
    private val cuentas = listOf(
        Cuenta(Usuario(1, "Ana Pérez (ficticio)", "funcionario@demo.test", Rol.FUNCIONARIO, 1, "CESFAM Norte (ficticio)"), "Demo1234"),
        Cuenta(Usuario(2, "Bruno Soto (ficticio)", "administrativo@demo.test", Rol.ADMINISTRATIVO, null, null), "Demo1234"),
        Cuenta(Usuario(3, "Carla Díaz (ficticio)", "jefatura@demo.test", Rol.JEFATURA, null, "CESFAM Norte (ficticio)"), "Demo1234"),
        Cuenta(Usuario(4, "Diego Rojas (ficticio)", "rrhh@demo.test", Rol.RRHH, null, null), "Demo1234"),
        Cuenta(Usuario(5, "Elena Muñoz (ficticio)", "ti@demo.test", Rol.ADMIN_TI, null, null), "Demo1234")
    )

    private val funcionarios = listOf(
        Funcionario(1, "11.111.111-1", "Ana Pérez (ficticio)", "Enfermera clínica", "Enfermería", "CESFAM Norte (ficticio)", TipoContrato.PLANTA, "2019-03-01", true),
        Funcionario(2, "22.222.222-2", "Luis Vega (ficticio)", "Médico general", "Medicina", "CESFAM Norte (ficticio)", TipoContrato.PLAZO_FIJO, "2022-07-15", true),
        Funcionario(3, "33.333.333-3", "María Torres (ficticio)", "TENS", "Técnico en enfermería", "CECOSF Sur (ficticio)", TipoContrato.PLANTA, "2017-01-10", true),
        Funcionario(4, "44.444.444-4", "Pedro Lagos (ficticio)", "Kinesiólogo", "Kinesiología", "CECOSF Sur (ficticio)", TipoContrato.HONORARIOS, "2024-04-02", true),
        Funcionario(5, "55.555.555-5", "Sofía Reyes (ficticio)", "Administrativa SOME", "Administración", "CESFAM Norte (ficticio)", TipoContrato.PLAZO_FIJO, "2021-09-20", false)
    )

    private val tokens = mutableMapOf<String, Usuario>()
    private val intentosFallidos = mutableMapOf<String, Int>()

    override suspend fun login(body: LoginRequest): LoginResponse {
        simularRed()
        val intentos = intentosFallidos[body.correo] ?: 0
        if (intentos >= MAX_INTENTOS) {
            throw ApiException(423, "Cuenta bloqueada temporalmente por intentos fallidos. Contacta a TI.")
        }
        val cuenta = cuentas.firstOrNull { it.usuario.correo == body.correo && it.clave == body.clave }
        if (cuenta == null) {
            intentosFallidos[body.correo] = intentos + 1
            // Mensaje genérico: no revela si el correo existe.
            throw ApiException(401, "Correo o contraseña incorrectos")
        }
        intentosFallidos.remove(body.correo)
        val token = UUID.randomUUID().toString()
        tokens[token] = cuenta.usuario
        return LoginResponse(token, cuenta.usuario)
    }

    override suspend fun logout(token: String, motivo: String?): Response<Unit> {
        tokens.remove(token.removePrefix("Bearer "))
        return Response.success(Unit)
    }

    override suspend fun getFuncionarios(token: String): List<Funcionario> {
        simularRed()
        val usuario = usuarioDe(token)
        if (!usuario.rol.puedeVerFuncionarios) throw ApiException(403, MENSAJE_SIN_PERMISO)
        return funcionarios.filter { usuario.puedeVerExpediente(it) }
    }

    override suspend fun getFuncionario(token: String, id: Int): Funcionario {
        simularRed()
        val usuario = usuarioDe(token)
        val funcionario = funcionarios.firstOrNull { it.id == id }
            ?: throw ApiException(404, "Funcionario no encontrado")
        if (!usuario.puedeVerExpediente(funcionario)) throw ApiException(403, MENSAJE_SIN_PERMISO)
        return funcionario
    }

    private suspend fun simularRed() {
        delay(400)
        if (!hayConexion()) throw IOException("Sin conexión")
    }

    private fun hayConexion(): Boolean {
        val conectividad = context.getSystemService(ConnectivityManager::class.java) ?: return false
        val capacidades = conectividad.getNetworkCapabilities(conectividad.activeNetwork) ?: return false
        return capacidades.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun usuarioDe(token: String): Usuario =
        tokens[token.removePrefix("Bearer ")]
            ?: throw ApiException(401, "Tu sesión expiró. Inicia sesión nuevamente.")

    private companion object {
        const val MAX_INTENTOS = 5
        const val MENSAJE_SIN_PERMISO = "No tienes permiso para acceder a este recurso"
    }
}
