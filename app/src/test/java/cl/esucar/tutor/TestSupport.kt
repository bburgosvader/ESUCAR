package cl.esucar.tutor

import cl.esucar.tutor.domain.model.*
import cl.esucar.tutor.domain.repository.AvancesGateway
import cl.esucar.tutor.domain.repository.BitacoraStore
import cl.esucar.tutor.domain.repository.FeriadosGateway
import java.time.LocalDate
import cl.esucar.tutor.domain.repository.Recuperacion
import cl.esucar.tutor.domain.repository.SesionRemota
import cl.esucar.tutor.domain.repository.UsuariosGateway
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description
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

/** Versión en memoria de avances-service (bitácora + entregas). */
class FakeAvancesGateway(var autor: String = "Estudiante") : AvancesGateway {
    val avances = mutableListOf<Avance>()
    val entregas = mutableListOf<Entrega>()
    var sinConexion = false
    private var siguiente = 1L
    private var reloj = 1_000L
    private fun red() { if (sinConexion) throw IOException("sin conexión") }

    override suspend fun listar(etapa: String?, pendientes: Boolean): List<Avance> {
        red()
        return avances.filter { (etapa == null || it.etapa == etapa) && (!pendientes || !it.revisado) }.sortedByDescending { it.creado }
    }
    override suspend fun crear(etapa: String, texto: String): Avance {
        red(); return Avance(siguiente++, etapa, texto, reloj++, autor).also { avances += it }
    }
    private fun reemplazar(id: Long, cambio: (Avance) -> Avance): Avance {
        val i = avances.indexOfFirst { it.id == id }
        require(i >= 0) { "Avance no encontrado." }
        return cambio(avances[i]).also { avances[i] = it }
    }
    override suspend fun editar(id: Long, texto: String): Avance { red(); return reemplazar(id) { it.copy(texto = texto) } }
    override suspend fun comentar(id: Long, comentario: String): Avance { red(); return reemplazar(id) { it.copy(comentario = comentario, revisor = "Profe") } }
    override suspend fun eliminar(id: Long) { red(); require(avances.removeIf { it.id == id }) { "Avance no encontrado." } }
    override suspend fun entregas(estado: DeliveryStatus?): List<Entrega> { red(); return entregas.filter { estado == null || it.estado == estado } }
    override suspend fun enviarEntrega(etapa: String): Entrega {
        red()
        entregas.removeIf { it.etapa == etapa }
        return Entrega(siguiente++, etapa, autor, DeliveryStatus.SUBMITTED).also { entregas += it }
    }
    override suspend fun revisarEntrega(id: Long, estado: DeliveryStatus, retroalimentacion: String): Entrega {
        red()
        val i = entregas.indexOfFirst { it.id == id }
        require(i >= 0 && entregas[i].estado == DeliveryStatus.SUBMITTED) { "Solo se pueden revisar hitos en estado ENVIADO." }
        return entregas[i].copy(estado = estado, retroalimentacion = retroalimentacion, revisor = "Profe").also { entregas[i] = it }
    }
    override suspend fun resumen(): ResumenAvances {
        red()
        return ResumenAvances(avances.size, avances.count { !it.revisado }, avances.groupingBy { it.etapa }.eachCount(),
            avances.groupBy { it.autorNombre }.map { (n, l) -> ResumenEstudiante(n, l.size, l.count { it.revisado }) },
            entregas.groupingBy { it.estado }.eachCount())
    }
}

/** API externa de feriados simulada. */
class FakeFeriadosGateway(var sinConexion: Boolean = false) : FeriadosGateway {
    var consultas = 0
    override suspend fun feriados(anio: Int): List<Feriado> {
        consultas++
        if (sinConexion) throw IOException("sin conexión")
        return listOf(Feriado(LocalDate.of(anio, 1, 1), "Año Nuevo"), Feriado(LocalDate.of(anio, 9, 18), "Independencia Nacional"),
            Feriado(LocalDate.of(anio, 12, 25), "Navidad"))
    }
}

/** Caché local en memoria (reemplaza SQLite en pruebas JVM). */
class MemoryBitacora : BitacoraStore {
    val guardados = mutableListOf<Avance>()
    override fun listar(etapa: String) = guardados.filter { it.etapa == etapa }.sortedByDescending { it.creado }
    override fun reemplazar(etapa: String, avances: List<Avance>) { guardados.removeIf { it.etapa == etapa }; guardados += avances }
    override fun guardar(avance: Avance) { guardados.removeIf { it.id == avance.id }; guardados += avance }
    override fun eliminar(id: Long) = guardados.removeIf { it.id == id }
}

/** Reemplaza Dispatchers.Main por un despachador de pruebas que ejecuta las corrutinas de inmediato. */
@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(val dispatcher: TestDispatcher = UnconfinedTestDispatcher()) : TestWatcher() {
    override fun starting(description: Description) = Dispatchers.setMain(dispatcher)
    override fun finished(description: Description) = Dispatchers.resetMain()
}

/** Prepara la aplicación de Robolectric con el backend simulado. */
object TestApp {
    val app: TutorApp get() = RuntimeEnvironment.getApplication() as TutorApp

    lateinit var avances: FakeAvancesGateway
        private set

    fun preparar(): FakeUsuariosGateway {
        app.container.sesion.cerrar()
        avances = FakeAvancesGateway().also { app.container.avancesGateway = it }
        app.container.feriadosGateway = FakeFeriadosGateway()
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
