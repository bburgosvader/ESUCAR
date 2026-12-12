package cl.esucar.tutor

import cl.esucar.tutor.data.remote.ProductosApi
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ProductosApiTest {
    @Test
    fun parseaRespuestaDeLaApiDeProductos() {
        val raw = """[{"id":1,"nombre":"Audífonos Bluetooth","descripcion":"Inalámbricos.","precio":19990,"categoria":"audio","stock":12},
            {"id":4,"nombre":"Parlante portátil","precio":29990,"categoria":"audio","stock":0}]"""
        val productos = ProductosApi.parsear(raw)
        assertEquals(2, productos.size)
        assertEquals("Audífonos Bluetooth", productos[0].nombre)
        assertEquals(19990, productos[0].precio)
        assertEquals("", productos[1].descripcion)
        assertEquals(0, productos[1].stock)
    }
}
