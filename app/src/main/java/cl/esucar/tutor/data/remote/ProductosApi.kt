package cl.esucar.tutor.data.remote

import org.json.JSONArray
import java.net.URL
import javax.net.ssl.HttpsURLConnection

/** Producto de la API de demostración (datos ficticios, sin relación con ESUCAR). */
data class Producto(
    val id: Int,
    val nombre: String,
    val descripcion: String,
    val precio: Int,
    val categoria: String,
    val stock: Int,
)

/** Cliente mínimo para demostrar el consumo de una API REST externa. Llamar fuera del hilo principal. */
object ProductosApi {
    const val URL_PRODUCTOS = "https://nora-core.tech-solutions.cl/api/demo/mobile/productos"

    fun obtener(): List<Producto> {
        val connection = URL(URL_PRODUCTOS).openConnection() as HttpsURLConnection
        try {
            connection.connectTimeout = 10000
            connection.readTimeout = 10000
            connection.setRequestProperty("Accept", "application/json")
            require(connection.responseCode == 200) { "La API respondió HTTP ${connection.responseCode}." }
            val raw = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            return parsear(raw)
        } finally { connection.disconnect() }
    }

    fun parsear(raw: String): List<Producto> {
        val array = JSONArray(raw)
        return (0 until array.length()).map { index ->
            val item = array.getJSONObject(index)
            Producto(
                id = item.getInt("id"),
                nombre = item.getString("nombre"),
                descripcion = item.optString("descripcion"),
                precio = item.optInt("precio"),
                categoria = item.optString("categoria"),
                stock = item.optInt("stock"),
            )
        }
    }
}
