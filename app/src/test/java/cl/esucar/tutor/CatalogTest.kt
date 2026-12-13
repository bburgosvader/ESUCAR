package cl.esucar.tutor

import cl.esucar.tutor.data.local.Catalog
import cl.esucar.tutor.domain.model.EventoAcademico
import cl.esucar.tutor.domain.model.Rules
import cl.esucar.tutor.domain.validacion.FieldKind
import cl.esucar.tutor.domain.validacion.FormValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Contenido real de ESUCAR: programas, calendario académico 2026 y guía metodológica. */
class CatalogTest {
    private fun stage(id: String) = Catalog.stages.single { it.id == id }

    @Test fun cadaAsignaturaTieneSusHitosEnOrden() {
        assertEquals(3, Catalog.cursos.size)
        assertEquals(listOf("problema", "objetivos", "anteproyecto"), Catalog.stages.filter { it.course == 1 }.map { it.id })
        assertEquals(listOf("caso", "datos", "analisis"), Catalog.stages.filter { it.course == 2 }.map { it.id })
        assertEquals(listOf("marco", "metodo", "final", "defensa"), Catalog.stages.filter { it.course == 3 }.map { it.id })
    }

    @Test fun losIdentificadoresAnterioresSeConservan() {
        // Ya existen datos guardados con estos identificadores en el dispositivo y en avances-service.
        val ids = Catalog.stages.map { it.id }
        assertTrue(ids.containsAll(listOf("problema", "marco", "metodo", "datos", "analisis", "final")))
    }

    @Test fun lasFechasSonLasDelCalendarioAcademico2026() {
        assertEquals(LocalDate.of(2026, 4, 24), stage("caso").deadline)
        assertEquals(LocalDate.of(2026, 5, 29), stage("datos").deadline)
        assertEquals(LocalDate.of(2026, 6, 19), stage("analisis").deadline)
        assertEquals(LocalDate.of(2026, 8, 28), stage("problema").deadline)
        assertEquals(LocalDate.of(2026, 10, 2), stage("metodo").deadline)
        assertEquals(LocalDate.of(2026, 11, 6), stage("final").deadline)
        assertEquals(LocalDate.of(2026, 11, 16), stage("defensa").deadline)
        // Cada fecha de entrega figura en el calendario académico.
        val fechas = Catalog.calendario.map { it.desde }.toSet()
        assertTrue(Catalog.stages.all { it.deadline in fechas })
    }

    @Test fun lasPautasPorDefectoPasanLaValidacionDelFormulario() {
        // El profesor guía debe poder guardar la pauta sin recortarla.
        Catalog.stages.forEach { s ->
            assertNull(s.id, FormValidator.validate(FieldKind.FORMAT, s.format))
            assertNull(s.id, FormValidator.validate(FieldKind.RUBRIC, s.rubric.joinToString("\n")))
            assertTrue(s.id, s.steps.size in 4..8)
        }
    }

    @Test fun cadaHitoIndicaSuPonderacion() {
        assertTrue(Catalog.stages.all { it.format.contains("%") })
        assertTrue(stage("anteproyecto").format.contains("40 %") && stage("anteproyecto").format.contains("10 %"))
    }

    @Test fun nombreDeLaAsignaturaEnNumerosRomanos() {
        assertEquals("Trabajo de Título I", stage("problema").courseLabel)
        assertEquals("Trabajo de Título II", stage("caso").courseLabel)
        assertEquals("Trabajo de Título III", stage("defensa").courseLabel)
        assertEquals("Trabajo de Título 4", stage("defensa").copy(course = 4).courseLabel)
    }

    @Test fun lasPreguntasVienenDeLaGuiaPorCapitulo() {
        val porCategoria = Catalog.faqs.groupingBy { it.category }.eachCount()
        assertEquals(26, porCategoria["Planteamiento del problema"])
        assertEquals(24, porCategoria["Marco teórico"])
        assertEquals(27, porCategoria["Diseño metodológico"])
        assertEquals(21, porCategoria["Análisis de resultados"])
        assertEquals(16, porCategoria["Conclusiones"])
        assertEquals(7, porCategoria["Transversales"])
        assertEquals(4, porCategoria["Uso de la app"])
        assertTrue(Catalog.faqs.all { it.question.startsWith("¿") && it.answer.length >= 20 })
    }

    @Test fun elBuscadorEncuentraNormaApaYTurnitin() {
        assertTrue(Catalog.faqs.any { Rules.matches(it, "apa 7", "Todas") })
        assertTrue(Catalog.faqs.any { Rules.matches(it, "turnitin", "Marco teórico") })
        // Las palabras sugeridas en la pantalla de consultas tienen resultados.
        listOf("objetivo", "cita", "informe").forEach { palabra -> assertTrue(palabra, Catalog.faqs.any { Rules.matches(it, palabra, "Todas") }) }
    }

    @Test fun proximosEventosIncluyeLosEnCursoYOrdenaPorFecha() {
        val hoy = LocalDate.of(2026, 12, 9)
        val proximos = Rules.proximosEventos(Catalog.calendario, hoy)
        assertEquals(4, proximos.size)
        // Los exámenes del 7 al 11 de diciembre siguen en curso el día 9.
        assertEquals(LocalDate.of(2026, 12, 7), proximos.first().desde)
        assertEquals(proximos.sortedBy { it.desde }, proximos)
        assertTrue(Rules.proximosEventos(Catalog.calendario, LocalDate.of(2027, 1, 1)).isEmpty())
        val unico = EventoAcademico(LocalDate.of(2026, 1, 5), "Ingreso")
        assertEquals(unico.desde, unico.hasta)
        assertEquals(listOf(unico), Rules.proximosEventos(listOf(unico), LocalDate.of(2026, 1, 5), cantidad = 1))
    }
}
