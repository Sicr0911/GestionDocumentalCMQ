package cl.duoc.cmqdocs.data.network

import cl.duoc.cmqdocs.data.model.Feriado
import retrofit2.http.GET
import retrofit2.http.Path

/**
 * API pública de feriados (https://date.nager.at). No requiere cuenta ni clave.
 * Base URL: https://date.nager.at/api/v3/  +  endpoint: PublicHolidays/{anio}/{pais}
 * Ejemplo: GET https://date.nager.at/api/v3/PublicHolidays/2026/CL
 */
interface FeriadosApiService {

    @GET("PublicHolidays/{anio}/{pais}")
    suspend fun obtenerFeriados(
        @Path("anio") anio: Int,
        @Path("pais") pais: String = "CL"
    ): List<Feriado>
}
