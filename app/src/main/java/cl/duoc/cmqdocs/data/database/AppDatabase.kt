package cl.duoc.cmqdocs.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import cl.duoc.cmqdocs.BuildConfig
import cl.duoc.cmqdocs.data.dao.AuditoriaDao
import cl.duoc.cmqdocs.data.dao.DocumentoDao
import cl.duoc.cmqdocs.data.dao.FuncionarioDao

/**
 * Base de datos local (SQLite). Es el almacenamiento principal de documentos y auditoría:
 * los datos sobreviven al cierre de la app y al cierre de sesión.
 */
@Database(
    entities = [FuncionarioEntity::class, DocumentoEntity::class, AuditoriaEntity::class],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun funcionarioDao(): FuncionarioDao
    abstract fun documentoDao(): DocumentoDao
    abstract fun auditoriaDao(): AuditoriaDao

    companion object {
        @Volatile
        private var instancia: AppDatabase? = null

        /**
         * Un archivo distinto para cada modo: la copia de los datos del servidor nunca se mezcla con
         * los documentos de demostración del modo simulado (ni con los de la versión 1.1 ya instalada).
         */
        private fun nombreArchivo(): String =
            if (BuildConfig.USE_FAKE_API) "cmq_docs.db" else "cmq_docs_backend.db"

        fun obtener(context: Context): AppDatabase =
            instancia ?: synchronized(this) {
                instancia ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    nombreArchivo()
                )
                    // MVP con datos ficticios: si cambia la versión, la base se reconstruye.
                    .fallbackToDestructiveMigration()
                    .addCallback(object : Callback() {
                        private var reconstruida = false

                        override fun onCreate(db: SupportSQLiteDatabase) = DatosIniciales.insertar(db)

                        // Room llama esto ANTES de recrear las tablas: la carga debe esperar a onOpen.
                        override fun onDestructiveMigration(db: SupportSQLiteDatabase) {
                            reconstruida = true
                        }

                        override fun onOpen(db: SupportSQLiteDatabase) {
                            if (reconstruida) {
                                reconstruida = false
                                DatosIniciales.insertar(db)
                            }
                        }
                    })
                    .build()
                    .also { instancia = it }
            }
    }
}
