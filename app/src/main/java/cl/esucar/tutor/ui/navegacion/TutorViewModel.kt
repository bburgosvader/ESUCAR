package cl.esucar.tutor.ui.navegacion

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.esucar.tutor.data.local.Catalog
import cl.esucar.tutor.domain.model.*
import cl.esucar.tutor.domain.validacion.*
import cl.esucar.tutor.domain.repository.*
import cl.esucar.tutor.data.remote.ApiErrors
import cl.esucar.tutor.data.repository.AvancesRepository
import cl.esucar.tutor.data.repository.FeriadosRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

data class TutorUiState(
    val page: String = "Inicio", val selected: String? = null,
    val course: Int = 0, val query: String = "", val category: String = "Todas",
    val drafts: Map<String, String> = emptyMap(), val errors: Map<String, String> = emptyMap(),
    val touched: Set<String> = emptySet(), val revision: Int = 0,
    val message: String = "", val messageId: Int = 0, val busy: Boolean = false,
    val syncMessage: String = "La actualización automática requiere una fuente HTTPS y conexión.",
    // Bitácora remota (avances-service) por etapa
    val avances: Map<String, List<Avance>> = emptyMap(), val avancesSolicitados: Set<String> = emptySet(),
    val cargandoAvances: Set<String> = emptySet(), val sinConexion: Boolean = false,
    val editandoAvance: Long? = null, val guardandoAvance: Boolean = false,
    val entregasSincronizadas: Boolean = false, val enviando: String? = null,
    // API externa de feriados
    val feriados: List<Feriado> = emptyList(), val proximosFeriados: List<Feriado> = emptyList(),
    val feriadosSolicitados: Boolean = false, val feriadosError: String = "",
)

