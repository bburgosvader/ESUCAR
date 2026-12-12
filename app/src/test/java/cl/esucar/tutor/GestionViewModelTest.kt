package cl.esucar.tutor

import cl.esucar.tutor.domain.model.*
import cl.esucar.tutor.ui.gestion.GestionViewModel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class GestionViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val usuarios = FakeUsuariosGateway()
    private val avances = FakeAvancesGateway("Ana")
    private var actual: Usuario? = null
    private val vm by lazy { GestionViewModel({ actual }, { usuarios }, { avances }, main.dispatcher) }

    private fun como(rol: Role) {
        val c = usuarios.crear(rol.etiqueta, "${rol.api.lowercase()}@esucar.cl", "Clave12345", rol)
        actual = Usuario.crear(rol, c.id, c.nombre, c.email)
    }

    @Test fun estudianteNoCargaNada() {
        como(Role.STUDENT)
        vm.cargar()
        assertFalse(vm.datos.cargado)
    }

    @Test fun profesorCargaPendientesPeroNoResumenNiUsuarios() = runBlocking<Unit> {
        avances.crear("problema", "Primer avance")
        avances.enviarEntrega("problema")
        como(Role.TEACHER)
        vm.cargar()
        assertTrue(vm.datos.cargado)
        assertEquals(1, vm.datos.entregasPendientes.size)
        assertEquals(1, vm.datos.avancesPendientes.size)
        assertNull(vm.datos.resumen)
        assertTrue(vm.datos.usuarios.isEmpty())
    }

    @Test fun devolverExigeRetroalimentacionYAprobarNo() = runBlocking<Unit> {
        val entrega = avances.enviarEntrega("problema")
        como(Role.TEACHER)
        vm.cargar()
        assertFalse(vm.revisar(entrega, aprobar = false))
        assertTrue(vm.estado.errors.containsKey(GestionViewModel.RETRO + entrega.id))
        vm.edit(GestionViewModel.RETRO + entrega.id, "Falta delimitar la muestra")
        assertTrue(vm.revisar(entrega, aprobar = false))
        assertEquals(DeliveryStatus.IN_PROGRESS, avances.entregas.single().estado)
        assertEquals("Falta delimitar la muestra", avances.entregas.single().retroalimentacion)
        assertTrue(vm.datos.entregasPendientes.isEmpty())
        val reenvio = avances.enviarEntrega("problema")
        assertTrue(vm.revisar(reenvio, aprobar = true))
        assertEquals(DeliveryStatus.APPROVED, avances.entregas.single().estado)
    }

    @Test fun comentarValidaLargo() = runBlocking<Unit> {
        val avance = avances.crear("marco", "Leí tres papers")
        como(Role.COORDINATOR)
        vm.cargar()
        vm.edit(GestionViewModel.COMENTARIO + avance.id, "ok")
        assertFalse(vm.comentar(avance))
        vm.edit(GestionViewModel.COMENTARIO + avance.id, "Buen avance, sigue así")
        assertTrue(vm.comentar(avance))
        assertEquals("Buen avance, sigue así", avances.avances.single().comentario)
        assertTrue(vm.datos.avancesPendientes.isEmpty())
    }

    @Test fun coordinadorVeResumenYUsuariosPeroNoGestiona() = runBlocking<Unit> {
        avances.crear("problema", "Avance")
        como(Role.COORDINATOR)
        val otro = usuarios.crear("Luis", "luis@esucar.cl", "Clave12345", Role.STUDENT)
        vm.cargar()
        assertEquals(1, vm.datos.resumen?.total)
        assertEquals(2, vm.datos.usuarios.size)
        assertFalse(vm.cambiarRol(Usuario.crear(Role.STUDENT, otro.id, otro.nombre, otro.email), Role.TEACHER))
        assertEquals(Role.STUDENT, usuarios.cuentas.first { it.id == otro.id }.rol)
    }

    @Test fun administradorCambiaRolYEliminaPeroNoASiMismo() {
        como(Role.ADMIN)
        val otro = usuarios.crear("Luis", "luis@esucar.cl", "Clave12345", Role.STUDENT)
        vm.cargar()
        val luis = vm.datos.usuarios.first { it.id == otro.id }
        assertTrue(vm.cambiarRol(luis, Role.TEACHER))
        assertTrue(vm.datos.usuarios.first { it.id == otro.id } is ProfesorGuia)
        assertFalse(vm.cambiarRol(actual!!, Role.STUDENT))
        assertFalse(vm.eliminarUsuario(actual!!))
        assertTrue(vm.eliminarUsuario(luis))
        assertEquals(1, usuarios.cuentas.size)
        assertEquals(1, vm.datos.usuarios.size)
    }

    @Test fun errorDeRedSeMuestraComoMensaje() {
        como(Role.ADMIN)
        usuarios.sinConexion = true
        vm.cargar()
        assertFalse(vm.datos.cargado)
        assertTrue(vm.estado.message.contains("No se pudo conectar"))
        vm.reiniciar()
        assertEquals("", vm.estado.message)
    }
}
