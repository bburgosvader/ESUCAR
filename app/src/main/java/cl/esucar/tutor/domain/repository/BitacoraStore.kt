package cl.esucar.tutor.domain.repository

import cl.esucar.tutor.domain.model.Avance

/** Contrato de la bitácora de avances. La implementación real usa SQLite; las pruebas, una lista en memoria. */
interface BitacoraStore {
    /** Avances de una etapa, del más reciente al más antiguo. */
    fun listar(etapa: String): List<Avance>
    /** Guarda un avance y devuelve su id. */
    fun agregar(etapa: String, texto: String): Long
    /** true si existía y se eliminó. */
    fun eliminar(id: Long): Boolean
}
