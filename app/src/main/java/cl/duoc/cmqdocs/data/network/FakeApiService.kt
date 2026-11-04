package cl.duoc.cmqdocs.data.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import cl.duoc.cmqdocs.data.model.AccionAuditoria
import cl.duoc.cmqdocs.data.model.Documento
import cl.duoc.cmqdocs.data.model.EstadoDocumento
import cl.duoc.cmqdocs.data.model.Funcionario
import cl.duoc.cmqdocs.data.model.RegistroAcceso
import cl.duoc.cmqdocs.data.model.Rol
import cl.duoc.cmqdocs.data.model.TipoContrato
import cl.duoc.cmqdocs.data.model.TipoDocumento
import cl.duoc.cmqdocs.data.model.Usuario
import kotlinx.coroutines.delay
import retrofit2.Response
import java.io.IOException
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.UUID

/**
 * Backend simulado en memoria para el MVP. TODOS LOS DATOS SON FICTICIOS.
 * Imita lo que haría el servidor real: valida el token, aplica permisos por perfil
 * y registra cada acción en la auditoría.
 * Revisa la conexión real del teléfono: con modo avión responde como un servidor inalcanzable,
 * lo que permite probar el uso de la base local sin conexión.
 */
class FakeApiService(private val context: Context) : ApiService {

    private val formatoFechaHora = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
    private val hoy = LocalDate.now()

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

    private val documentos = mutableListOf(
        Documento(1, 1, "Contrato indefinido 2019", TipoDocumento.CONTRATO, EstadoDocumento.APROBADO, "contrato_2019.pdf", "2019-03-01", "Bruno Soto (ficticio)", null, null),
        Documento(2, 1, "Certificado IAAS", TipoDocumento.CERTIFICADO, EstadoDocumento.APROBADO, "iaas.pdf", "2024-05-10", "Ana Pérez (ficticio)", hoy.plusDays(20).toString(), null),
        Documento(3, 1, "Curso RCP básico", TipoDocumento.CAPACITACION, EstadoDocumento.PENDIENTE, "rcp.pdf", hoy.minusDays(2).toString(), "Ana Pérez (ficticio)", null, null),
        Documento(4, 2, "Anexo de jornada", TipoDocumento.ANEXO, EstadoDocumento.PENDIENTE, "anexo_jornada.pdf", hoy.minusDays(1).toString(), "Bruno Soto (ficticio)", null, null),
        Documento(5, 2, "Permiso administrativo", TipoDocumento.PERMISO, EstadoDocumento.RECHAZADO, "permiso.jpg", "2025-11-03", "Luis Vega (ficticio)", "2025-12-01", "Falta firma de la jefatura directa"),
        Documento(6, 3, "Decreto de nombramiento", TipoDocumento.DECRETO, EstadoDocumento.APROBADO, "decreto.pdf", "2017-01-10", "Diego Rojas (ficticio)", null, null),
        Documento(7, 4, "Certificado de título", TipoDocumento.CERTIFICADO, EstadoDocumento.PENDIENTE, "titulo.pdf", hoy.toString(), "Bruno Soto (ficticio)", hoy.plusYears(1).toString(), null)
    )

    private val auditoria = mutableListOf<RegistroAcceso>()
    private val tokens = mutableMapOf<String, Usuario>()
    private val intentosFallidos = mutableMapOf<String, Int>()
    private var siguienteDocumentoId = documentos.maxOf { it.id } + 1

    // ---------------- Autenticación ----------------

