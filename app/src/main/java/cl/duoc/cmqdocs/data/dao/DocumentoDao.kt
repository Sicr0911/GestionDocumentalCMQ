package cl.duoc.cmqdocs.data.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import cl.duoc.cmqdocs.data.database.DocumentoEntity

@Dao
abstract class DocumentoDao {

    @Query("SELECT * FROM documentos WHERE funcionarioId = :funcionarioId ORDER BY fechaCarga DESC")
    abstract suspend fun obtenerDeFuncionario(funcionarioId: Int): List<DocumentoEntity>

    @Query("SELECT * FROM documentos WHERE id = :id")
    abstract suspend fun obtenerPorId(id: Int): DocumentoEntity?

    @Query("SELECT * FROM documentos WHERE estado = 'PENDIENTE' ORDER BY fechaCarga")
    abstract suspend fun obtenerPendientes(): List<DocumentoEntity>

    @Upsert
    abstract suspend fun guardar(documento: DocumentoEntity)

    @Upsert
    abstract suspend fun guardarTodos(documentos: List<DocumentoEntity>)

    @Query("DELETE FROM documentos WHERE funcionarioId = :funcionarioId")
    abstract suspend fun borrarDeFuncionario(funcionarioId: Int)

    @Transaction
    open suspend fun reemplazarDeFuncionario(funcionarioId: Int, documentos: List<DocumentoEntity>) {
        borrarDeFuncionario(funcionarioId)
        guardarTodos(documentos)
    }
}
