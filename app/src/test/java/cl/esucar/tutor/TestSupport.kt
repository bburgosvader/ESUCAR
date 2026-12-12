package cl.esucar.tutor

import cl.esucar.tutor.domain.model.Role
import cl.esucar.tutor.domain.model.Usuario
import cl.esucar.tutor.domain.repository.Recuperacion
import cl.esucar.tutor.domain.repository.SesionRemota
import cl.esucar.tutor.domain.repository.UsuariosGateway
import kotlinx.coroutines.runBlocking
import org.robolectric.RuntimeEnvironment
import java.io.IOException

/** Versión en memoria de usuarios-service para pruebas sin red. Replica sus reglas principales. */
class FakeUsuariosGateway : UsuariosGateway {
    data class Cuenta(val id: Long, var nombre: String, var email: String, var password: String, var rol: Role)
    val cuentas = mutableListOf<Cuenta>()
    var actual: Cuenta? = null
    var sinConexion = false
    val codigo = "123456"
    private var codigoPendiente: String? = null

    private fun red() { if (sinConexion) throw IOException("sin conexión") }
    private fun Cuenta.dominio(): Usuario = Usuario.crear(rol, id, nombre, email)
    private fun sesion(c: Cuenta): SesionRemota { actual = c; return SesionRemota("token-${c.id}", c.dominio()) }

    fun crear(nombre: String, email: String, password: String, rol: Role): Cuenta =
        Cuenta(cuentas.size + 1L, nombre, email, password, rol).also { cuentas += it }

    override suspend fun registrar(nombre: String, email: String, password: String): SesionRemota {
        red()
        require(cuentas.none { it.email == email }) { "Ya existe una cuenta con este correo." }
        return sesion(crear(nombre, email, password, Role.STUDENT))
    }
    override suspend fun login(email: String, password: String): SesionRemota {
        red()
        val c = cuentas.firstOrNull { it.email == email && it.password == password }
            ?: throw IllegalArgumentException("Correo o contraseña incorrectos.")
        return sesion(c)
    }
    override suspend fun recuperar(email: String): Recuperacion {
        red()
        val existe = cuentas.any { it.email == email }
        codigoPendiente = if (existe) codigo else null
        return Recuperacion("Si el correo está registrado, se generó un código.", codigoPendiente)
    }
    override suspend fun restablecer(email: String, codigo: String, password: String): String {
        red()
        val c = cuentas.firstOrNull { it.email == email }
        require(c != null && codigo == codigoPendiente) { "El código no es válido o ya venció." }
        c.password = password; codigoPendiente = null
        return "Contraseña actualizada. Ya puedes iniciar sesión."
    }
    override suspend fun actualizarPerfil(nombre: String, email: String): SesionRemota {
        red()
        val c = checkNotNull(actual)
        require(cuentas.none { it.email == email && it.id != c.id }) { "Ese correo ya pertenece a otra cuenta." }
        c.nombre = nombre; c.email = email
        return sesion(c)
    }
    override suspend fun cambiarPassword(actual: String, nueva: String): String {
        red()
        val c = checkNotNull(this.actual)
        require(c.password == actual) { "La contraseña actual no es correcta." }
        c.password = nueva
        return "Contraseña cambiada."
    }
    override suspend fun listar(): List<Usuario> { red(); return cuentas.map { it.dominio() } }
    override suspend fun cambiarRol(id: Long, rol: Role): Usuario {
        red()
        val c = cuentas.first { it.id == id }
        c.rol = rol
        return c.dominio()
    }
    override suspend fun eliminar(id: Long) { red(); require(cuentas.removeIf { it.id == id }) { "Usuario no encontrado." } }
}

/** Prepara la aplicación de Robolectric con el backend simulado. */
object TestApp {
    val app: TutorApp get() = RuntimeEnvironment.getApplication() as TutorApp

    fun preparar(): FakeUsuariosGateway {
        app.container.sesion.cerrar()
        return FakeUsuariosGateway().also { app.container.usuariosGateway = it }
    }

    /** Deja una sesión iniciada con una cuenta nueva del rol indicado. */
    fun iniciarSesion(nombre: String = "Estudiante", email: String = "fixture@example.org", rol: Role = Role.STUDENT,
                      password: String = "Test12345!"): FakeUsuariosGateway {
        val fake = preparar()
        fake.crear(nombre, email, password, rol)
        runBlocking { app.container.authRepository.login(email, password) }
        return fake
    }
}
