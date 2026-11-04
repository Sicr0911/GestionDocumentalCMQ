package cl.duoc.cmqdocs.data.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import cl.duoc.cmqdocs.data.model.AccionAuditoria
import cl.duoc.cmqdocs.data.model.Documento
import cl.duoc.cmqdocs.data.model.EstadoDocumento
import cl.duoc.cmqdocs.data.model.Funcionario
import cl.duoc.cmqdocs.data.model.RegistroAcceso
import cl.duoc.cmqdocs.data.model.TipoContrato
import cl.duoc.cmqdocs.data.model.TipoDocumento

/*
 * Tablas de Room. Se separan de data/model para que el modelo del dominio
 * no dependa de Android.
 */

/** Copia local de los funcionarios que entrega la API. */
@Entity(tableName = "funcionarios")
data class FuncionarioEntity(
    @PrimaryKey val id: Int,
    val rut: String,
    val nombre: String,
    val cargo: String,
    val profesion: String,
    val centroSalud: String,
    val tipoContrato: TipoContrato,
    val fechaIngreso: String,
    val activo: Boolean
)

/** Documentos del expediente. id = 0 significa que Room genera el ID al insertar. */
@Entity(tableName = "documentos", indices = [Index("funcionarioId")])
data class DocumentoEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val funcionarioId: Int,
    val titulo: String,
    val tipo: TipoDocumento,
    val estado: EstadoDocumento,
    val nombreArchivo: String,
    val fechaCarga: String,
    val cargadoPor: String,
    val fechaVencimiento: String?,
    val observacion: String?,
    val rutaImagen: String?
)

/** Registro de trazabilidad: se guarda para que sobreviva al cierre de la app. */
@Entity(tableName = "auditoria")
data class AuditoriaEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val fechaHora: String,
    val usuario: String,
    val accion: AccionAuditoria,
    val detalle: String
)

// ---------- Conversión entre modelo y tabla ----------

fun Funcionario.aEntity() = FuncionarioEntity(
    id, rut, nombre, cargo, profesion, centroSalud, tipoContrato, fechaIngreso, activo
)

fun FuncionarioEntity.aModelo() = Funcionario(
    id, rut, nombre, cargo, profesion, centroSalud, tipoContrato, fechaIngreso, activo
)

fun Documento.aEntity() = DocumentoEntity(
    id, funcionarioId, titulo, tipo, estado, nombreArchivo, fechaCarga, cargadoPor,
    fechaVencimiento, observacion, rutaImagen
)

fun DocumentoEntity.aModelo() = Documento(
    id, funcionarioId, titulo, tipo, estado, nombreArchivo, fechaCarga, cargadoPor,
    fechaVencimiento, observacion, rutaImagen
)

fun AuditoriaEntity.aModelo() = RegistroAcceso(id, fechaHora, usuario, accion, detalle)