    override suspend fun login(body: LoginRequest): LoginResponse {
        simularRed()
        val intentos = intentosFallidos[body.correo] ?: 0
        if (intentos >= MAX_INTENTOS) {
            registrar(body.correo, AccionAuditoria.ACCESO_DENEGADO, "Cuenta bloqueada por intentos fallidos")
            throw ApiException(423, "Cuenta bloqueada temporalmente por intentos fallidos. Contacta a TI.")
        }
        val cuenta = cuentas.firstOrNull { it.usuario.correo == body.correo && it.clave == body.clave }
        if (cuenta == null) {
            intentosFallidos[body.correo] = intentos + 1
            registrar(body.correo, AccionAuditoria.INTENTO_FALLIDO, "Intento ${intentos + 1} de $MAX_INTENTOS")
            // Mensaje genérico: no revela si el correo existe.
            throw ApiException(401, "Correo o contraseña incorrectos")
        }
        intentosFallidos.remove(body.correo)
        val token = UUID.randomUUID().toString()
        tokens[token] = cuenta.usuario
        registrar(cuenta.usuario.nombre, AccionAuditoria.INICIO_SESION, "Ingreso a la app móvil")
        return LoginResponse(token, cuenta.usuario)
    }

    override suspend fun logout(token: String): Response<Unit> {
        val usuario = usuarioDe(token)
        tokens.remove(token.removePrefix("Bearer "))
        registrar(usuario.nombre, AccionAuditoria.CIERRE_SESION, "Cierre de sesión")
        return Response.success(Unit)
    }

    // ---------------- Funcionarios ----------------

    override suspend fun getFuncionarios(token: String): List<Funcionario> {
        simularRed()
        val usuario = usuarioDe(token)
        exigir(usuario, usuario.rol.puedeVerFuncionarios, "listado de funcionarios")
        registrar(usuario.nombre, AccionAuditoria.CONSULTA, "Listado de funcionarios")
        return funcionarios.filter { puedeVerExpediente(usuario, it) }
    }

    override suspend fun getFuncionario(token: String, id: Int): Funcionario {
        simularRed()
        val usuario = usuarioDe(token)
        val funcionario = funcionarios.firstOrNull { it.id == id }
            ?: throw ApiException(404, "Funcionario no encontrado")
        exigir(usuario, puedeVerExpediente(usuario, funcionario), "expediente #$id")
        registrar(usuario.nombre, AccionAuditoria.CONSULTA, "Expediente de ${funcionario.nombre}")
        return funcionario
    }

    override suspend fun getDocumentosDeFuncionario(token: String, funcionarioId: Int): List<Documento> {
        simularRed()
        val usuario = usuarioDe(token)
        val funcionario = funcionarios.firstOrNull { it.id == funcionarioId }
            ?: throw ApiException(404, "Funcionario no encontrado")
        exigir(usuario, puedeVerExpediente(usuario, funcionario), "documentos del expediente #$funcionarioId")
        return documentos.filter { it.funcionarioId == funcionarioId }.sortedByDescending { it.fechaCarga }
    }

    // ---------------- Documentos ----------------

    override suspend fun getDocumento(token: String, id: Int): Documento {
        simularRed()
        val usuario = usuarioDe(token)
        val documento = documentos.firstOrNull { it.id == id }
            ?: throw ApiException(404, "Documento no encontrado")
        val dueno = funcionarios.first { it.id == documento.funcionarioId }
        exigir(usuario, puedeVerExpediente(usuario, dueno), "documento #$id")
        registrar(usuario.nombre, AccionAuditoria.CONSULTA, "Documento \"${documento.titulo}\"")
        return documento
    }

    override suspend fun getPendientes(token: String): List<Documento> {
        simularRed()
        val usuario = usuarioDe(token)
        exigir(usuario, usuario.rol.puedeValidar, "documentos pendientes")
        return documentos.filter { doc ->
            doc.estado == EstadoDocumento.PENDIENTE &&
                puedeVerExpediente(usuario, funcionarios.first { it.id == doc.funcionarioId })
        }
    }

