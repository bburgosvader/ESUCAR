package cl.esucar.tutor.domain.repository

import cl.esucar.tutor.domain.model.Avance
import cl.esucar.tutor.domain.model.DeliveryStatus
import cl.esucar.tutor.domain.model.Entrega
import cl.esucar.tutor.domain.model.ResumenAvances

/** Contrato del microservicio de avances (bitácora, entregas y resumen). */
interface AvancesGateway {
    suspend fun listar(etapa: String? = null, pendientes: Boolean = false): List<Avance>
    suspend fun crear(etapa: String, texto: String): Avance
    suspend fun editar(id: Long, texto: String): Avance
    suspend fun comentar(id: Long, comentario: String): Avance
    suspend fun eliminar(id: Long)
    suspend fun entregas(estado: DeliveryStatus? = null): List<Entrega>
    suspend fun enviarEntrega(etapa: String): Entrega
    suspend fun revisarEntrega(id: Long, estado: DeliveryStatus, retroalimentacion: String): Entrega
    suspend fun resumen(): ResumenAvances
}