class TutorViewModel(
    private val store: TutorStore,
    private val avancesRepo: AvancesRepository,
    private val feriadosRepo: FeriadosRepository,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {
    private val mutableState = MutableStateFlow(TutorUiState())
    val state: StateFlow<TutorUiState> = mutableState.asStateFlow()
    val ui: TutorUiState get() = state.value
    private fun update(transform: (TutorUiState) -> TutorUiState) { mutableState.value = transform(ui) }
    private fun refresh() = update { it.copy(revision = it.revision + 1) }
    fun message(text: String) = update { it.copy(message = text, messageId = it.messageId + 1) }
    val role get() = store.role
    /** Usuario actual como objeto polimórfico: la UI consulta permisos, no compara roles. */
    val usuario: Usuario get() = Usuario.crear(role, nombre = name)
    val name get() = store.name
    val endpoint get() = store.endpoint
    val reminders get() = store.reminders
    val syncTime get() = store.syncTime
    val stages get() = Catalog.stages
    val cursos get() = Catalog.cursos
    fun proximosEventos(hoy: LocalDate = LocalDate.now()) = Rules.proximosEventos(Catalog.calendario, hoy)
    val approved get() = stages.count { progress(it).status == DeliveryStatus.APPROVED }
    val overdue get() = stages.count { Rules.overdue(progress(it), LocalDate.now()) }
    /** Próximo paso: el primer hito sin aprobar en el orden del catálogo (Trabajo de Título I → II → III). */
    val next get() = stages.firstOrNull { progress(it).status != DeliveryStatus.APPROVED }
    fun progress(stage: Stage) = store.progress(stage)
    fun format(stage: Stage) = store.format(stage)
    fun rubric(stage: Stage) = store.rubric(stage)
    fun faqs() = store.faqs()
    fun searchResults() = if (ui.errors.containsKey("search")) emptyList() else faqs().filter { Rules.matches(it, ui.query, ui.category) }
    fun navigate(page: String, selected: String? = null) = update { it.copy(page=page,selected=selected,revision=it.revision+1) }
    fun resetSession() { mutableState.value=TutorUiState(revision=ui.revision+1) }
    fun back(): Boolean {
        if (ui.selected != null) navigate("Guía") else if (ui.page != "Inicio") navigate("Inicio") else return false
        return true
    }
    fun setCourse(course: Int) = update { it.copy(course=course) }
    fun setCategory(category: String) = update { it.copy(category=category) }
    fun restore(saved: TutorUiState) { if (ui.revision==0 && ui.drafts.isEmpty()) mutableState.value=saved }
    fun draft(key: String, fallback: String) = ui.drafts[key] ?: fallback
    fun edit(key: String, kind: FieldKind, text: String): Boolean {
        val error=FormValidator.validate(kind,text)
        update { it.copy(drafts=it.drafts+(key to text), touched=it.touched+key,
            errors=if(error==null) it.errors-key else it.errors+(key to error)) }
        return error==null
    }
    fun setQuery(query: String) { edit("search",FieldKind.SEARCH,query); update { it.copy(query=query) } }
    private fun editable(stage: Stage)=usuario.trabajaEtapas && progress(stage).status in listOf(DeliveryStatus.NOT_STARTED,DeliveryStatus.IN_PROGRESS)
    fun check(stage: Stage,index: Int,checked: Boolean) {
        if(!editable(stage) || index !in stage.steps.indices) return
        val current=progress(stage)
        store.save(stage,current.copy(checked=if(checked) current.checked+index else current.checked-index))
        update { it.copy(errors=it.errors-"delivery") }
    }
    fun saveNotes(stage: Stage,text: String) {
        if(editable(stage) && edit("notes_${stage.id}",FieldKind.NOTES,text)) store.save(stage,progress(stage).copy(notes=text))
    }
    // ---------- Bitácora (avances-service + caché SQLite) ----------
    fun avances(stage: Stage): List<Avance> = ui.avances[stage.id].orEmpty()
    fun cargandoAvances(stage: Stage) = stage.id in ui.cargandoAvances

    /** Pide la bitácora al servidor una vez por etapa (o de nuevo si [forzar]). Sin red, usa la caché. */
    fun cargarAvances(stage: Stage, forzar: Boolean = false) {
        if (!forzar && stage.id in ui.avancesSolicitados) return
        if (stage.id in ui.cargandoAvances) return
        update { it.copy(avancesSolicitados = it.avancesSolicitados + stage.id, cargandoAvances = it.cargandoAvances + stage.id) }
        viewModelScope.launch {
            val r = withContext(io) { runCatching { avancesRepo.listar(stage.id) } }
            update { s ->
                r.fold(
                    { lista -> s.copy(avances = s.avances + (stage.id to lista.avances), sinConexion = lista.sinConexion) },
                    { s },
                ).copy(cargandoAvances = s.cargandoAvances - stage.id, revision = s.revision + 1)
            }
            r.exceptionOrNull()?.let { message(ApiErrors.mensaje(it)) }
        }
    }

    /** Ejecuta una escritura en el servidor y vuelve a leer la bitácora de la etapa. */
    private fun escribirAvance(stage: Stage, exito: String, accion: suspend () -> Unit, despues: (TutorUiState) -> TutorUiState = { it }) {
        if (ui.guardandoAvance) return
        update { it.copy(guardandoAvance = true, revision = it.revision + 1) }
        viewModelScope.launch {
            val r = withContext(io) { runCatching { accion() } }
            update { s -> (if (r.isSuccess) despues(s) else s).copy(guardandoAvance = false) }
            message(r.exceptionOrNull()?.let { ApiErrors.mensaje(it) } ?: exito)
            if (r.isSuccess) cargarAvances(stage, forzar = true) else refresh()
        }
    }

    fun agregarAvance(stage: Stage): Boolean {
        if (!usuario.registraAvances) return false
        val key = "avance_${stage.id}"
        val texto = draft(key, "")
        if (!edit(key, FieldKind.AVANCE, texto)) return false
        escribirAvance(stage, "Avance guardado en la bitácora", { avancesRepo.crear(stage.id, texto) }) {
            it.copy(drafts = it.drafts - key, touched = it.touched - key)
        }
        return true
    }

    fun iniciarEdicion(avance: Avance) {
        if (!usuario.registraAvances || avance.revisado) return
        update { it.copy(editandoAvance = avance.id, drafts = it.drafts + (EDITAR to avance.texto), errors = it.errors - EDITAR, revision = it.revision + 1) }
    }

    fun cancelarEdicion() = update { it.copy(editandoAvance = null, drafts = it.drafts - EDITAR, errors = it.errors - EDITAR, revision = it.revision + 1) }

    fun guardarEdicion(stage: Stage): Boolean {
        val id = ui.editandoAvance ?: return false
        if (!usuario.registraAvances) return false
        val texto = draft(EDITAR, "")
        if (!edit(EDITAR, FieldKind.AVANCE, texto)) return false
        escribirAvance(stage, "Avance actualizado", { avancesRepo.editar(id, texto) }) {
            it.copy(editandoAvance = null, drafts = it.drafts - EDITAR, touched = it.touched - EDITAR)
        }
        return true
    }

    fun eliminarAvance(stage: Stage, id: Long): Boolean {
        if (!usuario.registraAvances) return false
        escribirAvance(stage, "Avance eliminado", { avancesRepo.eliminar(id) })
        return true
    }

    // ---------- API externa: feriados de Chile ----------
    /** Consulta una vez por sesión los feriados del año actual y del siguiente. */
    fun cargarFeriados(hoy: LocalDate = LocalDate.now()) {
        if (ui.feriadosSolicitados) return
        update { it.copy(feriadosSolicitados = true) }
        viewModelScope.launch {
            val r = withContext(io) {
                runCatching { (feriadosRepo.delAnio(hoy.year) + feriadosRepo.delAnio(hoy.year + 1)) to feriadosRepo.proximos(hoy) }
            }
            update { s ->
                r.fold(
                    { (todos, proximos) -> s.copy(feriados = todos, proximosFeriados = proximos, feriadosError = "") },
                    { e -> s.copy(feriadosError = ApiErrors.mensaje(e)) },
                ).copy(revision = s.revision + 1)
            }
        }
    }

    fun reintentarFeriados() { update { it.copy(feriadosSolicitados = false) }; cargarFeriados() }

    /** Feriado que coincide con la fecha de entrega de la etapa, si lo hay. */
    fun feriadoEnEntrega(stage: Stage): Feriado? = progress(stage).date.let { fecha -> ui.feriados.firstOrNull { it.fecha == fecha } }

    // ---------- Entregas (estado del hito en el servidor) ----------
    /**
     * Trae del servidor las revisiones del profesor guía y las aplica al progreso local:
     * aprobado → Aprobado; devuelto con correcciones → En desarrollo con la retroalimentación.
     */
    fun sincronizarEntregas(forzar: Boolean = false) {
        if (!usuario.trabajaEtapas || (ui.entregasSincronizadas && !forzar)) return
        update { it.copy(entregasSincronizadas = true) }
        viewModelScope.launch {
            val r = withContext(io) { runCatching { avancesRepo.entregas() } }
            val entregas = r.getOrNull() ?: return@launch
            var cambios = 0
            entregas.forEach { e ->
                val stage = stages.firstOrNull { it.id == e.etapa } ?: return@forEach
                val local = progress(stage)
                val nuevo = when {
                    e.estado == DeliveryStatus.APPROVED && local.status != DeliveryStatus.APPROVED -> local.copy(status = DeliveryStatus.APPROVED, feedback = e.retroalimentacion)
                    e.estado == DeliveryStatus.IN_PROGRESS && local.status == DeliveryStatus.SUBMITTED -> local.copy(status = DeliveryStatus.IN_PROGRESS, feedback = e.retroalimentacion)
                    else -> null
                }
                if (nuevo != null) { store.save(stage, nuevo); cambios++ }
            }
            if (cambios > 0) { message("Tu profesor guía revisó $cambios hito(s)."); refresh() }
        }
    }

    fun saveFeedback(stage: Stage,text: String) {
        if(usuario.revisaHitos && edit("feedback_${stage.id}",FieldKind.FEEDBACK,text)) store.save(stage,progress(stage).copy(feedback=text))
    }
    fun saveGuidelines(stage: Stage): Boolean {
        if(!usuario.editaPauta) return false
        val format=draft("format_${stage.id}",format(stage)); val rubric=draft("rubric_${stage.id}",rubric(stage))
        val a=edit("format_${stage.id}",FieldKind.FORMAT,format)
        val b=edit("rubric_${stage.id}",FieldKind.RUBRIC,rubric)
        if(!a || !b) return false
        store.setGuidelines(stage,format.trim(),rubric.trim()); message("Pauta guardada"); refresh(); return true
    }
    fun changeDate(stage: Stage): Boolean {
        if(!usuario.editaPauta) return false
        val value=draft("date_${stage.id}",progress(stage).date.toString())
        if(!edit("date_${stage.id}",FieldKind.DATE,value)) return false
        store.save(stage,progress(stage).copy(date=LocalDate.parse(value.trim())))
        message("Fecha guardada"); refresh(); return true
    }
    fun transition(stage: Stage,target: DeliveryStatus): Boolean {
        val notes=draft("notes_${stage.id}",progress(stage).notes)
        val feedback=draft("feedback_${stage.id}",progress(stage).feedback)
        val valid=if(usuario.trabajaEtapas) edit("notes_${stage.id}",FieldKind.NOTES,notes)
            else edit("feedback_${stage.id}",FieldKind.FEEDBACK,feedback)
        if(!valid) return false
        val error=FormValidator.transition(role,progress(stage),target,stage,feedback)
        if(error!=null) {
            val key=if(usuario.revisaHitos && target==DeliveryStatus.IN_PROGRESS) "feedback_${stage.id}" else "delivery"
            update { it.copy(errors=it.errors+(key to error), touched=it.touched+key) }
            message(error); return false
        }
        if(usuario.trabajaEtapas && target==DeliveryStatus.SUBMITTED) { enviarAlServidor(stage); return true }
        store.save(stage,progress(stage).copy(status=target))
        update { it.copy(errors=it.errors-"delivery") }; message("Estado actualizado: ${target.label}"); refresh(); return true
    }
    /** Registra el envío en avances-service; solo si el servidor confirma se marca Enviado localmente. */
    private fun enviarAlServidor(stage: Stage) {
        if(ui.enviando!=null) return
        update { it.copy(enviando=stage.id, errors=it.errors-"delivery", revision=it.revision+1) }
        viewModelScope.launch {
            val r=withContext(io) { runCatching { avancesRepo.enviarEntrega(stage.id) } }
            if(r.isSuccess) store.save(stage,progress(stage).copy(status=DeliveryStatus.SUBMITTED))
            update { it.copy(enviando=null) }
            message(r.exceptionOrNull()?.let { "No se registró el envío: ${ApiErrors.mensaje(it)}" } ?: "Hito enviado a tu profesor guía")
            refresh()
        }
    }
    fun attach(stage: Stage,uri: String): Boolean {
        if(!editable(stage) || !uri.startsWith("content://")) { message("No se puede vincular el documento a este hito."); return false }
        store.save(stage,progress(stage).copy(attachment=uri)); message("Documento vinculado en este dispositivo"); refresh(); return true
    }
    fun saveEndpoint(): Boolean {
        val value=draft("endpoint",endpoint)
        if(!edit("endpoint",FieldKind.ENDPOINT,value)) return false
        if(ui.busy) { message("Espera a que termine la actualización actual."); return false }
        store.endpoint=value.trim(); message("Fuente guardada"); refresh(); return true
    }
    fun setReminders(enabled: Boolean) { store.reminders=enabled }
    fun permissionResult(granted: Boolean) { if(!granted) { store.reminders=false; message("Permiso denegado: recordatorios desactivados.") }; refresh() }
    fun synchronize(download: () -> String) {
        if(ui.busy) return
        if(endpoint.isBlank()) { edit("endpoint",FieldKind.ENDPOINT,draft("endpoint",endpoint)); message("Guarda primero una fuente HTTPS."); return }
        update { it.copy(busy=true,syncMessage="Consultando contenidos…") }
        viewModelScope.launch {
            val result=withContext(io) { runCatching(download) }
            val text=result.getOrElse { "No se pudo actualizar. Se conserva la biblioteca local. Revisa la conexión y la URL." }
            update { it.copy(busy=false,syncMessage=text) }
        }
    }

    companion object { const val EDITAR = "editar_avance" }
}