    override suspend fun subirDocumento(token: String, body: NuevoDocumentoRequest): Documento {
        simularRed()
        val usuario = usuarioDe(token)
        val esPropio = usuario.funcionarioId == body.funcionarioId
        exigir(usuario, usuario.rol.puedeCargarParaOtros || (usuario.rol.puedeCargar && esPropio), "carga de documento")
        if (funcionarios.none { it.id == body.funcionarioId }) throw ApiException(404, "Funcionario no encontrado")
        // El servidor vuelve a validar: no confía solo en la app.
        if (body.titulo.isBlank()) throw ApiException(400, "El título es obligatorio")
        if (body.tipo.requiereVencimiento && body.fechaVencimiento == null) {
            throw ApiException(400, "Este tipo de documento requiere fecha de vencimiento")
        }
        val duplicado = documentos.any {
            it.funcionarioId == body.funcionarioId && it.tipo == body.tipo &&
                it.titulo.equals(body.titulo.trim(), ignoreCase = true) && it.estado != EstadoDocumento.RECHAZADO
        }
        if (duplicado) throw ApiException(409, "Ya existe un documento igual en este expediente")

        val nuevo = Documento(
            id = siguienteDocumentoId++,
            funcionarioId = body.funcionarioId,
            titulo = body.titulo.trim(),
            tipo = body.tipo,
            estado = EstadoDocumento.PENDIENTE,
            nombreArchivo = body.nombreArchivo,
            fechaCarga = LocalDate.now().toString(),
            cargadoPor = usuario.nombre,
            fechaVencimiento = body.fechaVencimiento,
            observacion = null
        )
        documentos.add(nuevo)
        registrar(usuario.nombre, AccionAuditoria.CARGA, "\"${nuevo.titulo}\" en expediente #${nuevo.funcionarioId}")
        return nuevo
    }

    override suspend fun cambiarEstado(token: String, id: Int, body: CambioEstadoRequest): Documento {
        simularRed()
        val usuario = usuarioDe(token)
        exigir(usuario, usuario.rol.puedeValidar, "validación de documento #$id")
        val indice = documentos.indexOfFirst { it.id == id }
        if (indice < 0) throw ApiException(404, "Documento no encontrado")
        val actual = documentos[indice]
        if (actual.estado != EstadoDocumento.PENDIENTE) throw ApiException(409, "El documento ya fue revisado")
        val actualizado = actual.copy(estado = body.estado, observacion = body.observacion)
        documentos[indice] = actualizado
        val accion = if (body.estado == EstadoDocumento.APROBADO) AccionAuditoria.APROBACION else AccionAuditoria.RECHAZO
        registrar(usuario.nombre, accion, "\"${actual.titulo}\"")
        return actualizado
    }

    // ---------------- Auditoría ----------------

    override suspend fun getAuditoria(token: String): List<RegistroAcceso> {
        simularRed()
        val usuario = usuarioDe(token)
        exigir(usuario, usuario.rol.puedeVerAuditoria, "registro de auditoría")
        return auditoria.sortedByDescending { it.id }
    }

    // ---------------- Utilidades internas ----------------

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

    private fun puedeVerExpediente(usuario: Usuario, funcionario: Funcionario): Boolean = when (usuario.rol) {
        Rol.FUNCIONARIO -> usuario.funcionarioId == funcionario.id
        Rol.JEFATURA -> usuario.centroSalud == funcionario.centroSalud
        Rol.ADMINISTRATIVO, Rol.RRHH -> true
        Rol.ADMIN_TI -> false
    }

    /** Si no tiene permiso, deja registro del intento y responde 403. */
    private fun exigir(usuario: Usuario, permitido: Boolean, recurso: String) {
        if (!permitido) {
            registrar(usuario.nombre, AccionAuditoria.ACCESO_DENEGADO, recurso)
            throw ApiException(403, "No tienes permiso para acceder a este recurso")
        }
    }

    private fun registrar(usuario: String, accion: AccionAuditoria, detalle: String) {
        auditoria.add(
            RegistroAcceso(
                id = auditoria.size + 1,
                fechaHora = LocalDateTime.now().format(formatoFechaHora),
                usuario = usuario,
                accion = accion,
                detalle = detalle
            )
        )
    }

    private companion object {
        const val MAX_INTENTOS = 5
    }
}
