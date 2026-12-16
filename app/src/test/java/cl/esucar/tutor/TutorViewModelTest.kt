package cl.esucar.tutor

import cl.esucar.tutor.data.local.Catalog
import cl.esucar.tutor.domain.model.*
import cl.esucar.tutor.domain.validacion.*
import cl.esucar.tutor.domain.repository.*
import cl.esucar.tutor.ui.navegacion.*
import cl.esucar.tutor.ui.components.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import cl.esucar.tutor.data.repository.AvancesRepository
import cl.esucar.tutor.data.repository.FeriadosRepository
import java.time.LocalDate

class MemoryStore : TutorStore {
    override var role=Role.STUDENT
    override var name="Estudiante"
    override var endpoint=""
    override var reminders=false
    override val syncTime="Sin actualizaciones"
    private val progresses=mutableMapOf<String,Progress>()
    private val formats=mutableMapOf<String,String>()
    private val rubrics=mutableMapOf<String,String>()
    override fun progress(stage: Stage)=progresses.getOrPut(stage.id) { Progress(date=LocalDate.of(2026,12,1)) }
    override fun save(stage: Stage,progress: Progress) { progresses[stage.id]=progress }
    override fun format(stage: Stage)=formats[stage.id] ?: stage.format
    override fun rubric(stage: Stage)=rubrics[stage.id] ?: stage.rubric.joinToString("\n")
    override fun setGuidelines(stage: Stage,format: String,rubric: String) { formats[stage.id]=format; rubrics[stage.id]=rubric }
    override fun faqs()=Catalog.faqs
}

