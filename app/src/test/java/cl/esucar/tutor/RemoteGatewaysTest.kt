package cl.esucar.tutor

import cl.esucar.tutor.data.remote.*
import cl.esucar.tutor.domain.model.*
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.*
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.time.LocalDate

/** Adaptadores Retrofit → dominio, con las interfaces Api simuladas por MockK. */
class RemoteGatewaysTest {
    private val usuariosApi = mockk<UsuariosApi>()
    private val avancesApi = mockk<AvancesApi>()
    private val feriadosApi = mockk<FeriadosApi>()
    private val usuarios = RemoteUsuariosGateway(usuariosApi)
    private val avances = RemoteAvancesGateway(avancesApi)
    private val profe = UsuarioDto(3, "Profe", "profesor@esucar.cl", "PROFESOR")
    private fun error(code: Int) = Response.error<Unit>(code, """{"error":"x"}""".toResponseBody())

    @Test fun usuariosConvierteDtoEnLaSubclaseCorrecta() = runBlocking<Unit> {
        coEvery { usuariosApi.login(LoginRequest("profesor@esucar.cl", "Clave123")) } returns SesionDto("jwt", profe)
        val sesion = usuarios.login("profesor@esucar.cl", "Clave123")
        assertEquals("jwt", sesion.token)
        assertTrue(sesion.usuario is ProfesorGuia)
        coEvery { usuariosApi.registro(any()) } returns SesionDto("jwt2", profe.copy(rol = "ESTUDIANTE"))
        assertTrue(usuarios.registrar("Ana", "ana@esucar.cl", "Clave123").usuario is Estudiante)
        coEvery { usuariosApi.recuperar(RecuperarRequest("ana@esucar.cl")) } returns RecuperarResponse("ok", "123456")
        assertEquals(cl.esucar.tutor.domain.repository.Recuperacion("ok", "123456"), usuarios.recuperar("ana@esucar.cl"))
        coEvery { usuariosApi.restablecer(any()) } returns MensajeResponse("listo")
        assertEquals("listo", usuarios.restablecer("ana@esucar.cl", "123456", "Nueva1234"))
        coEvery { usuariosApi.actualizarPerfil(PerfilRequest("Ana", "ana@esucar.cl")) } returns SesionDto("jwt3", profe)
        assertEquals("jwt3", usuarios.actualizarPerfil("Ana", "ana@esucar.cl").token)
        coEvery { usuariosApi.cambiarPassword(PasswordRequest("a", "b")) } returns MensajeResponse("cambiada")
        assertEquals("cambiada", usuarios.cambiarPassword("a", "b"))
    }

    @Test fun gestionDeUsuarios() = runBlocking<Unit> {
        coEvery { usuariosApi.listar() } returns listOf(profe, profe.copy(id = 4, rol = "ADMINISTRADOR"), profe.copy(id = 5, rol = "COORDINADOR"))
        assertEquals(listOf(Role.TEACHER, Role.ADMIN, Role.COORDINATOR), usuarios.listar().map { it.rol })
        coEvery { usuariosApi.cambiarRol(3, RolRequest("COORDINADOR")) } returns profe.copy(rol = "COORDINADOR")
        assertTrue(usuarios.cambiarRol(3, Role.COORDINATOR) is Coordinador)
        coEvery { usuariosApi.eliminar(3) } returns Response.success(204, Unit)
        usuarios.eliminar(3)
        coVerify(exactly = 1) { usuariosApi.eliminar(3) }
        coEvery { usuariosApi.eliminar(9) } returns error(404)
        assertTrue(runCatching { usuarios.eliminar(9) }.exceptionOrNull() is HttpException)
    }

