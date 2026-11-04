package cl.duoc.cmqdocs.data.repository

import cl.duoc.cmqdocs.data.dao.FuncionarioDao
import cl.duoc.cmqdocs.data.database.aEntity
import cl.duoc.cmqdocs.data.database.aModelo
import cl.duoc.cmqdocs.data.model.AccionAuditoria
import cl.duoc.cmqdocs.data.model.Funcionario
import cl.duoc.cmqdocs.data.network.ApiService
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Decide entre la red y la base local. Los funcionarios vienen del sistema institucional (API):
 * 1. Se piden a la red y lo recibido se guarda en Room.
 * 2. La interfaz siempre lee desde Room, así funciona también sin conexión.
 * 3. Sin red se usa lo guardado; un permiso denegado por el servidor nunca se salta con Room.
 */
class FuncionarioRepository(
    private val api: ApiService,
    private val funcionarioDao: FuncionarioDao,
    private val authRepository: AuthRepository,
    private val auditoriaRepository: AuditoriaRepository
) {

    /** Solo entrega los funcionarios que el perfil actual puede ver. */
    fun observarFuncionarios(): Flow<List<Funcionario>> =
        funcionarioDao.observarTodos().map { lista ->
            val usuario = authRepository.usuarioActual
            lista.map { it.aModelo() }.filter { usuario?.puedeVerExpediente(it) == true }
        }

    /** Actualiza Room desde la API. Falla con SinConexionException si no hay red. */
    suspend fun actualizarDesdeRed(): Result<Unit> {
        val usuario = authRepository.usuarioActual ?: return Result.failure(SinPermisoException())
        val idPropio = usuario.funcionarioId
        return when {
            usuario.rol.puedeVerFuncionarios ->
                llamarApi { api.getFuncionarios(authRepository.encabezadoAutorizacion()) }
                    .map { lista -> funcionarioDao.guardarTodos(lista.map { it.aEntity() }) }
            idPropio != null ->
                llamarApi { api.getFuncionario(authRepository.encabezadoAutorizacion(), idPropio) }
                    .map { funcionarioDao.guardar(it.aEntity()) }
            else -> Result.success(Unit)
        }
    }

    /** Abre un expediente: intenta la red, lee Room, verifica el permiso y deja registro. */
    suspend fun abrirExpediente(id: Int): Result<Respuesta<Funcionario>> {
        val usuario = authRepository.usuarioActual ?: return Result.failure(SinPermisoException())
        val red = llamarApi { api.getFuncionario(authRepository.encabezadoAutorizacion(), id) }
        red.getOrNull()?.let { funcionarioDao.guardar(it.aEntity()) }

        val error = red.exceptionOrNull()
        if (error is SinPermisoException) {
            auditoriaRepository.registrar(usuario.nombre, AccionAuditoria.ACCESO_DENEGADO, "Expediente #$id")
            return Result.failure(error)
        }
        if (error != null && error !is SinConexionException) return Result.failure(error)

        val funcionario = funcionarioDao.obtenerPorId(id)?.aModelo()
            ?: return Result.failure(error ?: Exception("Funcionario no encontrado"))
        if (!usuario.puedeVerExpediente(funcionario)) {
            auditoriaRepository.registrar(usuario.nombre, AccionAuditoria.ACCESO_DENEGADO, "Expediente #$id")
            return Result.failure(SinPermisoException())
        }
        auditoriaRepository.registrar(usuario.nombre, AccionAuditoria.CONSULTA, "Expediente de ${funcionario.nombre}")
        return Result.success(Respuesta(funcionario, desdeCache = error != null))
    }

    /** Busca en Room y, si aún no está guardado, lo pide a la red. */
    suspend fun buscar(id: Int): Funcionario? {
        funcionarioDao.obtenerPorId(id)?.let { return it.aModelo() }
        return llamarApi { api.getFuncionario(authRepository.encabezadoAutorizacion(), id) }
            .getOrNull()
            ?.also { funcionarioDao.guardar(it.aEntity()) }
    }
}
