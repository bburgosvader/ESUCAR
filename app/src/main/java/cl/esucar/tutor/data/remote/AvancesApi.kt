package cl.esucar.tutor.data.remote

import cl.esucar.tutor.domain.model.Avance
import cl.esucar.tutor.domain.model.DeliveryStatus
import cl.esucar.tutor.domain.model.Entrega
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

// ---------- DTO: forma exacta del JSON de avances-service ----------
data class AvanceDto(val id: Long, val etapa: String, val texto: String, val autorNombre: String?,
    val comentario: String?, val revisor: String?, val creado: Long) {
    fun aDominio() = Avance(id, etapa, texto, creado, autorNombre.orEmpty(), comentario.orEmpty(), revisor.orEmpty())
}
data class NuevoAvanceRequest(val etapa: String, val texto: String)
data class TextoRequest(val texto: String)
data class ComentarioRequest(val comentario: String)

data class EntregaDto(val id: Long, val etapa: String, val autorNombre: String?, val estado: String,
    val retroalimentacion: String?, val revisor: String?) {
    fun aDominio() = Entrega(id, etapa, autorNombre.orEmpty(), EstadosApi.aDominio(estado), retroalimentacion.orEmpty(), revisor.orEmpty())
}
data class EstadoRequest(val estado: String)
data class RevisionRequest(val estado: String, val retroalimentacion: String)

data class ConteoEtapaDto(val etapa: String, val total: Int)
data class ConteoEstudianteDto(val autorNombre: String?, val total: Int, val revisados: Int?)
data class ConteoEstadoDto(val estado: String, val total: Int)
data class ResumenDto(val total: Int, val sinRevisar: Int, val porEtapa: List<ConteoEtapaDto>?,
    val porEstudiante: List<ConteoEstudianteDto>?, val entregas: List<ConteoEstadoDto>?)

/** Traducción entre los estados del servidor y los del dominio. */
object EstadosApi {
    fun aDominio(valor: String): DeliveryStatus = when (valor) {
        "ENVIADO" -> DeliveryStatus.SUBMITTED
        "APROBADO" -> DeliveryStatus.APPROVED
        "EN_DESARROLLO" -> DeliveryStatus.IN_PROGRESS
        else -> throw IllegalArgumentException("Estado desconocido: $valor")
    }
    fun aApi(estado: DeliveryStatus): String = when (estado) {
        DeliveryStatus.SUBMITTED -> "ENVIADO"
        DeliveryStatus.APPROVED -> "APROBADO"
        DeliveryStatus.IN_PROGRESS -> "EN_DESARROLLO"
        DeliveryStatus.NOT_STARTED -> throw IllegalArgumentException("El servidor no guarda hitos sin iniciar.")
    }
}

/** Endpoints de avances-service (puerto 3002). Todos requieren el token. */
interface AvancesApi {
    @GET("api/avances") suspend fun listar(@Query("etapa") etapa: String?, @Query("pendientes") pendientes: Boolean?): List<AvanceDto>
    @POST("api/avances") suspend fun crear(@Body body: NuevoAvanceRequest): AvanceDto
    @PUT("api/avances/{id}") suspend fun editar(@Path("id") id: Long, @Body body: TextoRequest): AvanceDto
    @PUT("api/avances/{id}") suspend fun comentar(@Path("id") id: Long, @Body body: ComentarioRequest): AvanceDto
    @DELETE("api/avances/{id}") suspend fun eliminar(@Path("id") id: Long): Response<Unit>
    @GET("api/avances/resumen") suspend fun resumen(): ResumenDto
    @GET("api/entregas") suspend fun entregas(@Query("estado") estado: String?): List<EntregaDto>
    @PUT("api/entregas/{etapa}") suspend fun enviarEntrega(@Path("etapa") etapa: String, @Body body: EstadoRequest): EntregaDto
    @PUT("api/entregas/{id}/revision") suspend fun revisarEntrega(@Path("id") id: Long, @Body body: RevisionRequest): EntregaDto
}
