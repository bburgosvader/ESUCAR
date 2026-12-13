package cl.esucar.tutor.domain.model


import java.text.Normalizer
import java.time.LocalDate

enum class DeliveryStatus(val label: String) {
    NOT_STARTED("Por iniciar"), IN_PROGRESS("En desarrollo"), SUBMITTED("Enviado"), APPROVED("Aprobado")
}
/**
 * Hito evaluado de una asignatura de Trabajo de Título (course = 1, 2 o 3): qué se entrega, cómo se
 * evalúa y su fecha límite oficial según el calendario académico.
 */
data class Stage(val id: String, val course: Int, val title: String, val description: String,
    val format: String, val steps: List<String>, val rubric: List<String>, val deadline: LocalDate) {
    /** Nombre de la asignatura con numeración romana, por ejemplo «Trabajo de Título II». */
    val courseLabel: String get() = "Trabajo de Título ${ROMANOS.getOrElse(course - 1) { course.toString() }}"
    private companion object { val ROMANOS = listOf("I", "II", "III") }
}

/** Actividad del calendario académico ESUCAR. Si dura un solo día, [hasta] es igual a [desde]. */
data class EventoAcademico(val desde: LocalDate, val nombre: String, val hasta: LocalDate = desde)
data class Faq(val question: String, val category: String, val answer: String)
data class Progress(val status: DeliveryStatus = DeliveryStatus.NOT_STARTED, val date: LocalDate,
    val notes: String = "", val feedback: String = "", val checked: Set<Int> = emptySet(), val attachment: String = "")

object Rules {
    fun normalize(value: String) = Normalizer.normalize(value.lowercase(java.util.Locale.ROOT), Normalizer.Form.NFD)
        .replace("\\p{M}+".toRegex(), "")
    fun matches(faq: Faq, query: String, category: String): Boolean =
        (category == "Todas" || category == faq.category) && normalize("${faq.question} ${faq.answer} ${faq.category}").contains(normalize(query.trim()))
    /** Delegación polimórfica: cada subclase de [Usuario] decide qué transiciones permite. */
    fun canChange(role: Role, from: DeliveryStatus, to: DeliveryStatus, complete: Boolean): Boolean =
        Usuario.crear(role).puedeCambiarEstado(from, to, complete)
    fun overdue(progress: Progress, today: LocalDate) = progress.date < today &&
        progress.status != DeliveryStatus.APPROVED && progress.status != DeliveryStatus.SUBMITTED
    /** Actividades que aún no terminan (incluye las que están en curso), de la más próxima a la más lejana. */
    fun proximosEventos(eventos: List<EventoAcademico>, today: LocalDate, cantidad: Int = 4): List<EventoAcademico> =
        eventos.filter { it.hasta >= today }.sortedBy { it.desde }.take(cantidad)
}

/**
 * Entrada de la bitácora de avances de una etapa. Vive en avances-service y se guarda en caché
 * local (SQLite) para consultarla sin conexión. creado = epoch en milisegundos.
 */
data class Avance(val id: Long, val etapa: String, val texto: String, val creado: Long,
    val autorNombre: String = "", val comentario: String = "", val revisor: String = "") {
    val revisado: Boolean get() = comentario.isNotBlank()
}

/** Estado de un hito en el servidor (tabla entregas de avances-service). */
data class Entrega(val id: Long, val etapa: String, val autorNombre: String, val estado: DeliveryStatus,
    val retroalimentacion: String = "", val revisor: String = "")

data class ResumenEstudiante(val nombre: String, val total: Int, val revisados: Int)

/** Resumen para coordinación y administración (GET /api/avances/resumen). */
data class ResumenAvances(val total: Int, val sinRevisar: Int, val porEtapa: Map<String, Int>,
    val porEstudiante: List<ResumenEstudiante>, val entregas: Map<DeliveryStatus, Int>)

/** Feriado nacional obtenido de la API externa Nager.Date. */
data class Feriado(val fecha: LocalDate, val nombre: String)
