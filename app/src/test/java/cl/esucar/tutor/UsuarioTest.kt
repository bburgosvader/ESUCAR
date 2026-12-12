package cl.esucar.tutor

import cl.esucar.tutor.domain.model.*
import org.junit.Assert.*
import org.junit.Test

/** Herencia y polimorfismo de la jerarquía de usuarios. */
class UsuarioTest {
    @Test fun fabricaCreaLaSubclaseCorrectaParaCadaRol() {
        assertTrue(Usuario.crear(Role.STUDENT) is Estudiante)
        assertTrue(Usuario.crear(Role.TEACHER) is ProfesorGuia)
        assertTrue(Usuario.crear(Role.COORDINATOR) is Coordinador)
        assertTrue(Usuario.crear(Role.ADMIN) is Administrador)
        // Profesor y coordinador comparten la clase base Docente.
        assertTrue(Usuario.crear(Role.TEACHER) is Docente)
        assertTrue(Usuario.crear(Role.COORDINATOR) is Docente)
        assertFalse(Usuario.crear(Role.ADMIN) is Docente)
    }

    @Test fun rolSeConvierteDesdeYHaciaElValorDelBackend() {
        Role.entries.forEach { assertEquals(it, Role.desdeApi(it.api)) }
        assertEquals(Role.COORDINATOR, Role.desdeApi("COORDINADOR"))
        assertThrows(IllegalArgumentException::class.java) { Role.desdeApi("JEFE") }
    }

    @Test fun cadaRolTienePrivilegiosDiferenciados() {
        val (estudiante, profesor, coordinador, admin) = Role.entries.map { Usuario.crear(it) }
        assertTrue(estudiante.trabajaEtapas && estudiante.registraAvances)
        assertFalse(estudiante.revisaHitos || estudiante.veResumen || estudiante.tienePanelGestion)
        assertTrue(profesor.revisaHitos && profesor.editaPauta)
        assertFalse(profesor.veResumen || profesor.veUsuarios || profesor.trabajaEtapas)
        assertTrue(coordinador.revisaHitos && coordinador.veResumen && coordinador.veUsuarios)
        assertFalse(coordinador.gestionaUsuarios)
        assertTrue(admin.gestionaUsuarios && admin.veUsuarios && admin.veResumen)
        assertFalse(admin.revisaHitos || admin.registraAvances)
        // Los cuatro conjuntos de permisos son distintos entre sí.
        val firmas = listOf(estudiante, profesor, coordinador, admin).map {
            listOf(it.trabajaEtapas, it.registraAvances, it.revisaHitos, it.editaPauta, it.veResumen, it.veUsuarios, it.gestionaUsuarios)
        }
        assertEquals(4, firmas.toSet().size)
    }

    @Test fun transicionesPolimorficas() {
        val estudiante: Usuario = Estudiante(1, "Ana", "ana@esucar.cl")
        val docente: Usuario = Coordinador(2, "Luis", "luis@esucar.cl")
        val admin: Usuario = Administrador(3, "Root", "admin@esucar.cl")
        assertTrue(estudiante.puedeCambiarEstado(DeliveryStatus.NOT_STARTED, DeliveryStatus.IN_PROGRESS, false))
        assertFalse(estudiante.puedeCambiarEstado(DeliveryStatus.IN_PROGRESS, DeliveryStatus.SUBMITTED, false))
        assertTrue(docente.puedeCambiarEstado(DeliveryStatus.SUBMITTED, DeliveryStatus.APPROVED, false))
        assertFalse(docente.puedeCambiarEstado(DeliveryStatus.IN_PROGRESS, DeliveryStatus.APPROVED, true))
        DeliveryStatus.entries.forEach { a -> DeliveryStatus.entries.forEach { b -> assertFalse(admin.puedeCambiarEstado(a, b, true)) } }
    }

    @Test fun saludoYPanelPorRol() {
        assertEquals("Hola, Ana", Estudiante(1, "Ana Pérez", "a@b.cl").saludo())
        assertEquals("Hola, Estudiante", Estudiante(1, "", "a@b.cl").saludo())
        assertNotEquals(Usuario.crear(Role.TEACHER).panel, Usuario.crear(Role.COORDINATOR).panel)
        assertEquals("Administrador(admin@esucar.cl)", Administrador(1, "Root", "admin@esucar.cl").toString())
    }
}
