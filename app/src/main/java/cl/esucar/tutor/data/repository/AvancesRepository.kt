package cl.esucar.tutor.data.repository

import cl.esucar.tutor.domain.model.Avance
import cl.esucar.tutor.domain.model.Entrega
import cl.esucar.tutor.domain.repository.AvancesGateway
import cl.esucar.tutor.domain.repository.BitacoraStore
import java.io.IOException

/** Resultado de leer la bitácora: [sinConexion] indica que se muestran datos de la caché local. */
data class ListaAvances(val avances: List<Avance>, val sinConexion: Boolean)

/**
 * Coordina el almacenamiento EXTERNO (avances-service, fuente de verdad) con el LOCAL
 * (caché SQLite). Las escrituras requieren conexión; las lecturas caen a la caché si no hay red.
 */
class AvancesRepository(private val remoto: () -> AvancesGateway, private val cache: BitacoraStore) {

    suspend fun listar(etapa: String): ListaAvances = try {
        val avances = remoto().listar(etapa)
        cache.reemplazar(etapa, avances)
        ListaAvances(avances, sinConexion = false)
    } catch (e: IOException) {
        ListaAvances(cache.listar(etapa), sinConexion = true)
    }

    suspend fun crear(etapa: String, texto: String): Avance = remoto().crear(etapa, texto.trim()).also(cache::guardar)

    suspend fun editar(id: Long, texto: String): Avance = remoto().editar(id, texto.trim()).also(cache::guardar)

    suspend fun eliminar(id: Long) {
        remoto().eliminar(id)
        cache.eliminar(id)
    }

    suspend fun entregas(): List<Entrega> = remoto().entregas()

    suspend fun enviarEntrega(etapa: String): Entrega = remoto().enviarEntrega(etapa)
}
