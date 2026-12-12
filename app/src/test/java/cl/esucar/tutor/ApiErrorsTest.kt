package cl.esucar.tutor

import cl.esucar.tutor.data.remote.ApiErrors
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.*
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException
import java.net.SocketTimeoutException

class ApiErrorsTest {
    private fun http(code: Int, cuerpo: String) = HttpException(Response.error<Any>(code, cuerpo.toResponseBody()))

    @Test fun usaElMensajeDelBackend() {
        assertEquals("Correo o contraseña incorrectos.", ApiErrors.mensaje(http(401, """{"error":"Correo o contraseña incorrectos."}""")))
    }
    @Test fun sinCuerpoValidoMuestraElCodigo() {
        assertEquals("El servidor respondió con error 500.", ApiErrors.mensaje(http(500, "<html>")))
        assertEquals("El servidor respondió con error 400.", ApiErrors.mensaje(http(400, """{"error":""}""")))
    }
    @Test fun erroresDeRed() {
        assertTrue(ApiErrors.mensaje(SocketTimeoutException()).contains("tardó demasiado"))
        assertTrue(ApiErrors.mensaje(IOException("x")).contains("No se pudo conectar"))
    }
    @Test fun otrosErroresUsanSuMensaje() {
        assertEquals("Revisa los campos del formulario.", ApiErrors.mensaje(IllegalArgumentException("Revisa los campos del formulario.")))
        assertEquals("Ocurrió un error inesperado.", ApiErrors.mensaje(IllegalStateException()))
        assertNull(ApiErrors.extraer(null))
        assertNull(ApiErrors.extraer("[]"))
    }
}
