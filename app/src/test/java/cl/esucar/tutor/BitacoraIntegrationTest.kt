package cl.esucar.tutor

import cl.esucar.tutor.data.repository.BitacoraRepository
import cl.esucar.tutor.domain.model.Avance
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Caché SQLite real de la bitácora (Robolectric). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk=[35])
class BitacoraIntegrationTest {
    private val context get()=RuntimeEnvironment.getApplication()

    @Test fun reemplazaPorEtapaGuardaYElimina() {
        val repo=BitacoraRepository(context,"cuenta_a")
        repo.reemplazar("problema",listOf(Avance(1,"problema","Primer avance",1_000),Avance(2,"problema","Segundo avance",2_000,"Ana","Bien","Profe")))
        repo.guardar(Avance(3,"marco","No debe aparecer",3_000))
        // Una instancia nueva lee el mismo archivo: los datos persisten.
        val avances=BitacoraRepository(context,"cuenta_a").listar("problema")
        assertEquals(listOf("Segundo avance","Primer avance"),avances.map { it.texto })
        assertEquals("Bien",avances.first().comentario)
        assertTrue(avances.first().revisado)
        // guardar con el mismo id actualiza
        repo.guardar(Avance(1,"problema","Primer avance editado",1_000))
        assertEquals("Primer avance editado",repo.listar("problema").last().texto)
        // reemplazar descarta lo que el servidor ya no tiene
        repo.reemplazar("problema",listOf(Avance(2,"problema","Segundo avance",2_000)))
        assertEquals(listOf(2L),repo.listar("problema").map { it.id })
        assertTrue(repo.eliminar(2)); assertFalse(repo.eliminar(2))
        assertEquals(1,repo.listar("marco").size)
    }

    @Test fun cadaCuentaTieneSuPropiaBase() {
        BitacoraRepository(context,"cuenta_b").guardar(Avance(1,"problema","Avance de B",1))
        assertTrue(BitacoraRepository(context,"cuenta_c").listar("problema").isEmpty())
    }

    @Test fun textoConComillasNoRompeLaConsulta() {
        val repo=BitacoraRepository(context,"cuenta_d")
        repo.guardar(Avance(1,"x' OR '1'='1","Texto con 'comillas'; DROP TABLE avances;",1))
        assertTrue(repo.listar("problema").isEmpty())
        assertEquals("Texto con 'comillas'; DROP TABLE avances;",repo.listar("x' OR '1'='1").single().texto)
    }
}
