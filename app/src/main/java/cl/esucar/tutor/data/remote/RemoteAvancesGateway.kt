package cl.esucar.tutor.data.remote

import cl.esucar.tutor.domain.model.Avance
import cl.esucar.tutor.domain.model.DeliveryStatus
import cl.esucar.tutor.domain.model.Entrega
import cl.esucar.tutor.domain.model.ResumenAvances
import cl.esucar.tutor.domain.model.ResumenEstudiante
import cl.esucar.tutor.domain.repository.AvancesGateway
import retrofit2.HttpException

/** Adapta AvancesApi (Retrofit + DTO) al contrato del dominio. */
class RemoteAvancesGateway(private val api: AvancesApi) : AvancesGateway {
    override suspend fun listar(etapa: String?, pendientes: Boolean): List<Avance> =
        api.listar(etapa, if (pendientes) true else null).map { it.aDominio() }
    override suspend fun crear(etapa: String, texto: String) = api.crear(NuevoAvanceRequest(etapa, texto)).aDominio()
    override suspend fun editar(id: Long, texto: String) = api.editar(id, TextoRequest(texto)).aDominio()
    override suspend fun comentar(id: Long, comentario: String) = api.comentar(id, ComentarioRequest(comentario)).aDominio()
    override suspend fun eliminar(id: Long) {
        val respuesta = api.eliminar(id)
        if (!respuesta.isSuccessful) throw HttpException(respuesta)
    }
    override suspend fun entregas(estado: DeliveryStatus?): List<Entrega> =
        api.entregas(estado?.let { EstadosApi.aApi(it) }).map { it.aDominio() }
    override suspend fun enviarEntrega(etapa: String): Entrega =
        api.enviarEntrega(etapa, EstadoRequest(EstadosApi.aApi(DeliveryStatus.SUBMITTED))).aDominio()
    override suspend fun revisarEntrega(id: Long, estado: DeliveryStatus, retroalimentacion: String): Entrega =
        api.revisarEntrega(id, RevisionRequest(EstadosApi.aApi(estado), retroalimentacion)).aDominio()
    override suspend fun resumen(): ResumenAvances = api.resumen().let { r ->
        ResumenAvances(
            total = r.total,
            sinRevisar = r.sinRevisar,
            porEtapa = r.porEtapa.orEmpty().associate { it.etapa to it.total },
            porEstudiante = r.porEstudiante.orEmpty().map { ResumenEstudiante(it.autorNombre.orEmpty(), it.total, it.revisados ?: 0) },
            entregas = r.entregas.orEmpty().associate { EstadosApi.aDominio(it.estado) to it.total },
        )
    }
}
