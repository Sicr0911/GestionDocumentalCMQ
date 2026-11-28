package cl.duoc.cmqdocs.viewmodel

import cl.duoc.cmqdocs.data.model.Feriado
import java.time.DayOfWeek
import java.time.LocalDate

/**
 * Reglas de plazos de entrega de documentos. Funciones puras (sin Android),
 * probadas en PlazosTest.
 */
object Plazos {

    /** Convierte la lista recibida desde la API en un conjunto de fechas. */
    fun fechasDe(feriados: List<Feriado>): Set<LocalDate> =
        feriados.map { LocalDate.parse(it.date) }.toSet()

    /** Un día es hábil si no es sábado, domingo ni feriado. */
    fun esDiaHabil(fecha: LocalDate, feriados: Set<LocalDate>): Boolean =
        fecha.dayOfWeek != DayOfWeek.SATURDAY &&
            fecha.dayOfWeek != DayOfWeek.SUNDAY &&
            fecha !in feriados

    /**
     * Fecha en que vence un plazo de [dias] días hábiles contado desde el día siguiente a [desde].
     * Ejemplo: recibido el viernes con plazo 1 → vence el lunes (si no es feriado).
     */
    fun sumarDiasHabiles(desde: LocalDate, dias: Int, feriados: Set<LocalDate>): LocalDate {
        require(dias >= 1) { "El plazo debe ser de al menos 1 día hábil" }
        var fecha = desde
        var contados = 0
        while (contados < dias) {
            fecha = fecha.plusDays(1)
            if (esDiaHabil(fecha, feriados)) contados++
        }
        return fecha
    }

    /** Primer feriado igual o posterior a [hoy], o null si no quedan en la lista. */
    fun proximoFeriado(feriados: List<Feriado>, hoy: LocalDate): Feriado? =
        feriados
            .filter { !LocalDate.parse(it.date).isBefore(hoy) }
            .minByOrNull { it.date }
}
