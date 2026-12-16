package cl.esucar.tutor

import cl.esucar.tutor.data.repository.BitacoraRepository
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** CRUD contra SQLite real (Robolectric). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk=[35])
class BitacoraIntegrationTest {
    private val context get()=RuntimeEnvironment.getApplication()

    @Test fun guardaListaPorEtapaYElimina() {
        var ahora=1_000L
        val repo=BitacoraRepository(context,"cuenta_a") { ahora }
        val primero=repo.agregar("tt1-proyecto","  Primer avance  ")
        ahora=2_000L
        repo.agregar("tt1-proyecto","Segundo avance")
        repo.agregar("otra-etapa","No debe aparecer")
        // Una instancia nueva lee el mismo archivo: los datos persisten.
        val avances=BitacoraRepository(context,"cuenta_a").listar("tt1-proyecto")
        assertEquals(listOf("Segundo avance","Primer avance"),avances.map { it.texto })
        assertTrue(repo.eliminar(primero))
        assertFalse(repo.eliminar(primero))
        assertEquals(listOf("Segundo avance"),repo.listar("tt1-proyecto").map { it.texto })
    }

    @Test fun cadaCuentaTieneSuPropiaBase() {
        BitacoraRepository(context,"cuenta_b").agregar("tt1-proyecto","Avance de B")
        assertTrue(BitacoraRepository(context,"cuenta_c").listar("tt1-proyecto").isEmpty())
    }

    @Test fun textoConComillasNoRompeLaConsulta() {
        val repo=BitacoraRepository(context,"cuenta_d")
        repo.agregar("x' OR '1'='1","Texto con 'comillas'; DROP TABLE avances;")
        assertTrue(repo.listar("tt1-proyecto").isEmpty())
        assertEquals("Texto con 'comillas'; DROP TABLE avances;",repo.listar("x' OR '1'='1").single().texto)
    }
}
