package cl.esucar.tutor.domain.model

/**
 * Roles que reconoce el backend (usuarios-service). [api] es el valor que viaja en el JSON.
 */
enum class Role(val api: String, val etiqueta: String) {
    STUDENT("ESTUDIANTE", "Estudiante"),
    TEACHER("PROFESOR", "Profesor guía"),
    COORDINATOR("COORDINADOR", "Coordinador"),
    ADMIN("ADMINISTRADOR", "Administrador");

    companion object {
        fun desdeApi(valor: String): Role = entries.firstOrNull { it.api == valor }
            ?: throw IllegalArgumentException("Rol desconocido: $valor")
    }
}

/**
 * Jerarquía de usuarios (POO): cada subclase define sus privilegios sobrescribiendo
 * propiedades y métodos. La interfaz y los ViewModels consultan los permisos al objeto
 * en vez de preguntar "¿qué rol eres?" (polimorfismo).
 *
 *            Usuario (abstracta)
 *           /        |         \
 *   Estudiante    Docente      Administrador
 *                 /      \
 *        ProfesorGuia   Coordinador
 */
abstract class Usuario(val id: Long, val nombre: String, val email: String) {
    abstract val rol: Role
    /** Título que se muestra en la cabecera de la app. */
    abstract val panel: String

    /** Puede marcar la lista, escribir notas, vincular documentos y registrar entregas. */
    open val trabajaEtapas: Boolean = false
    /** Puede crear, editar y eliminar sus propios avances en la bitácora. */
    open val registraAvances: Boolean = false
    /** Puede aprobar o devolver hitos y comentar avances. */
    open val revisaHitos: Boolean = false
    /** Puede editar fechas, formato y criterios de cada etapa. */
    open val editaPauta: Boolean = false
    /** Ve el resumen general de avances de todos los estudiantes. */
    open val veResumen: Boolean = false
    /** Ve el listado de usuarios registrados. */
    open val veUsuarios: Boolean = false
    /** Cambia roles y elimina cuentas. */
    open val gestionaUsuarios: Boolean = false
    /** Tiene la pestaña "Gestión" en la barra inferior. */
    val tienePanelGestion: Boolean get() = revisaHitos || veResumen || veUsuarios

    /** Regla de negocio de los estados de entrega; cada rol la implementa a su manera. */
    abstract fun puedeCambiarEstado(desde: DeliveryStatus, hacia: DeliveryStatus, listaCompleta: Boolean): Boolean

    open fun saludo(): String = "Hola, ${nombre.substringBefore(' ').ifBlank { rol.etiqueta }}"

    override fun toString(): String = "${rol.etiqueta}($email)"

    companion object {
        /** Fábrica: crea la subclase correcta según el rol recibido del backend. */
        fun crear(rol: Role, id: Long = 0, nombre: String = "", email: String = ""): Usuario = when (rol) {
            Role.STUDENT -> Estudiante(id, nombre, email)
            Role.TEACHER -> ProfesorGuia(id, nombre, email)
            Role.COORDINATOR -> Coordinador(id, nombre, email)
            Role.ADMIN -> Administrador(id, nombre, email)
        }
    }
}

class Estudiante(id: Long, nombre: String, email: String) : Usuario(id, nombre, email) {
    override val rol = Role.STUDENT
    override val panel = "Tu trabajo de título, paso a paso."
    override val trabajaEtapas = true
    override val registraAvances = true
    override fun puedeCambiarEstado(desde: DeliveryStatus, hacia: DeliveryStatus, listaCompleta: Boolean) =
        (desde == DeliveryStatus.NOT_STARTED && hacia == DeliveryStatus.IN_PROGRESS) ||
            (desde == DeliveryStatus.IN_PROGRESS && hacia == DeliveryStatus.SUBMITTED && listaCompleta)
}

/** Comportamiento común de quienes revisan: aprobar o devolver un hito enviado. */
abstract class Docente(id: Long, nombre: String, email: String) : Usuario(id, nombre, email) {
    override val revisaHitos = true
    override val editaPauta = true
    override fun puedeCambiarEstado(desde: DeliveryStatus, hacia: DeliveryStatus, listaCompleta: Boolean) =
        desde == DeliveryStatus.SUBMITTED && (hacia == DeliveryStatus.APPROVED || hacia == DeliveryStatus.IN_PROGRESS)
}

class ProfesorGuia(id: Long, nombre: String, email: String) : Docente(id, nombre, email) {
    override val rol = Role.TEACHER
    override val panel = "Panel del profesor guía"
}

class Coordinador(id: Long, nombre: String, email: String) : Docente(id, nombre, email) {
    override val rol = Role.COORDINATOR
    override val panel = "Panel de coordinación académica"
    override val veResumen = true
    override val veUsuarios = true
}

class Administrador(id: Long, nombre: String, email: String) : Usuario(id, nombre, email) {
    override val rol = Role.ADMIN
    override val panel = "Administración del sistema"
    override val veResumen = true
    override val veUsuarios = true
    override val gestionaUsuarios = true
    /** El administrador gestiona cuentas, no evalúa trabajos. */
    override fun puedeCambiarEstado(desde: DeliveryStatus, hacia: DeliveryStatus, listaCompleta: Boolean) = false
}
