package cl.duoc.evaluacion2.remote

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object ApiClient {

    // ELIGE UNA (deja solo una sin "//" al inicio):

    // 1) Emulador SIN adb reverse
    // private const val BASE_URL = "http://10.0.2.2:8080/"

    // 2) Emulador o teléfono por USB CON "adb reverse tcp:8080 tcp:8080"
    private const val BASE_URL = "http://localhost:8080/"

    // 3) Teléfono real por WiFi: IP de tu PC (se ve con ipconfig),
    //    mismo WiFi para PC y teléfono
    // private const val BASE_URL = "http://192.168.1.50:8080/"

    @Volatile
    var token: String? = null

    private val cliente = OkHttpClient.Builder()
        .addInterceptor { cadena ->
            val peticion = cadena.request().newBuilder().apply {
                token?.let { addHeader("Authorization", "Bearer $it") }
            }.build()
            cadena.proceed(peticion)
        }
        .addInterceptor(
            HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            }
        )
        .build()

    val api: ApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(cliente)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }
}