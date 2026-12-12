package cl.esucar.tutor.data.repository

import cl.esucar.tutor.domain.model.Feriado
import cl.esucar.tutor.domain.repository.FeriadosGateway
import java.time.LocalDate

/**
 * Consulta la API externa de feriados y guarda el resultado en memoria por año.
 * No se mezcla con la base local ni con los microservicios propios.
 */
class FeriadosRepository(private val gateway: () -> FeriadosGateway) {
    private val porAnio = mutableMapOf<Int, List<Feriado>>()

    suspend fun delAnio(anio: Int): List<Feriado> =
        porAnio[anio] ?: gateway().feriados(anio).sortedBy { it.fecha }.also { porAnio[anio] = it }

    /** Próximos feriados desde [hoy]; si quedan pocos en el año, completa con el siguiente. */
    suspend fun proximos(hoy: LocalDate, cantidad: Int = 3): List<Feriado> {
        val esteAnio = delAnio(hoy.year).filter { !it.fecha.isBefore(hoy) }
        val lista = if (esteAnio.size >= cantidad) esteAnio else esteAnio + delAnio(hoy.year + 1)
        return lista.take(cantidad)
    }
}
