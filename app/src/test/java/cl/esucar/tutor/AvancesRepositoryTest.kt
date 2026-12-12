package cl.esucar.tutor

import cl.esucar.tutor.data.repository.AvancesRepository
import cl.esucar.tutor.domain.model.Avance
import cl.esucar.tutor.domain.model.DeliveryStatus
import cl.esucar.tutor.domain.model.Entrega
import cl.esucar.tutor.domain.repository.AvancesGateway
import io.mockk.*
import kotlinx.coroutines.runBlocking
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.*
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

/** Coordinación entre almacenamiento externo (gateway simulado con MockK) y caché local. */
class AvancesRepositoryTest {
    private val remoto = mockk<AvancesGateway>()
    private val cache = MemoryBitacora()
    private val repo = AvancesRepository({ remoto }, cache)
    private val avance = Avance(5, "problema", "Texto", 10, "Ana")

    @Test fun conRedActualizaLaCache() = runBlocking<Unit> {
        cache.guardar(Avance(99, "problema", "Viejo", 1))
        coEvery { remoto.listar("problema") } returns listOf(avance)
        val r = repo.listar("problema")
        assertFalse(r.sinConexion)
        assertEquals(listOf(avance), cache.listar("problema"))
    }

    @Test fun sinRedLeeLaCache() = runBlocking<Unit> {
        cache.guardar(avance)
        coEvery { remoto.listar("problema") } throws IOException("sin red")
        val r = repo.listar("problema")
        assertTrue(r.sinConexion)
        assertEquals(listOf(avance), r.avances)
    }

    @Test fun errorDelServidorNoSeOculta() = runBlocking<Unit> {
        coEvery { remoto.listar(any()) } throws HttpException(Response.error<Any>(401, "{}".toResponseBody()))
        assertTrue(runCatching { repo.listar("problema") }.exceptionOrNull() is HttpException)
    }

    @Test fun escriturasPasanPorElServidorYLuegoPorLaCache() = runBlocking<Unit> {
        coEvery { remoto.crear("problema", "Texto") } returns avance
        coEvery { remoto.editar(5, "Nuevo") } returns avance.copy(texto = "Nuevo")
        coEvery { remoto.eliminar(5) } just Runs
        repo.crear("problema", "  Texto  ")
        assertEquals(1, cache.guardados.size)
        repo.editar(5, "Nuevo")
        assertEquals("Nuevo", cache.guardados.single().texto)
        repo.eliminar(5)
        assertTrue(cache.guardados.isEmpty())
        coVerifyOrder { remoto.crear("problema", "Texto"); remoto.editar(5, "Nuevo"); remoto.eliminar(5) }
    }

    @Test fun siElServidorFallaLaCacheNoCambia() = runBlocking<Unit> {
        coEvery { remoto.crear(any(), any()) } throws IOException("sin red")
        assertTrue(runCatching { repo.crear("problema", "Texto") }.isFailure)
        assertTrue(cache.guardados.isEmpty())
    }

    @Test fun entregasDelegan() = runBlocking<Unit> {
        val e = Entrega(1, "problema", "Ana", DeliveryStatus.SUBMITTED)
        coEvery { remoto.entregas(null) } returns listOf(e)
        coEvery { remoto.enviarEntrega("problema") } returns e
        assertEquals(listOf(e), repo.entregas())
        assertEquals(e, repo.enviarEntrega("problema"))
    }
}
