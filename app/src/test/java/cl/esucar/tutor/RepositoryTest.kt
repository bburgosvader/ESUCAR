package cl.esucar.tutor

import cl.esucar.tutor.data.local.Catalog
import cl.esucar.tutor.data.repository.Repository
import cl.esucar.tutor.domain.model.DeliveryStatus
import cl.esucar.tutor.domain.model.Role
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Almacenamiento LOCAL por cuenta (SharedPreferences). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RepositoryTest {
    private val context get() = RuntimeEnvironment.getApplication()

    @Test fun rolYNombreVienenDeLaSesion() {
        TestApp.preparar()
        assertEquals(Role.STUDENT, Repository(context).role)
        assertEquals("Estudiante", Repository(context).name)
        TestApp.iniciarSesion("Luisa Coordinadora", "luisa@esucar.cl", Role.COORDINATOR)
        assertEquals(Role.COORDINATOR, Repository(context).role)
        assertEquals("Luisa Coordinadora", Repository(context).name)
    }

    @Test fun preferenciasYPautaPersisten() {
        val repo = Repository(context, "prueba_local")
        val stage = Catalog.stages[1]
        repo.endpoint = "https://example.org/faq.json"
        repo.reminders = true
        repo.setGuidelines(stage, "Formato APA séptima edición", "Criterio uno\nCriterio dos")
        val otra = Repository(context, "prueba_local")
        assertEquals("https://example.org/faq.json", otra.endpoint)
        assertTrue(otra.reminders)
        assertEquals("Formato APA séptima edición", otra.format(stage))
        assertEquals("Criterio uno\nCriterio dos", otra.rubric(stage))
        assertEquals("Sin actualizaciones remotas", otra.syncTime)
        assertEquals(Catalog.faqs.size, otra.faqs().size)
    }

    @Test fun progresoPorDefectoYGuardado() {
        val repo = Repository(context, "prueba_progreso")
        val stage = Catalog.stages.first()
        val inicial = repo.progress(stage)
        assertEquals(DeliveryStatus.NOT_STARTED, inicial.status)
        // Sin progreso guardado, la fecha es la oficial del calendario académico.
        assertEquals(stage.deadline, inicial.date)
        repo.save(stage, inicial.copy(status = DeliveryStatus.IN_PROGRESS, checked = setOf(0, 1), attachment = "content://doc/1", feedback = "Bien"))
        val leido = Repository(context, "prueba_progreso").progress(stage)
        assertEquals(DeliveryStatus.IN_PROGRESS, leido.status)
        assertEquals(setOf(0, 1), leido.checked)
        assertEquals("content://doc/1", leido.attachment)
        assertEquals("Bien", leido.feedback)
        assertEquals(inicial.date, leido.date)
        repo.cacheFaqs("""{"faqs":[{"question":"¿Pregunta?","category":"Pruebas","answer":"Respuesta"}]}""")
        assertNotEquals("Sin actualizaciones remotas", repo.syncTime)
        assertTrue(runCatching { Repository.decodeFaqs("""{"faqs":[]}""") }.isFailure)
    }
}
