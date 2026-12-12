package cl.esucar.tutor.domain.model


import java.text.Normalizer
import java.time.LocalDate

enum class DeliveryStatus(val label: String) {
    NOT_STARTED("Por iniciar"), IN_PROGRESS("En desarrollo"), SUBMITTED("Enviado"), APPROVED("Aprobado")
}
data class Stage(val id: String, val course: Int, val title: String, val description: String,
    val format: String, val steps: List<String>, val rubric: List<String>, val days: Long)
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
}

/** Entrada de la bitácora de avances de una etapa (tabla SQLite «avances»). creado = epoch en milisegundos. */
data class Avance(val id: Long, val etapa: String, val texto: String, val creado: Long)
