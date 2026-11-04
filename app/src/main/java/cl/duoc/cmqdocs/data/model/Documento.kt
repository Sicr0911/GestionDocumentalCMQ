package cl.duoc.cmqdocs.data.model

import java.time.LocalDate

enum class TipoDocumento(val etiqueta: String, val requiereVencimiento: Boolean) {
    CONTRATO("Contrato", false),
    ANEXO("Anexo de contrato", false),
    DECRETO("Decreto / Resolución", false),
    PERMISO("Permiso / Autorización", true),
    CERTIFICADO("Certificado", true),
    CAPACITACION("Capacitación", false),
    OTRO("Otro antecedente", false)
}

enum class EstadoDocumento(val etiqueta: String) {
    PENDIENTE("Pendiente de validación"),
    APROBADO("Aprobado"),
    RECHAZADO("Rechazado")
}

/** Documento del expediente de un funcionario, con sus metadatos de gestión. */
data class Documento(
    val id: Int,
    val funcionarioId: Int,
    val titulo: String,
    val tipo: TipoDocumento,
    val estado: EstadoDocumento,
    val nombreArchivo: String,
    /** Formato ISO yyyy-MM-dd */
    val fechaCarga: String,
    /** Nombre del usuario que incorporó el archivo (trazabilidad). */
    val cargadoPor: String,
    /** Formato ISO yyyy-MM-dd, solo para tipos que vencen. */
    val fechaVencimiento: String?,
    /** Motivo de rechazo u observación de la jefatura. */
    val observacion: String?,
    /** Ruta de la foto en el almacenamiento privado de la app, si se capturó con la cámara. */
    val rutaImagen: String? = null
) {
    fun estaVencido(hoy: LocalDate = LocalDate.now()): Boolean =
        fechaVencimiento?.let { LocalDate.parse(it).isBefore(hoy) } ?: false

    /** Vence dentro de los próximos [dias] días (y aún no vence). */
    fun venceProximamente(dias: Long = 30, hoy: LocalDate = LocalDate.now()): Boolean =
        fechaVencimiento?.let {
            val fecha = LocalDate.parse(it)
            !fecha.isBefore(hoy) && !fecha.isAfter(hoy.plusDays(dias))
        } ?: false
}
