package cl.duoc.cmqdocs.data.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import cl.duoc.cmqdocs.data.database.FuncionarioEntity

@Dao
abstract class FuncionarioDao {

    @Query("SELECT * FROM funcionarios ORDER BY nombre")
    abstract suspend fun obtenerTodos(): List<FuncionarioEntity>

    @Query("SELECT * FROM funcionarios WHERE id = :id")
    abstract suspend fun obtenerPorId(id: Int): FuncionarioEntity?

    @Upsert
    abstract suspend fun guardar(funcionario: FuncionarioEntity)

    @Upsert
    abstract suspend fun guardarTodos(funcionarios: List<FuncionarioEntity>)

    @Query("DELETE FROM funcionarios")
    abstract suspend fun borrarTodos()

    /** Deja en la caché exactamente lo que entregó el servidor. */
    @Transaction
    open suspend fun reemplazarTodos(funcionarios: List<FuncionarioEntity>) {
        borrarTodos()
        guardarTodos(funcionarios)
    }
}
