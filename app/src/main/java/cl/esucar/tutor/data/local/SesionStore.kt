package cl.esucar.tutor.data.local

import android.content.Context
import cl.esucar.tutor.domain.model.Role
import cl.esucar.tutor.domain.model.Usuario

/**
 * Almacenamiento LOCAL de la sesión (SharedPreferences): token JWT y datos básicos del usuario
 * para recordar el ingreso. Las cuentas y contraseñas viven en el backend, nunca en el teléfono.
 */
class SesionStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE)

    val token: String? get() = prefs.getString(TOKEN, null)

    val usuario: Usuario?
        get() {
            val id = prefs.getLong(ID, -1)
            val rol = prefs.getString(ROL, null)
            if (token.isNullOrBlank() || id < 0 || rol == null) return null
            return runCatching {
                Usuario.crear(Role.desdeApi(rol), id, prefs.getString(NOMBRE, "").orEmpty(), prefs.getString(EMAIL, "").orEmpty())
            }.getOrNull()
        }

    val email: String? get() = usuario?.email

    /** Archivo de progreso local de la cuenta activa. Se identifica por id para sobrevivir a un cambio de correo. */
    val dataFile: String get() = usuario?.let { "tutor_user_${it.id}" } ?: "tutor_v1"

    fun guardar(token: String, usuario: Usuario): Boolean = prefs.edit()
        .putString(TOKEN, token).putLong(ID, usuario.id).putString(ROL, usuario.rol.api)
        .putString(NOMBRE, usuario.nombre).putString(EMAIL, usuario.email)
        .commit()

    fun cerrar(): Boolean = prefs.edit().clear().commit()

    companion object {
        const val ARCHIVO = "sesion_v2"
        private const val TOKEN = "token"
        private const val ID = "id"
        private const val ROL = "rol"
        private const val NOMBRE = "nombre"
        private const val EMAIL = "email"
    }
}
