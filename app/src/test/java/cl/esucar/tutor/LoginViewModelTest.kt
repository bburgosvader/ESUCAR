package cl.esucar.tutor

import cl.esucar.tutor.data.repository.AuthRepository
import cl.esucar.tutor.domain.repository.Recuperacion
import cl.esucar.tutor.ui.auth.LoginViewModel
import io.mockk.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.IOException

/** LoginViewModel con AuthRepository simulado (MockK): el ViewModel no conoce Retrofit ni Android. */
class LoginViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private var sesion: String? = null
    private val repo = mockk<AuthRepository>(relaxUnitFun = true).also { every { it.currentEmail } answers { sesion } }
    private val vm by lazy { LoginViewModel(repo, main.dispatcher) }

    @Test fun camposVaciosMuestranErroresSinLlamarAlServidor() {
        vm.submit()
        assertEquals(setOf("email", "password"), vm.state.value.errors.keys)
        coVerify(exactly = 0) { repo.login(any(), any()) }
    }

    @Test fun loginCorrectoGuardaLaSesion() {
        coEvery { repo.login("ana@esucar.cl", "Clave1234") } coAnswers { sesion = "ana@esucar.cl" }
        vm.edit("email", "ana@esucar.cl"); vm.edit("password", "Clave1234")
        vm.submit()
        assertEquals("ana@esucar.cl", vm.state.value.session)
        assertFalse(vm.state.value.busy)
    }

    @Test fun errorDelServidorSeMuestraYLimpiaLaContrasena() {
        coEvery { repo.login(any(), any()) } throws IOException("sin red")
        vm.edit("email", "ana@esucar.cl"); vm.edit("password", "Clave1234")
        vm.submit()
        assertTrue(vm.state.value.message.contains("No se pudo conectar"))
        assertEquals("", vm.state.value.password)
        assertNull(vm.state.value.session)
    }

    @Test fun registroValidaNombreYConfirmacion() {
        vm.mode(true)
        vm.edit("name", "A"); vm.edit("email", "ana@esucar.cl"); vm.edit("password", "Clave1234"); vm.edit("confirmation", "Otra1234")
        assertTrue(vm.state.value.errors.containsKey("confirmation"))
        vm.submit()
        assertTrue(vm.state.value.errors.keys.containsAll(listOf("name", "confirmation")))
        coVerify(exactly = 0) { repo.register(any(), any(), any()) }
        vm.edit("name", "Ana Pérez"); vm.edit("confirmation", "Clave1234")
        vm.submit()
        coVerify(exactly = 1) { repo.register("Ana Pérez", "ana@esucar.cl", "Clave1234") }
    }

    @Test fun recuperacionEnDosPasos() {
        coEvery { repo.solicitarRecuperacion("ana@esucar.cl") } returns Recuperacion("Código generado", "654321")
        coEvery { repo.restablecer("ana@esucar.cl", "654321", "Nueva1234") } returns "Contraseña actualizada"
        vm.recover(true)
        vm.edit("email", "ana@esucar.cl")
        vm.submit()
        assertTrue(vm.state.value.codeSent)
        assertEquals("654321", vm.state.value.demoCode)
        vm.edit("code", "12"); assertTrue(vm.state.value.errors.containsKey("code"))
        vm.edit("code", "654321"); vm.edit("password", "Nueva1234"); vm.edit("confirmation", "Nueva1234")
        vm.submit()
        val s = vm.state.value
        assertFalse(s.recover)
        assertEquals("Contraseña actualizada", s.info)
        assertEquals("ana@esucar.cl", s.email)
    }

    @Test fun recuperacionConCodigoInvalidoNoLlamaAlServidor() {
        coEvery { repo.solicitarRecuperacion(any()) } returns Recuperacion("ok", null)
        vm.recover(true); vm.edit("email", "ana@esucar.cl"); vm.submit()
        vm.edit("password", "Nueva1234"); vm.edit("confirmation", "Nueva1234")
        vm.submit()
        assertTrue(vm.state.value.errors.containsKey("code"))
        coVerify(exactly = 0) { repo.restablecer(any(), any(), any()) }
        vm.recover(false)
        assertFalse(vm.state.value.recover)
        assertEquals("ana@esucar.cl", vm.state.value.email)
    }

    @Test fun logoutLimpiaElEstado() {
        vm.edit("email", "ana@esucar.cl")
        vm.logout()
        verify { repo.logout() }
        assertEquals("", vm.state.value.email)
    }
}
