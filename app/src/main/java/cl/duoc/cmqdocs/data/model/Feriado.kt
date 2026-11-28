package cl.duoc.cmqdocs.data.model

/**
 * Feriado legal de Chile, tal como lo entrega GET /PublicHolidays/{anio}/CL.
 *
 * Ejemplo de JSON real:
 * {"date":"2026-01-01","localName":"Año Nuevo","name":"New Year's Day","countryCode":"CL",
 *  "fixed":false,"global":true,"counties":null,"launchYear":null,"types":["Public"]}
 *
 * Solo se declaran los campos que usa la app; Gson ignora el resto.
 * Los nombres coinciden con las claves del JSON, por eso no se necesita @SerializedName.
 */
data class Feriado(
    /** Fecha en formato ISO (aaaa-mm-dd). */
    val date: String,
    /** Nombre en español, por ejemplo "Fiestas Patrias". */
    val localName: String,
    /** true = feriado nacional; false = solo en algunas regiones. */
    val global: Boolean
)
