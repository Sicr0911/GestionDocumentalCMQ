package cl.duoc.cmqdocs.data.database

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import cl.duoc.cmqdocs.BuildConfig
import cl.duoc.cmqdocs.data.model.EstadoDocumento.APROBADO
import cl.duoc.cmqdocs.data.model.EstadoDocumento.PENDIENTE
import cl.duoc.cmqdocs.data.model.EstadoDocumento.RECHAZADO
import cl.duoc.cmqdocs.data.model.TipoDocumento
import java.time.LocalDate

/**
 * Documentos FICTICIOS que se insertan una sola vez, cuando se crea la base de datos.
 * Solo con la API simulada: con el backend real los documentos vienen del servidor.
 */
object DatosIniciales {

    fun insertar(db: SupportSQLiteDatabase) {
        if (!BuildConfig.USE_FAKE_API) return
        val hoy = LocalDate.now()
        listOf(
            DocumentoEntity(0, 1, "Contrato indefinido 2019", TipoDocumento.CONTRATO, APROBADO, "contrato_2019.pdf", "2019-03-01", "Bruno Soto (ficticio)", null, null, null),
            DocumentoEntity(0, 1, "Certificado IAAS", TipoDocumento.CERTIFICADO, APROBADO, "iaas.pdf", "2024-05-10", "Ana Pérez (ficticio)", hoy.plusDays(20).toString(), null, null),
            DocumentoEntity(0, 1, "Curso RCP básico", TipoDocumento.CAPACITACION, PENDIENTE, "rcp.pdf", hoy.minusDays(2).toString(), "Ana Pérez (ficticio)", null, null, null),
            DocumentoEntity(0, 2, "Anexo de jornada", TipoDocumento.ANEXO, PENDIENTE, "anexo_jornada.pdf", hoy.minusDays(1).toString(), "Bruno Soto (ficticio)", null, null, null),
            DocumentoEntity(0, 2, "Permiso administrativo", TipoDocumento.PERMISO, RECHAZADO, "permiso.jpg", hoy.minusDays(30).toString(), "Luis Vega (ficticio)", hoy.plusDays(10).toString(), "Falta firma de la jefatura directa", null),
            DocumentoEntity(0, 3, "Decreto de nombramiento", TipoDocumento.DECRETO, APROBADO, "decreto.pdf", "2017-01-10", "Diego Rojas (ficticio)", null, null, null),
            DocumentoEntity(0, 4, "Certificado de título", TipoDocumento.CERTIFICADO, PENDIENTE, "titulo.pdf", hoy.toString(), "Bruno Soto (ficticio)", hoy.plusYears(1).toString(), null, null)
        ).forEach { doc ->
            val valores = ContentValues().apply {
                put("funcionarioId", doc.funcionarioId)
                put("titulo", doc.titulo)
                put("tipo", doc.tipo.name)
                put("estado", doc.estado.name)
                put("nombreArchivo", doc.nombreArchivo)
                put("fechaCarga", doc.fechaCarga)
                put("cargadoPor", doc.cargadoPor)
                put("fechaVencimiento", doc.fechaVencimiento)
                put("observacion", doc.observacion)
            }
            db.insert("documentos", SQLiteDatabase.CONFLICT_ABORT, valores)
        }
    }
}
