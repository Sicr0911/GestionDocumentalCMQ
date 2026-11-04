package cl.duoc.cmqdocs.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import cl.duoc.cmqdocs.data.database.DocumentoEntity
import kotlinx.coroutines.flow.Flow

/** CRUD de documentos: Create (@Insert), Read (@Query), Update (@Update), Delete (@Delete). */
@Dao
interface DocumentoDao {

    @Insert
    suspend fun insertar(documento: DocumentoEntity): Long

    @Query("SELECT * FROM documentos WHERE funcionarioId = :funcionarioId ORDER BY fechaCarga DESC, id DESC")
    fun observarDeFuncionario(funcionarioId: Int): Flow<List<DocumentoEntity>>

    @Query("SELECT * FROM documentos WHERE id = :id LIMIT 1")
    fun observarPorId(id: Int): Flow<DocumentoEntity?>

    @Query("SELECT * FROM documentos WHERE id = :id LIMIT 1")
    suspend fun obtenerPorId(id: Int): DocumentoEntity?

    /** Pendientes de todos los centros, o solo de [centro] si no es null (jefaturas). */
    @Query(
        """
        SELECT d.* FROM documentos d
        INNER JOIN funcionarios f ON d.funcionarioId = f.id
        WHERE d.estado = 'PENDIENTE' AND (:centro IS NULL OR f.centroSalud = :centro)
        ORDER BY d.fechaCarga, d.id
        """
    )
    fun observarPendientes(centro: String?): Flow<List<DocumentoEntity>>

    /** Regla de negocio: no repetir tipo y título en un expediente (salvo rechazados). */
    @Query(
        """
        SELECT COUNT(*) FROM documentos
        WHERE funcionarioId = :funcionarioId AND tipo = :tipo AND LOWER(titulo) = LOWER(:titulo)
        AND estado != 'RECHAZADO' AND id != :excluirId
        """
    )
    suspend fun contarDuplicados(funcionarioId: Int, tipo: String, titulo: String, excluirId: Int): Int

    @Update
    suspend fun actualizar(documento: DocumentoEntity)

    @Delete
    suspend fun eliminar(documento: DocumentoEntity)
}
