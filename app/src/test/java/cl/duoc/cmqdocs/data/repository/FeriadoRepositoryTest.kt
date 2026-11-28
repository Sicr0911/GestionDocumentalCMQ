package cl.duoc.cmqdocs.data.repository

import cl.duoc.cmqdocs.data.model.Feriado
import cl.duoc.cmqdocs.data.network.FeriadosApiService
import kotlinx.coroutines.runBlocking
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.times
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

/**
 * Pruebas del Repository con Mockito: el FeriadosApiService es un mock,
 * así la prueba no usa Internet real y su resultado es predecible.
 */
class FeriadoRepositoryTest {

    private val api = mock<FeriadosApiService>()
    private val repository = FeriadoRepository(api)

    @Test
    fun respuestaExitosa_filtraRegionalesYOrdenaPorFecha() = runBlocking<Unit> {
        // Arrange: la API simulada responde desordenado y con un feriado regional
        whenever(api.obtenerFeriados(2026, "CL")).thenReturn(
            listOf(
                Feriado("2026-12-25", "Navidad", true),
                Feriado("2026-06-07", "Asalto y Toma del Morro de Arica", false),
                Feriado("2026-01-01", "Año Nuevo", true)
            )
        )

        // Act
        val resultado = repository.obtenerFeriados(2026)

        // Assert
        assertTrue(resultado.isSuccess)
        assertEquals(listOf("Año Nuevo", "Navidad"), resultado.getOrThrow().map { it.localName })
        verify(api, times(1)).obtenerFeriados(2026, "CL")
    }

    @Test
    fun sinInternet_devuelveSinConexionException() = runBlocking<Unit> {
        // IOException es lo que lanza Retrofit cuando no hay red
        whenever(api.obtenerFeriados(any(), any())).thenAnswer { throw IOException("sin red") }

        val resultado = repository.obtenerFeriados(2026)

        assertTrue(resultado.exceptionOrNull() is SinConexionException)
    }

    @Test
    fun error404_devuelveMensajeEntendible() = runBlocking<Unit> {
        val respuesta404 = Response.error<List<Feriado>>(404, "".toResponseBody())
        whenever(api.obtenerFeriados(any(), any())).thenAnswer { throw HttpException(respuesta404) }

        val resultado = repository.obtenerFeriados(2026)

        assertEquals("No se encontró la información solicitada.", resultado.exceptionOrNull()?.message)
    }
}
