package cl.duoc.cmqdocs.data.repository

import cl.duoc.cmqdocs.data.dao.DocumentoDao
import cl.duoc.cmqdocs.data.database.DocumentoEntity
import cl.duoc.cmqdocs.data.database.aModelo
import cl.duoc.cmqdocs.data.model.AccionAuditoria
import cl.duoc.cmqdocs.data.model.EstadoDocumento
import cl.duoc.cmqdocs.data.model.Funcionario
import cl.duoc.cmqdocs.data.model.Rol
import cl.duoc.cmqdocs.data.model.TipoContrato
import cl.duoc.cmqdocs.data.model.TipoDocumento
import cl.duoc.cmqdocs.data.model.Usuario
import cl.duoc.cmqdocs.data.network.ApiService
import cl.duoc.cmqdocs.data.network.BackendApiService
import cl.duoc.cmqdocs.data.network.DocumentoRemoto
import cl.duoc.cmqdocs.data.network.LoginResponse
import kotlinx.coroutines.runBlocking
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.argThat
import org.mockito.kotlin.doAnswer
import org.mockito.kotlin.doSuspendableAnswer
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

/**
 * DocumentoRepository conectado al backend, con Mockito: el servidor (BackendApiService) y Room
 * (DocumentoDao) son simulados. Se comprueba que lo que responde el servidor queda en Room y que,
 * si el servidor falla, Room no cambia.
 */
class DocumentoBackendTest {

    private val token = "token-falso"
    private val rrhh = Usuario(4, "Diego Rojas (ficticio)", "rrhh@demo.test", Rol.RRHH, null, null)
    private val ana = Usuario(1, "Ana Pérez (ficticio)", "funcionario@demo.test", Rol.FUNCIONARIO, 1, "CESFAM Norte (ficticio)")
    private val luis = Funcionario(
        2, "22.222.222-2", "Luis Vega (ficticio)", "Médico general", "Medicina",
        "CESFAM Norte (ficticio)", TipoContrato.PLAZO_FIJO, "2022-07-15", true
    )

    private val api = mock<ApiService>()
    private val backend = mock<BackendApiService>()
    private val dao = mock<DocumentoDao>()
    private val funcionarios = mock<FuncionarioRepository>()
    private val auditoria = mock<AuditoriaRepository>()
    private val auth = AuthRepository(api, auditoria)
    private val repo = DocumentoRepository(dao, funcionarios, auth, auditoria, backend)

    private fun pendiente(id: Int = 4) = DocumentoEntity(
        id, 2, "Anexo de jornada", TipoDocumento.ANEXO, EstadoDocumento.PENDIENTE,
        "anexo_jornada.pdf", "2026-12-08", "Bruno Soto (ficticio)", null, null, null
    )

    private fun remoto(id: Int, estado: EstadoDocumento, funcionarioId: Int = 2, archivo: String = "anexo_jornada.pdf") =
        DocumentoRemoto(
            id, funcionarioId, "Anexo de jornada", TipoDocumento.ANEXO, estado, archivo,
            "2026-12-08", "Bruno Soto (ficticio)", null, null, tieneArchivo = false
        )

    private suspend fun iniciarSesion(usuario: Usuario) {
        whenever(api.login(any())).thenReturn(LoginResponse(token, usuario))
        auth.login(usuario.correo, "Demo1234")
    }

    @Test
    fun aprobarEnviaAlServidorYGuardaSuRespuesta() = runBlocking<Unit> {
        iniciarSesion(rrhh)
        whenever(dao.obtenerPorId(4)).thenReturn(pendiente())
        whenever(funcionarios.buscar(2)).thenReturn(luis)
        whenever(backend.aprobar("Bearer $token", 4)).thenReturn(remoto(4, EstadoDocumento.APROBADO))

        val resultado = repo.aprobar(4)

        assertEquals(EstadoDocumento.APROBADO, resultado.getOrNull()?.estado)
        verify(dao).guardar(argThat { id == 4 && estado == EstadoDocumento.APROBADO })
    }

    @Test
    fun sinConexionNoSeApruebaSoloEnElTelefono() = runBlocking<Unit> {
        iniciarSesion(rrhh)
        whenever(dao.obtenerPorId(4)).thenReturn(pendiente())
        whenever(funcionarios.buscar(2)).thenReturn(luis)
        whenever(backend.aprobar(any(), any())).doAnswer { throw IOException("sin red") }

        val resultado = repo.aprobar(4)

        assertTrue(resultado.exceptionOrNull()?.message.orEmpty().startsWith("Sin conexión con el servidor"))
        verify(dao, never()).guardar(any())
        verify(dao, never()).actualizar(any())
    }

