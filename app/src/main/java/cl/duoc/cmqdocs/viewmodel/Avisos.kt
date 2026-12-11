package cl.duoc.cmqdocs.viewmodel

import cl.duoc.cmqdocs.data.model.Documento
import cl.duoc.cmqdocs.data.model.EstadoDocumento
import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class TipoAviso { RECHAZADO, VENCIDO, POR_VENCER, PENDIENTES }

/** Algo que requiere la atención del usuario. Se muestra en el inicio y como notificación. */
data class Aviso(
    val tipo: TipoAviso,
    val titulo: String,
    val mensaje: String,
    /** Identificador estable: evita repetir la misma notificación. */
    val clave: String
)

/**
 * Reglas de avisos del caso CMQ: documentos rechazados, vencidos, por vencer y pendientes de validación.
 * Funciones puras, probadas en AvisosTest.
 */
object Avisos {

    /** Días de anticipación con que se avisa un vencimiento. */
    const val DIAS_ANTICIPACION: Long = 30

    /** Avisos sobre los documentos del propio expediente, ordenados por urgencia. */
    fun deDocumentos(documentos: List<Documento>, hoy: LocalDate): List<Aviso> {
        val rechazados = documentos
            .filter { it.estado == EstadoDocumento.RECHAZADO }
            .map {
                Aviso(
                    TipoAviso.RECHAZADO,
                    "Documento rechazado",
                    "\"${it.titulo}\": ${it.observacion ?: "revisa el motivo"}. Corrígelo y vuelve a cargarlo.",
                    "rechazado-${it.id}"
                )
            }
        // Un documento rechazado ya tiene su aviso; no se avisa además su vencimiento.
        val vigentes = documentos.filter { it.estado != EstadoDocumento.RECHAZADO }
        val vencidos = vigentes
            .filter { it.estaVencido(hoy) }
            .map {
                Aviso(TipoAviso.VENCIDO, "Documento vencido", "\"${it.titulo}\" venció el ${formatear(it.fechaVencimiento)}.", "vencido-${it.id}")
            }
        val porVencer = vigentes
            .filter { it.venceProximamente(DIAS_ANTICIPACION, hoy) }
            .sortedBy { it.fechaVencimiento }
            .map {
                Aviso(TipoAviso.POR_VENCER, "Documento por vencer", "\"${it.titulo}\" ${textoPlazo(it, hoy)}.", "porvencer-${it.id}")
            }
        return rechazados + vencidos + porVencer
    }

    /** Todos los avisos de un usuario. La usan el inicio (AvisosViewModel) y la revisión en segundo plano. */
    fun calcular(propios: List<Documento>, cantidadPendientes: Int, hoy: LocalDate): List<Aviso> =
        deDocumentos(propios, hoy) + listOfNotNull(dePendientes(cantidadPendientes))

    /** Avisos que todavía no se han notificado (cada aviso se notifica una sola vez). */
    fun sinNotificar(avisos: List<Aviso>, yaNotificados: Set<String>): List<Aviso> =
        avisos.filter { it.clave !in yaNotificados }

    /** Aviso para quien valida: cuántos documentos esperan revisión. null si no hay ninguno. */
    fun dePendientes(cantidad: Int): Aviso? = when {
        cantidad <= 0 -> null
        cantidad == 1 -> Aviso(TipoAviso.PENDIENTES, "Pendientes de validación", "Hay 1 documento esperando tu revisión.", "pendientes")
        else -> Aviso(TipoAviso.PENDIENTES, "Pendientes de validación", "Hay $cantidad documentos esperando tu revisión.", "pendientes")
    }

    fun textoPlazo(documento: Documento, hoy: LocalDate): String {
        val fecha = LocalDate.parse(documento.fechaVencimiento ?: return "")
        return when (val dias = ChronoUnit.DAYS.between(hoy, fecha)) {
            0L -> "vence hoy"
            1L -> "vence mañana"
            else -> "vence en $dias días (${formatear(documento.fechaVencimiento)})"
        }
    }

    private fun formatear(iso: String?): String = iso?.let(Validaciones::formatearFecha).orEmpty()
}
