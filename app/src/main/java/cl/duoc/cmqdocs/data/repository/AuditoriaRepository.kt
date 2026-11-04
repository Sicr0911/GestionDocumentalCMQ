package cl.duoc.cmqdocs.data.repository

import cl.duoc.cmqdocs.data.model.RegistroAcceso
import cl.duoc.cmqdocs.data.network.ApiService

/** Registro de accesos. Lo genera el backend; la app solo lo consulta (perfil TI). */
class AuditoriaRepository(
    private val api: ApiService,
    private val authRepository: AuthRepository
) {

    suspend fun obtenerRegistros(): Result<List<RegistroAcceso>> =
        llamarApi { api.getAuditoria(authRepository.encabezadoAutorizacion()) }
}
