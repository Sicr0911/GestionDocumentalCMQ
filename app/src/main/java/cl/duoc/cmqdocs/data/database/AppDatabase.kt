package cl.duoc.cmqdocs.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import cl.duoc.cmqdocs.data.dao.DocumentoDao
import cl.duoc.cmqdocs.data.dao.FuncionarioDao

/**
 * Base de datos local (SQLite). Funciona como caché para consultar sin conexión.
 * Se vacía al iniciar y al cerrar sesión, para que un usuario nunca vea datos de otro.
 */
@Database(
    entities = [FuncionarioEntity::class, DocumentoEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun funcionarioDao(): FuncionarioDao
    abstract fun documentoDao(): DocumentoDao

    companion object {
        @Volatile
        private var instancia: AppDatabase? = null

        fun obtener(context: Context): AppDatabase =
            instancia ?: synchronized(this) {
                instancia ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "cmq_docs.db"
                )
                    // Es solo caché: si cambia la versión se puede reconstruir sin perder información.
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { instancia = it }
            }
    }
}
