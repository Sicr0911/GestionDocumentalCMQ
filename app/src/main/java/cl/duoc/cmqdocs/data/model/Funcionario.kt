package cl.duoc.cmqdocs.data.model

enum class TipoContrato(val etiqueta: String) {
    PLANTA("Planta"),
    PLAZO_FIJO("Plazo fijo"),
    HONORARIOS("Honorarios")
}

/** Funcionario del Área Salud. En el MVP todos los datos son ficticios. */
data class Funcionario(
    val id: Int,
    val rut: String,
    val nombre: String,
    val cargo: String,
    val profesion: String,
    val centroSalud: String,
    val tipoContrato: TipoContrato,
    /** Formato ISO yyyy-MM-dd */
    val fechaIngreso: String,
    val activo: Boolean
)
