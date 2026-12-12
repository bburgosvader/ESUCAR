package cl.esucar.tutor

import cl.esucar.tutor.data.local.SesionStore
import cl.esucar.tutor.data.repository.AuthRepository
import cl.esucar.tutor.domain.model.Estudiante
import cl.esucar.tutor.domain.repository.SesionRemota
import cl.esucar.tutor.domain.repository.UsuariosGateway
import io.mockk.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

/** AuthRepository valida antes de llamar al servidor y guarda la sesión que este devuelve. */
class AuthRepositoryTest {
    private val sesion = mockk<SesionStore>(relaxed = true)
    private val gateway = mockk<UsuariosGateway>()
    private val repo = AuthRepository(sesion) { gateway }
    private val ana = Estudiante(1, "Ana", "ana@esucar.cl")

    @Test fun datosInvalidosNoLleganAlServidor() = runBlocking<Unit> {
        assertTrue(runCatching { repo.register("A", "ana@esucar.cl", "Clave1234") }.isFailure)
        assertTrue(runCatching { repo.login("malo", "Clave1234") }.isFailure)
        assertTrue(runCatching { repo.solicitarRecuperacion("malo") }.isFailure)
        assertTrue(runCatching { repo.restablecer("ana@esucar.cl", "12", "Clave1234") }.isFailure)
        assertTrue(runCatching { repo.restablecer("ana@esucar.cl", "123456", "corta") }.isFailure)
        verify { gateway wasNot Called }
    }

    @Test fun normalizaElCorreoYGuardaLaSesion() = runBlocking<Unit> {
        coEvery { gateway.login("ana@esucar.cl", "Clave1234") } returns SesionRemota("jwt", ana)
        every { sesion.guardar("jwt", ana) } returns true
        repo.login("  ANA@esucar.cl ", "Clave1234")
        verify { sesion.guardar("jwt", ana) }
    }

    @Test fun siNoSePuedeGuardarLaSesionFalla() = runBlocking<Unit> {
        coEvery { gateway.registrar(any(), any(), any()) } returns SesionRemota("jwt", ana)
        every { sesion.guardar(any(), any()) } returns false
        assertTrue(runCatching { repo.register("Ana", "ana@esucar.cl", "Clave1234") }.exceptionOrNull() is IllegalStateException)
    }

    @Test fun perfilYContrasenaRequierenSesion() = runBlocking<Unit> {
        every { sesion.usuario } returns null
        assertTrue(runCatching { repo.actualizarPerfil("Ana", "ana@esucar.cl") }.isFailure)
        assertTrue(runCatching { repo.cambiarPassword("a", "b") }.isFailure)
        every { sesion.usuario } returns ana
        every { sesion.guardar(any(), any()) } returns true
        coEvery { gateway.actualizarPerfil("Ana María", "ana@esucar.cl") } returns SesionRemota("jwt2", ana)
        coEvery { gateway.cambiarPassword("a", "b") } returns "ok"
        repo.actualizarPerfil(" Ana María ", "ANA@esucar.cl")
        assertEquals("ok", repo.cambiarPassword("a", "b"))
    }

    @Test fun recuperacionYLogout() = runBlocking<Unit> {
        coEvery { gateway.recuperar("ana@esucar.cl") } returns cl.esucar.tutor.domain.repository.Recuperacion("ok", "123456")
        coEvery { gateway.restablecer("ana@esucar.cl", "123456", "Nueva1234") } returns "listo"
        assertEquals("123456", repo.solicitarRecuperacion("Ana@esucar.cl").codigo)
        assertEquals("listo", repo.restablecer("ana@esucar.cl", " 123456 ", "Nueva1234"))
        every { sesion.email } returns null
        repo.logout()
        verify { sesion.cerrar() }
        assertNull(repo.currentEmail)
    }
}
