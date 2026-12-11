package cl.duoc.cmqdocs.data.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import cl.duoc.cmqdocs.data.database.FuncionarioEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FuncionarioDao {

    /** Flow: Room vuelve a emitir la lista cada vez que cambia la tabla. */
    @Query("SELECT * FROM funcionarios ORDER BY nombre")
    fun observarTodos(): Flow<List<FuncionarioEntity>>

    @Query("SELECT * FROM funcionarios WHERE id = :id LIMIT 1")
    suspend fun obtenerPorId(id: Int): FuncionarioEntity?

    /** Inserta o actualiza según la clave primaria. */
    @Upsert
    suspend fun guardar(funcionario: FuncionarioEntity)

    @Upsert
    suspend fun guardarTodos(funcionarios: List<FuncionarioEntity>)

    /** Al cerrar sesión con backend: la copia local no debe quedar para el siguiente usuario. */
    @Query("DELETE FROM funcionarios")
    suspend fun eliminarTodos()
}
