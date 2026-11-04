package cl.duoc.cmqdocs.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import cl.duoc.cmqdocs.data.database.AuditoriaEntity
import kotlinx.coroutines.flow.Flow

/** Solo inserta y lee: un registro de auditoría nunca se edita ni se borra. */
@Dao
interface AuditoriaDao {

    @Insert
    suspend fun insertar(registro: AuditoriaEntity)

    @Query("SELECT * FROM auditoria ORDER BY id DESC")
    fun observarTodos(): Flow<List<AuditoriaEntity>>
}
