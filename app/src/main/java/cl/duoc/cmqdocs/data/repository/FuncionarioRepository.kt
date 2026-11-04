package cl.duoc.cmqdocs.data.repository

import cl.duoc.cmqdocs.data.dao.FuncionarioDao
import cl.duoc.cmqdocs.data.database.aEntity
import cl.duoc.cmqdocs.data.database.aModelo
import cl.duoc.cmqdocs.data.model.Funcionario
import cl.duoc.cmqdocs.data.network.ApiService

/** Punto único de acceso a los funcionarios: decide entre la API y la base local. */
class FuncionarioRepository(
    private val api: ApiService,
    private val funcionarioDao: FuncionarioDao,
    private val authRepository: AuthRepository
) {

    suspend fun obtenerFuncionarios(): Result<Respuesta<List<Funcionario>>> =
        redOCache(
            desdeRed = { api.getFuncionarios(authRepository.encabezadoAutorizacion()) },
            guardarEnCache = { lista -> funcionarioDao.reemplazarTodos(lista.map { it.aEntity() }) },
            leerCache = { funcionarioDao.obtenerTodos().takeIf { it.isNotEmpty() }?.map { it.aModelo() } }
        )

    suspend fun obtenerFuncionario(id: Int): Result<Respuesta<Funcionario>> =
        redOCache(
            desdeRed = { api.getFuncionario(authRepository.encabezadoAutorizacion(), id) },
            guardarEnCache = { funcionarioDao.guardar(it.aEntity()) },
            leerCache = { funcionarioDao.obtenerPorId(id)?.aModelo() }
        )
}
