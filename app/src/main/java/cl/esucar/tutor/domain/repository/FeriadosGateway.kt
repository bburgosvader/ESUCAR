package cl.esucar.tutor.domain.repository

import cl.esucar.tutor.domain.model.Feriado

/** Contrato de la API externa de feriados nacionales. */
interface FeriadosGateway {
    suspend fun feriados(anio: Int): List<Feriado>
}