    @Test fun avancesYEntregas() = runBlocking<Unit> {
        val dto = AvanceDto(1, "problema", "Texto", "Ana", null, null, 10)
        coEvery { avancesApi.listar("problema", null) } returns listOf(dto)
        coEvery { avancesApi.listar(null, true) } returns listOf(dto.copy(comentario = "Bien", revisor = "Profe"))
        assertEquals("Ana", avances.listar("problema").single().autorNombre)
        assertFalse(avances.listar("problema").single().revisado)
        assertTrue(avances.listar(pendientes = true).single().revisado)
        coEvery { avancesApi.crear(NuevoAvanceRequest("problema", "Texto")) } returns dto
        coEvery { avancesApi.editar(1, TextoRequest("Nuevo")) } returns dto.copy(texto = "Nuevo")
        coEvery { avancesApi.comentar(1, ComentarioRequest("Bien")) } returns dto.copy(comentario = "Bien")
        assertEquals(1L, avances.crear("problema", "Texto").id)
        assertEquals("Nuevo", avances.editar(1, "Nuevo").texto)
        assertEquals("Bien", avances.comentar(1, "Bien").comentario)
        coEvery { avancesApi.eliminar(1) } returns Response.success(204, Unit)
        avances.eliminar(1)
        coEvery { avancesApi.eliminar(2) } returns error(403)
        assertTrue(runCatching { avances.eliminar(2) }.isFailure)

        val entrega = EntregaDto(7, "problema", "Ana", "ENVIADO", null, null)
        coEvery { avancesApi.entregas("ENVIADO") } returns listOf(entrega)
        coEvery { avancesApi.entregas(null) } returns listOf(entrega)
        assertEquals(DeliveryStatus.SUBMITTED, avances.entregas(DeliveryStatus.SUBMITTED).single().estado)
        assertEquals(1, avances.entregas().size)
        coEvery { avancesApi.enviarEntrega("problema", EstadoRequest("ENVIADO")) } returns entrega
        assertEquals(7L, avances.enviarEntrega("problema").id)
        coEvery { avancesApi.revisarEntrega(7, RevisionRequest("EN_DESARROLLO", "Corrige")) } returns entrega.copy(estado = "EN_DESARROLLO", retroalimentacion = "Corrige")
        val revisada = avances.revisarEntrega(7, DeliveryStatus.IN_PROGRESS, "Corrige")
        assertEquals(DeliveryStatus.IN_PROGRESS, revisada.estado)
        assertEquals("Corrige", revisada.retroalimentacion)
    }

    @Test fun resumenToleraListasAusentes() = runBlocking<Unit> {
        coEvery { avancesApi.resumen() } returns ResumenDto(3, 1,
            listOf(ConteoEtapaDto("problema", 3)), listOf(ConteoEstudianteDto("Ana", 3, null)), listOf(ConteoEstadoDto("APROBADO", 2)))
        val r = avances.resumen()
        assertEquals(mapOf("problema" to 3), r.porEtapa)
        assertEquals(ResumenEstudiante("Ana", 3, 0), r.porEstudiante.single())
        assertEquals(mapOf(DeliveryStatus.APPROVED to 2), r.entregas)
        coEvery { avancesApi.resumen() } returns ResumenDto(0, 0, null, null, null)
        assertTrue(avances.resumen().porEstudiante.isEmpty())
    }

    @Test fun estadosApiEnAmbosSentidos() {
        listOf(DeliveryStatus.SUBMITTED, DeliveryStatus.APPROVED, DeliveryStatus.IN_PROGRESS).forEach {
            assertEquals(it, EstadosApi.aDominio(EstadosApi.aApi(it)))
        }
        assertThrows(IllegalArgumentException::class.java) { EstadosApi.aApi(DeliveryStatus.NOT_STARTED) }
        assertThrows(IllegalArgumentException::class.java) { EstadosApi.aDominio("OTRO") }
    }

    @Test fun feriadosSoloNacionales() = runBlocking<Unit> {
        coEvery { feriadosApi.feriados(2026, "CL") } returns listOf(
            FeriadoDto("2026-01-01", "Año Nuevo", "New Year's Day", true),
            FeriadoDto("2026-06-07", "Asalto y Toma del Morro de Arica", "Assault on Arica", false),
            FeriadoDto("2026-12-25", "Navidad", "Christmas", null),
        )
        val feriados = RemoteFeriadosGateway(feriadosApi).feriados(2026)
        assertEquals(listOf(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 25)), feriados.map { it.fecha })
    }
}
