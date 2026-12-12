package cl.esucar.tutor.domain.repository

import cl.esucar.tutor.domain.model.Avance

/**
 * Caché LOCAL de la bitácora (SQLite). La fuente de verdad es avances-service;
 * este almacenamiento permite seguir viendo los avances sin conexión.
 */
interface BitacoraStore {
    /** Avances guardados de una etapa, del más reciente al más antiguo. */
    fun listar(etapa: String): List<Avance>
    /** Reemplaza la caché de una etapa por la lista recibida del servidor. */
    fun reemplazar(etapa: String, avances: List<Avance>)
    /** Inserta o actualiza un avance (mismo id del servidor). */
    fun guardar(avance: Avance)
    /** true si existía y se eliminó. */
    fun eliminar(id: Long): Boolean
}
