package cl.esucar.tutor

import cl.esucar.tutor.data.repository.AuthRepository
import cl.esucar.tutor.domain.model.Estudiante
import cl.esucar.tutor.ui.perfil.PerfilViewModel
import io.mockk.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class PerfilViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val repo = mockk<AuthRepository>(relaxUnitFun = true).also {
        every { it.usuario } returns Estudiante(1, "Ana Pérez", "ana@esucar.cl")
    }
    private val vm by lazy { PerfilViewModel(repo, main.dispatcher) }

    @Test fun perfilInvalidoNoLlamaAlServidor() {
        vm.edit(PerfilViewModel.NOMBRE, "")
        vm.edit(PerfilViewModel.EMAIL, "sin-arroba")
        assertFalse(vm.guardarPerfil())
        assertEquals(setOf(PerfilViewModel.NOMBRE, PerfilViewModel.EMAIL), vm.estado.errors.keys)
        coVerify(exactly = 0) { repo.actualizarPerfil(any(), any()) }
    }

    @Test fun perfilValidoSeGuardaYLimpiaBorradores() {
        vm.edit(PerfilViewModel.NOMBRE, "Ana María Pérez")
        assertTrue(vm.guardarPerfil())
        coVerify { repo.actualizarPerfil("Ana María Pérez", "ana@esucar.cl") }
        assertEquals("Perfil actualizado", vm.estado.message)
        assertEquals("Ana Pérez", vm.draft(PerfilViewModel.NOMBRE, "Ana Pérez"))
        assertFalse(vm.estado.busy)
    }

    @Test fun errorDelServidorSeConservaElBorrador() {
        coEvery { repo.actualizarPerfil(any(), any()) } throws IllegalStateException("Ese correo ya pertenece a otra cuenta.")
        vm.edit(PerfilViewModel.EMAIL, "admin@esucar.cl")
        vm.guardarPerfil()
        assertEquals("Ese correo ya pertenece a otra cuenta.", vm.estado.message)
        assertEquals("admin@esucar.cl", vm.draft(PerfilViewModel.EMAIL, ""))
    }

    @Test fun cambioDeContrasenaExigeConfirmacion() {
        vm.edit(PerfilViewModel.ACTUAL, "Actual123")
        vm.edit(PerfilViewModel.NUEVA, "Nueva1234")
        vm.edit(PerfilViewModel.CONFIRMACION, "Distinta1")
        assertFalse(vm.cambiarPassword())
        assertTrue(vm.estado.errors.containsKey(PerfilViewModel.CONFIRMACION))
        coEvery { repo.cambiarPassword("Actual123", "Nueva1234") } returns "Contraseña cambiada."
        vm.edit(PerfilViewModel.CONFIRMACION, "Nueva1234")
        assertTrue(vm.cambiarPassword())
        assertEquals("Contraseña cambiada.", vm.estado.message)
        assertEquals("", vm.draft(PerfilViewModel.NUEVA, ""))
    }

    @Test fun sinSesionNoGuarda() {
        every { repo.usuario } returns null
        assertNull(vm.usuario)
        assertFalse(vm.guardarPerfil())
        vm.edit(PerfilViewModel.ACTUAL, "")
        assertTrue(vm.estado.errors.containsKey(PerfilViewModel.ACTUAL))
        vm.reiniciar()
        assertTrue(vm.estado.errors.isEmpty())
    }
}
