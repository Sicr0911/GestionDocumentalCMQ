package cl.duoc.cmqdocs.viewmodel

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.ResolverStyle

/**
 * Reglas de validación reutilizables. Son funciones Kotlin puras (sin Compose ni Android),
 * por lo que se pueden probar con pruebas unitarias.
 * Cada función devuelve null si el valor es válido, o el mensaje de error a mostrar.
 */
object Validaciones {

    private val regexCorreo = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    // STRICT + "uuuu" rechaza fechas imposibles como 31/02/2026
    private val formatoFecha = DateTimeFormatter.ofPattern("dd/MM/uuuu")
        .withResolverStyle(ResolverStyle.STRICT)

    val extensionesPermitidas = setOf("pdf", "jpg", "jpeg", "png")

    fun correo(valor: String): String? = when {
        valor.isBlank() -> "El correo es obligatorio"
        !regexCorreo.matches(valor.trim()) -> "Ingresa un correo válido, por ejemplo nombre@dominio.cl"
        else -> null
    }

    fun clave(valor: String): String? = when {
        valor.isEmpty() -> "La contraseña es obligatoria"
        valor.length < 8 -> "La contraseña tiene al menos 8 caracteres"
        else -> null
    }

    fun titulo(valor: String): String? = when {
        valor.isBlank() -> "El título es obligatorio"
        valor.trim().length < 3 -> "Usa al menos 3 caracteres"
        valor.trim().length > 80 -> "Usa máximo 80 caracteres"
        else -> null
    }

    fun archivo(nombreArchivo: String?): String? {
        if (nombreArchivo.isNullOrBlank()) return "Adjunta un archivo o captura el documento con la cámara"
        val extension = nombreArchivo.substringAfterLast('.', "").lowercase()
        return if (extension !in extensionesPermitidas) "Formato no permitido. Usa PDF, JPG o PNG" else null
    }

    fun parsearFecha(texto: String): LocalDate? =
        try {
            LocalDate.parse(texto.trim(), formatoFecha)
        } catch (e: DateTimeParseException) {
            null
        }

    /** Convierte una fecha ISO (yyyy-MM-dd) al formato que usa el formulario (dd/MM/aaaa). */
    fun formatearFecha(iso: String): String = LocalDate.parse(iso).format(formatoFecha)

    /** Regla de negocio: no se aceptan documentos que ya están vencidos. */
    fun fechaVencimiento(texto: String, obligatoria: Boolean, hoy: LocalDate = LocalDate.now()): String? {
        if (texto.isBlank()) {
            return if (obligatoria) "Este tipo de documento requiere fecha de vencimiento" else null
        }
        val fecha = parsearFecha(texto) ?: return "Usa el formato dd/mm/aaaa, por ejemplo 31/12/2026"
        return if (fecha.isBefore(hoy)) "No se pueden cargar documentos ya vencidos" else null
    }

    /** Plazo en días hábiles para calcular un vencimiento: número entero entre 1 y 60. */
    fun diasHabiles(texto: String): String? {
        if (texto.isBlank()) return "Indica la cantidad de días hábiles"
        val dias = texto.trim().toIntOrNull() ?: return "Ingresa solo números"
        return if (dias < 1 || dias > 60) "Usa un plazo entre 1 y 60 días hábiles" else null
    }

    fun motivoRechazo(valor: String): String? = when {
        valor.isBlank() -> "Indica el motivo para que el funcionario pueda corregirlo"
        valor.trim().length < 10 -> "Describe el motivo con al menos 10 caracteres"
        else -> null
    }
}
