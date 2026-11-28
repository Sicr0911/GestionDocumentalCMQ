package cl.duoc.cmqdocs.data.repository

import cl.duoc.cmqdocs.data.model.Feriado
import cl.duoc.cmqdocs.data.network.FeriadosApiService

/**
 * Obtiene los feriados desde la API pública real.
 * Recibe el ApiService por constructor para poder reemplazarlo por un mock en las pruebas.
 */
class FeriadoRepository(private val api: FeriadosApiService) {

    /** Solo feriados nacionales, ordenados por fecha. Los errores llegan como Result.failure. */
    suspend fun obtenerFeriados(anio: Int): Result<List<Feriado>> =
        llamarApi {
            api.obtenerFeriados(anio)
                .filter { it.global }
                .sortedBy { it.date }
        }
}