    /** El servidor rechaza el token a mitad de la acción y la sesión se cierra: se informa, la app no se cae. */
    @Test
    fun siLaSesionVenceAlSincronizarDevuelveUnError() = runBlocking<Unit> {
        iniciarSesion(rrhh)
        whenever(funcionarios.actualizarDesdeRed()).doSuspendableAnswer {
            auth.cerrarPorRechazo("Bearer $token")
            Result.failure(Exception("Tu sesión expiró. Inicia sesión nuevamente."))
        }

        val resultado = repo.sincronizar()

        assertEquals("Tu sesión expiró. Inicia sesión nuevamente.", resultado.exceptionOrNull()?.message)
        verify(backend, never()).getPendientes(any())
    }

    @Test
    fun siLaSesionVenceAlAprobarDevuelveUnError() = runBlocking<Unit> {
        iniciarSesion(rrhh)
        whenever(dao.obtenerPorId(4)).thenReturn(pendiente())
        whenever(funcionarios.buscar(2)).doSuspendableAnswer {
            auth.cerrarPorRechazo("Bearer $token")
            luis
        }

        val resultado = repo.aprobar(4)

        assertTrue(resultado.isFailure)
        verify(backend, never()).aprobar(any(), any())
    }

    @Test
    fun siElServidorNiegaElPermisoNoSeEliminaDeRoom() = runBlocking<Unit> {
        iniciarSesion(rrhh)
        whenever(dao.obtenerPorId(4)).thenReturn(pendiente())
        whenever(backend.eliminar(any(), eq(4)))
            .doAnswer { throw HttpException(Response.error<Unit>(403, "".toResponseBody())) }

        val resultado = repo.eliminar(4)

        assertTrue(resultado.exceptionOrNull() is SinPermisoException)
        verify(dao, never()).eliminar(any())
    }

    @Test
    fun abrirElArchivoDelTelefonoTambienSeAvisaAlServidor() = runBlocking<Unit> {
        iniciarSesion(rrhh)

        repo.registrarApertura(pendiente().aModelo())

        verify(auditoria).registrar(
            rrhh.nombre, AccionAuditoria.APERTURA_ARCHIVO, "\"Anexo de jornada\" (anexo_jornada.pdf)"
        )
        verify(backend).registrarApertura("Bearer $token", 4)
    }

    @Test
    fun sincronizarActualizaElExpedientePropioDesdeElServidor() = runBlocking<Unit> {
        iniciarSesion(ana)
        val local = pendiente(id = 3).copy(funcionarioId = 1, nombreArchivo = "rcp.pdf", rutaImagen = "/datos/rcp.pdf")
        whenever(dao.obtenerPorIds(listOf(3))).thenReturn(listOf(local))
        whenever(backend.getDocumentos("Bearer $token", 1)).thenReturn(
            listOf(remoto(3, EstadoDocumento.APROBADO, funcionarioId = 1, archivo = "rcp.pdf"))
        )

        assertTrue(repo.sincronizar().isSuccess)

        // El expediente queda como en el servidor y se conserva la copia local del archivo.
        verify(dao).reemplazarDeFuncionario(eq(1), argThat {
            size == 1 && first().estado == EstadoDocumento.APROBADO && first().rutaImagen == "/datos/rcp.pdf"
        })
    }

    @Test
    fun laJefaturaSincronizaSoloLosPendientesSinConsultarCadaExpediente() = runBlocking<Unit> {
        val jefatura = Usuario(3, "Carla Díaz (ficticio)", "jefatura@demo.test", Rol.JEFATURA, null, "CESFAM Norte (ficticio)")
        iniciarSesion(jefatura)
        whenever(funcionarios.actualizarDesdeRed()).thenReturn(Result.success(Unit))
        whenever(backend.getPendientes("Bearer $token")).thenReturn(listOf(remoto(4, EstadoDocumento.PENDIENTE)))
        whenever(dao.obtenerPorIds(any())).thenReturn(emptyList())

        assertTrue(repo.sincronizar().isSuccess)

        verify(dao).reemplazarPendientes(argThat { map { it.id } == listOf(4) })
        // Recorrer expedientes dejaría en la auditoría del servidor consultas que nadie hizo.
        verify(backend, never()).getDocumentos(any(), any())
    }

    // ---------- Conversión servidor -> Room (sin Mockito) ----------

    @Test
    fun conservaLaRutaLocalSiElArchivoEsElMismo() {
        val local = pendiente().copy(rutaImagen = "/datos/anexo.pdf")
        assertEquals("/datos/anexo.pdf", remoto(4, EstadoDocumento.PENDIENTE).aEntity(local).rutaImagen)
    }

    @Test
    fun descartaLaRutaLocalSiElServidorTieneOtroArchivo() {
        val local = pendiente().copy(rutaImagen = "/datos/anexo.pdf")
        assertNull(remoto(4, EstadoDocumento.PENDIENTE, archivo = "anexo_v2.pdf").aEntity(local).rutaImagen)
    }

    @Test
    fun laRutaDelArchivoRecienEnviadoTienePrioridad() {
        val entidad = remoto(4, EstadoDocumento.PENDIENTE).aEntity(local = null, rutaNueva = "/datos/nuevo.pdf")
        assertEquals("/datos/nuevo.pdf", entidad.rutaImagen)
    }
}