class TutorViewModelTest {
    @get:Rule val main=MainDispatcherRule()
    private val store=MemoryStore()
    private val servidor=FakeAvancesGateway("Ana")
    private val cache=MemoryBitacora()
    private val repo=AvancesRepository({ servidor },cache)
    private val feriados=FakeFeriadosGateway()
    private val feriadosRepo=FeriadosRepository { feriados }
    private val vm by lazy { TutorViewModel(store,repo,feriadosRepo,main.dispatcher) }
    private val stage=Catalog.stages.first()
    @Test fun permisosDependenDelRolDeLaSesion() {
        assertTrue(vm.usuario is Estudiante)
        store.role=Role.COORDINATOR
        assertTrue(vm.usuario is Coordinador)
        assertTrue(vm.usuario.revisaHitos)
        store.role=Role.ADMIN
        vm.edit("date_${stage.id}",FieldKind.DATE,"2026-12-20")
        assertFalse(vm.changeDate(stage))
        assertFalse(vm.transition(stage,DeliveryStatus.IN_PROGRESS))
    }
    @Test fun incompleteChecklistCannotBeSubmitted() {
        assertTrue(vm.transition(stage,DeliveryStatus.IN_PROGRESS))
        assertFalse(vm.transition(stage,DeliveryStatus.SUBMITTED))
        assertTrue(vm.ui.errors.containsKey("delivery"))
        stage.steps.indices.forEach { vm.check(stage,it,true) }
        assertTrue(vm.transition(stage,DeliveryStatus.SUBMITTED))
    }
    @Test fun submittedWorkCannotBeMutatedByStudent() {
        store.save(stage,store.progress(stage).copy(status=DeliveryStatus.SUBMITTED))
        vm.saveNotes(stage,"Cambiar después del envío")
        vm.check(stage,0,true)
        assertEquals("",store.progress(stage).notes)
        assertTrue(store.progress(stage).checked.isEmpty())
        assertFalse(vm.attach(stage,"content://documents/42"))
    }
    @Test fun correctionRequiresExplanationAndUpdatesProgress() {
        store.save(stage,store.progress(stage).copy(status=DeliveryStatus.SUBMITTED))
        store.role=Role.TEACHER
        assertFalse(vm.transition(stage,DeliveryStatus.IN_PROGRESS))
        assertTrue(vm.ui.errors.containsKey("feedback_${stage.id}"))
        vm.saveFeedback(stage,"Delimita la población y el período de estudio.")
        assertTrue(vm.transition(stage,DeliveryStatus.IN_PROGRESS))
        assertEquals(DeliveryStatus.IN_PROGRESS,store.progress(stage).status)
    }
    @Test fun bitacoraCrudContraElServidorYSoloEstudianteEscribe() {
        vm.edit("avance_${stage.id}",FieldKind.AVANCE,"ok")
        assertFalse(vm.agregarAvance(stage))
        assertTrue(vm.ui.errors.containsKey("avance_${stage.id}"))
        assertTrue(servidor.avances.isEmpty())
        vm.edit("avance_${stage.id}",FieldKind.AVANCE,"  Redacté el planteamiento del problema  ")
        assertTrue(vm.agregarAvance(stage))
        assertEquals("Redacté el planteamiento del problema",servidor.avances.single().texto)
        assertEquals("Redacté el planteamiento del problema",vm.avances(stage).single().texto)
        assertEquals(1,cache.listar(stage.id).size)
        assertEquals("",vm.draft("avance_${stage.id}",""))
        // Editar (U del CRUD)
        vm.iniciarEdicion(vm.avances(stage).single())
        vm.edit(TutorViewModel.EDITAR,FieldKind.AVANCE,"Texto corregido")
        assertTrue(vm.guardarEdicion(stage))
        assertNull(vm.ui.editandoAvance)
        assertEquals("Texto corregido",vm.avances(stage).single().texto)
        val id=vm.avances(stage).single().id
        // Un docente no puede escribir en la bitácora del estudiante
        store.role=Role.TEACHER
        vm.edit("avance_${stage.id}",FieldKind.AVANCE,"Avance escrito por docente")
        assertFalse(vm.agregarAvance(stage))
        assertFalse(vm.eliminarAvance(stage,id))
        store.role=Role.STUDENT
        assertTrue(vm.eliminarAvance(stage,id))
        assertTrue(vm.avances(stage).isEmpty())
        assertTrue(servidor.avances.isEmpty())
    }
    @Test fun sinConexionSeMuestraLaCopiaLocal() {
        vm.edit("avance_${stage.id}",FieldKind.AVANCE,"Avance guardado con red")
        vm.agregarAvance(stage)
        servidor.sinConexion=true
        vm.cargarAvances(stage,forzar=true)
        assertTrue(vm.ui.sinConexion)
        assertEquals("Avance guardado con red",vm.avances(stage).single().texto)
        vm.edit("avance_${stage.id}",FieldKind.AVANCE,"Sin red no se guarda")
        vm.agregarAvance(stage)
        assertEquals(1,cache.listar(stage.id).size)
        assertTrue(vm.ui.message.contains("No se pudo conectar"))
    }
    @Test fun envioDeHitoPasaPorElServidorYLaRevisionSeSincroniza() {
        assertTrue(vm.transition(stage,DeliveryStatus.IN_PROGRESS))
        stage.steps.indices.forEach { vm.check(stage,it,true) }
        assertTrue(vm.transition(stage,DeliveryStatus.SUBMITTED))
        assertEquals(DeliveryStatus.SUBMITTED,store.progress(stage).status)
        val entrega=servidor.entregas.single()
        assertEquals(stage.id,entrega.etapa)
        kotlinx.coroutines.runBlocking { servidor.revisarEntrega(entrega.id,DeliveryStatus.IN_PROGRESS,"Delimita la población.") }
        vm.sincronizarEntregas(forzar=true)
        assertEquals(DeliveryStatus.IN_PROGRESS,store.progress(stage).status)
        assertEquals("Delimita la población.",store.progress(stage).feedback)
    }
    @Test fun envioSinConexionNoMarcaEnviado() {
        vm.transition(stage,DeliveryStatus.IN_PROGRESS)
        stage.steps.indices.forEach { vm.check(stage,it,true) }
        servidor.sinConexion=true
        vm.transition(stage,DeliveryStatus.SUBMITTED)
        assertEquals(DeliveryStatus.IN_PROGRESS,store.progress(stage).status)
        assertTrue(vm.ui.message.startsWith("No se registró el envío"))
    }
    @Test fun invalidDraftSurvivesNavigationWithoutOverwritingValidData() {
        vm.saveNotes(stage,"Nota válida")
        vm.saveNotes(stage,"x".repeat(2001))
        vm.navigate("Ajustes"); vm.navigate("Guía",stage.id)
        assertEquals(2001,vm.draft("notes_${stage.id}","").length)
        assertEquals("Nota válida",store.progress(stage).notes)
    }
    @Test fun stateCanBeRestoredAfterProcessRecreation() {
        vm.navigate("Guía",stage.id)
        vm.edit("notes_${stage.id}",FieldKind.NOTES,"Nota sin guardar")
        val recreated=TutorViewModel(store,repo,feriadosRepo,main.dispatcher)
        recreated.restore(vm.ui)
        assertEquals(stage.id,recreated.ui.selected)
        assertEquals("Nota sin guardar",recreated.draft("notes_${stage.id}",""))
    }
    @Test fun dateAndRubricRequireTeacherAndValidFields() {
        vm.edit("date_${stage.id}",FieldKind.DATE,"2026-12-20")
        assertFalse(vm.changeDate(stage))
        store.role=Role.TEACHER
        assertTrue(vm.changeDate(stage))
        assertEquals(LocalDate.of(2026,12,20),store.progress(stage).date)
        vm.edit("rubric_${stage.id}",FieldKind.RUBRIC,"")
        assertFalse(vm.saveGuidelines(stage))
    }
    @Test fun approvalReflectsInDashboardAndPersistence() {
        store.save(stage,store.progress(stage).copy(status=DeliveryStatus.SUBMITTED))
        store.role=Role.TEACHER
        assertTrue(vm.transition(stage,DeliveryStatus.APPROVED))
        assertEquals(1,vm.approved)
        assertEquals(1,TutorViewModel(store,repo,feriadosRepo,main.dispatcher).approved)
    }
    @Test fun feriadosSeCarganUnaVezYAvisanSiLaEntregaCaeEnFeriado() {
        vm.cargarFeriados(LocalDate.of(2026,12,10))
        assertEquals(listOf("Navidad","Año Nuevo","Independencia Nacional"),vm.ui.proximosFeriados.map { it.nombre })
        assertNull(vm.feriadoEnEntrega(stage))
        store.save(stage,store.progress(stage).copy(date=LocalDate.of(2026,12,25)))
        assertEquals("Navidad",vm.feriadoEnEntrega(stage)?.nombre)
        val consultas=feriados.consultas
        vm.cargarFeriados(LocalDate.of(2026,12,10))
        assertEquals(consultas,feriados.consultas)
    }
    @Test fun errorDeLaApiExternaSeMuestraYSePuedeReintentar() {
        feriados.sinConexion=true
        vm.cargarFeriados()
        assertTrue(vm.ui.feriadosError.isNotBlank())
        feriados.sinConexion=false
        vm.reintentarFeriados()
        assertEquals("",vm.ui.feriadosError)
        assertTrue(vm.ui.proximosFeriados.isNotEmpty())
    }
    @Test fun busquedaYFiltrosDeConsultas() {
        vm.setQuery("metodologia")
        assertTrue(vm.searchResults().isNotEmpty())
        vm.setQuery("x".repeat(121))
        assertTrue(vm.searchResults().isEmpty())
        vm.setQuery("")
        vm.setCategory("Inexistente")
        assertTrue(vm.searchResults().isEmpty())
        vm.setCourse(2)
        assertEquals(2,vm.ui.course)
    }
    @Test fun fuenteRemotaDeContenidosSeValidaYSincroniza() {
        vm.edit("endpoint",FieldKind.ENDPOINT,"http://inseguro.cl")
        assertFalse(vm.saveEndpoint())
        vm.synchronize { "no debería llamarse" }
        assertTrue(vm.ui.message.contains("Guarda primero"))
        vm.edit("endpoint",FieldKind.ENDPOINT,"https://example.org/faq.json")
        assertTrue(vm.saveEndpoint())
        assertEquals("https://example.org/faq.json",store.endpoint)
        vm.synchronize { "Preguntas actualizadas" }
        assertEquals("Preguntas actualizadas",vm.ui.syncMessage)
        vm.synchronize { throw IllegalStateException("caída") }
        assertTrue(vm.ui.syncMessage.startsWith("No se pudo actualizar"))
        assertFalse(vm.ui.busy)
    }
    @Test fun resumenDelInicio() {
        assertEquals(0,vm.approved)
        assertEquals(stage.id,vm.next?.id)
        // El próximo paso sigue el orden de las asignaturas aunque un hito posterior tenga una fecha más cercana.
        val posterior=Catalog.stages.last()
        store.save(posterior,store.progress(posterior).copy(date=LocalDate.of(2026,1,1)))
        assertEquals(Catalog.stages.first().id,vm.next?.id)
        assertTrue(vm.overdue>=0)
        assertEquals(store.syncTime,vm.syncTime)
        assertFalse(vm.reminders)
        assertEquals(Catalog.stages.size,vm.stages.size)
        vm.message("Hola")
        assertEquals("Hola",vm.ui.message)
        vm.resetSession()
        assertEquals("Inicio",vm.ui.page)
    }
    @Test fun deniedNotificationPermissionDisablesPreference() {
        vm.setReminders(true)
        vm.permissionResult(false)
        assertFalse(store.reminders)
    }
    @Test fun backReturnsToListThenHome() {
        vm.navigate("Guía",stage.id)
        assertTrue(vm.back()); assertEquals("Guía",vm.ui.page); assertNull(vm.ui.selected)
        assertTrue(vm.back()); assertEquals("Inicio",vm.ui.page)
        assertFalse(vm.back())
    }
}
