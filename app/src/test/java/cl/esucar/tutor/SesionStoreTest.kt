package cl.esucar.tutor

import android.content.Context
import cl.esucar.tutor.data.local.SesionStore
import cl.esucar.tutor.domain.model.Coordinador
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SesionStoreTest {
    private val context get() = RuntimeEnvironment.getApplication()

    @Test fun guardaYRecuperaElUsuarioConSuRol() {
        val store = SesionStore(context)
        assertNull(store.usuario)
        assertEquals("tutor_v1", store.dataFile)
        assertTrue(store.guardar("jwt", Coordinador(7, "Luis", "luis@esucar.cl")))
        val leido = SesionStore(context).usuario
        assertTrue(leido is Coordinador)
        assertEquals("luis@esucar.cl", SesionStore(context).email)
        assertEquals("tutor_user_7", SesionStore(context).dataFile)
        assertEquals("jwt", store.token)
        store.cerrar()
        assertNull(SesionStore(context).usuario)
    }

    @Test fun rolDesconocidoInvalidaLaSesion() {
        SesionStore(context).guardar("jwt", Coordinador(7, "Luis", "luis@esucar.cl"))
        context.getSharedPreferences(SesionStore.ARCHIVO, Context.MODE_PRIVATE).edit().putString("rol", "JEFE").commit()
        assertNull(SesionStore(context).usuario)
    }
}
