package cl.duoc.cmqdocs.data.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import cl.duoc.cmqdocs.data.model.Documento
import cl.duoc.cmqdocs.data.model.EstadoDocumento
import cl.duoc.cmqdocs.data.model.Funcionario
import cl.duoc.cmqdocs.data.model.TipoContrato
import cl.duoc.cmqdocs.data.model.TipoDocumento

/*
 * Tablas de Room. Se separan de data/model para que el modelo del dominio
 * no dependa de Android. Solo se guardan METADATOS: los archivos nunca se copian
 * al teléfono, viven en el repositorio central (SharePoint vía backend).
 */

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

@Entity(tableName = "documentos", indices = [Index("funcionarioId")])
data class DocumentoEntity(
    @PrimaryKey val id: Int,
    val funcionarioId: Int,
    val titulo: String,
    val tipo: TipoDocumento,
    val estado: EstadoDocumento,
    val nombreArchivo: String,
    val fechaCarga: String,
    val cargadoPor: String,
    val fechaVencimiento: String?,
    val observacion: String?
)

// ---------- Conversión entre modelo y tabla ----------

fun Funcionario.aEntity() = FuncionarioEntity(
    id, rut, nombre, cargo, profesion, centroSalud, tipoContrato, fechaIngreso, activo
)

fun FuncionarioEntity.aModelo() = Funcionario(
    id, rut, nombre, cargo, profesion, centroSalud, tipoContrato, fechaIngreso, activo
)

fun Documento.aEntity() = DocumentoEntity(
    id, funcionarioId, titulo, tipo, estado, nombreArchivo, fechaCarga, cargadoPor, fechaVencimiento, observacion
)

fun DocumentoEntity.aModelo() = Documento(
    id, funcionarioId, titulo, tipo, estado, nombreArchivo, fechaCarga, cargadoPor, fechaVencimiento, observacion
)
