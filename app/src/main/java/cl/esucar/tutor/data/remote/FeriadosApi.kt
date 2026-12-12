package cl.esucar.tutor.data.remote

import cl.esucar.tutor.domain.model.Feriado
import cl.esucar.tutor.domain.repository.FeriadosGateway
import retrofit2.http.GET
import retrofit2.http.Path
import java.time.LocalDate

/** Elemento de la respuesta de Nager.Date (https://date.nager.at). */
data class FeriadoDto(val date: String, val localName: String?, val name: String?, val global: Boolean?) {
    fun aDominio() = Feriado(LocalDate.parse(date), localName?.takeIf { it.isNotBlank() } ?: name.orEmpty())
}

/** API externa pública de feriados. No requiere clave ni token. */
interface FeriadosApi {
    @GET("api/v3/PublicHolidays/{anio}/{pais}")
    suspend fun feriados(@Path("anio") anio: Int, @Path("pais") pais: String): List<FeriadoDto>
}

class RemoteFeriadosGateway(private val api: FeriadosApi) : FeriadosGateway {
    /** Solo feriados nacionales: los regionales (global = false) no aplican a todo el país. */
    override suspend fun feriados(anio: Int): List<Feriado> =
        api.feriados(anio, "CL").filter { it.global != false }.map { it.aDominio() }
}
