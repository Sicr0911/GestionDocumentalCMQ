package cl.duoc.cmqdocs.data.network

import android.content.Context
import cl.duoc.cmqdocs.BuildConfig
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/** Configura la conexión HTTP. Solo el Repository usa [apiService]. */
object RetrofitClient {

    // BASIC registra método, URL y código, pero no cuerpos ni headers:
    // así los datos personales y el token no quedan en Logcat.
    private val logging = HttpLoggingInterceptor().apply {
        level = if (BuildConfig.DEBUG) {
            HttpLoggingInterceptor.Level.BASIC
        } else {
            HttpLoggingInterceptor.Level.NONE
        }
    }

    /** Qué hacer si el backend rechaza el token de la sesión. Lo asigna RepositoryProvider. */
    @Volatile
    var alRechazarToken: (encabezado: String) -> Unit = {}

    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(TokenRechazadoInterceptor { alRechazarToken(it) })
        .addInterceptor(logging)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private val retrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(BuildConfig.API_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    /**
     * API pública real de feriados. Siempre usa la red (no depende de USE_FAKE_API).
     * La Base URL debe terminar en "/".
     */
    val feriadosApi: FeriadosApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BuildConfig.FERIADOS_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(FeriadosApiService::class.java)
    }

    /** Mientras no exista backend, USE_FAKE_API = true (app/build.gradle.kts) usa datos ficticios. */
    fun crear(context: Context): ApiService =
        if (BuildConfig.USE_FAKE_API) {
            FakeApiService(context.applicationContext)
        } else {
            retrofit.create(ApiService::class.java)
        }

    /** Documentos y auditoría en el servidor. null con la API simulada: entonces se usa solo Room. */
    fun crearBackend(): BackendApiService? =
        if (BuildConfig.USE_FAKE_API) null else retrofit.create(BackendApiService::class.java)
}
