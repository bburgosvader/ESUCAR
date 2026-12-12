package cl.esucar.tutor.data.remote

import com.google.gson.JsonParser
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.IOException
import java.net.SocketTimeoutException
import java.util.concurrent.TimeUnit

/**
 * Construye los clientes Retrofit. Los microservicios propios reciben el token JWT
 * en la cabecera Authorization; la API externa usa un cliente aparte, sin token.
 */
class ApiClient(
    private val usuariosUrl: String,
    private val avancesUrl: String,
    private val externaUrl: String = FERIADOS_URL,
    private val token: () -> String?,
) {
    private val autenticacion = Interceptor { chain ->
        val original = chain.request()
        val valor = token()
        chain.proceed(
            if (valor.isNullOrBlank()) original
            else original.newBuilder().header("Authorization", "Bearer $valor").build()
        )
    }
    private fun cliente(conToken: Boolean) = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .apply { if (conToken) addInterceptor(autenticacion) }
        .build()
    private val clientePropio by lazy { cliente(conToken = true) }
    private val clienteExterno by lazy { cliente(conToken = false) }
    private fun retrofit(url: String, http: OkHttpClient) = Retrofit.Builder()
        .baseUrl(url).client(http).addConverterFactory(GsonConverterFactory.create()).build()

    /** usuarios-service (con token). */
    val usuarios: UsuariosApi by lazy { retrofit(usuariosUrl, clientePropio).create(UsuariosApi::class.java) }
    /** avances-service (con token). */
    val avances: AvancesApi by lazy { retrofit(avancesUrl, clientePropio).create(AvancesApi::class.java) }
    /** API externa pública (sin token): feriados de Chile. */
    val feriados: FeriadosApi by lazy { retrofit(externaUrl, clienteExterno).create(FeriadosApi::class.java) }

    companion object {
        const val FERIADOS_URL = "https://date.nager.at/"
    }
}

/** Traduce errores de red y del backend a mensajes para la interfaz. */
object ApiErrors {
    fun mensaje(error: Throwable): String = when (error) {
        is HttpException -> extraer(runCatching { error.response()?.errorBody()?.string() }.getOrNull())
            ?: "El servidor respondió con error ${error.code()}."
        is SocketTimeoutException -> "El servidor tardó demasiado en responder. Inténtalo nuevamente."
        is IOException -> "No se pudo conectar con el servidor. Revisa tu conexión y que el backend esté encendido."
        else -> error.message ?: "Ocurrió un error inesperado."
    }

    /** Lee el campo "error" del JSON que devuelven los microservicios. */
    fun extraer(json: String?): String? = runCatching {
        JsonParser.parseString(json).asJsonObject.get("error").asString
    }.getOrNull()?.takeIf { it.isNotBlank() }
}
