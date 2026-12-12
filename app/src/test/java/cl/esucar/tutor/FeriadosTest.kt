package cl.esucar.tutor

import cl.esucar.tutor.data.remote.FeriadoDto
import cl.esucar.tutor.data.repository.FeriadosRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class FeriadosTest {
    @Test fun dtoUsaNombreLocalYSiFaltaElNombreEnIngles() {
        assertEquals("Año Nuevo", FeriadoDto("2026-01-01", "Año Nuevo", "New Year's Day", true).aDominio().nombre)
        assertEquals("Christmas Day", FeriadoDto("2026-12-25", "", "Christmas Day", true).aDominio().nombre)
        assertEquals(LocalDate.of(2026, 12, 25), FeriadoDto("2026-12-25", null, "Christmas Day", null).aDominio().fecha)
    }

    @Test fun proximosCompletaConElAnioSiguienteYCacheaPorAnio() = runBlocking<Unit> {
        val api = FakeFeriadosGateway()
        val repo = FeriadosRepository { api }
        val proximos = repo.proximos(LocalDate.of(2026, 12, 20), cantidad = 3)
        assertEquals(listOf(LocalDate.of(2026, 12, 25), LocalDate.of(2027, 1, 1), LocalDate.of(2027, 9, 18)), proximos.map { it.fecha })
        assertEquals(2, api.consultas)
        repo.proximos(LocalDate.of(2026, 12, 20))
        assertEquals(2, api.consultas)
    }

    @Test fun incluyeElMismoDia() = runBlocking<Unit> {
        val repo = FeriadosRepository { FakeFeriadosGateway() }
        assertEquals("Independencia Nacional", repo.proximos(LocalDate.of(2026, 9, 18), 1).single().nombre)
    }
}
