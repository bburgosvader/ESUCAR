package cl.esucar.tutor.ui.perfil

import cl.esucar.tutor.data.repository.AuthRepository
import cl.esucar.tutor.domain.model.Usuario
import cl.esucar.tutor.domain.validacion.AuthValidator
import cl.esucar.tutor.domain.validacion.FieldKind
import cl.esucar.tutor.domain.validacion.FormValidator
import cl.esucar.tutor.ui.comun.FormularioViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

/** Modificación de perfil y cambio de contraseña contra usuarios-service. */
class PerfilViewModel(
    private val auth: AuthRepository,
    io: CoroutineDispatcher = Dispatchers.IO,
) : FormularioViewModel(io) {
    val usuario: Usuario? get() = auth.usuario

    override fun validar(key: String, valor: String): String? = when (key) {
        NOMBRE -> FormValidator.validate(FieldKind.NAME, valor)
        EMAIL -> AuthValidator.email(valor)
        ACTUAL -> if (valor.isEmpty()) "Escribe tu contraseña actual." else null
        NUEVA -> AuthValidator.password(valor)
        CONFIRMACION -> AuthValidator.confirmacion(valor, draft(NUEVA, ""))
        else -> null
    }

    fun guardarPerfil(): Boolean {
        val actual = auth.usuario ?: return false
        val nombre = draft(NOMBRE, actual.nombre)
        val email = draft(EMAIL, actual.email)
        if (!validarTodos(NOMBRE to nombre, EMAIL to email)) return false
        ejecutar({ auth.actualizarPerfil(nombre, email) }) {
            limpiar(NOMBRE, EMAIL)
            mensaje("Perfil actualizado")
        }
        return true
    }

    fun cambiarPassword(): Boolean {
        val actual = draft(ACTUAL, "")
        val nueva = draft(NUEVA, "")
        val confirmacion = draft(CONFIRMACION, "")
        if (!validarTodos(ACTUAL to actual, NUEVA to nueva, CONFIRMACION to confirmacion)) return false
        ejecutar({ auth.cambiarPassword(actual, nueva) }) { respuesta ->
            limpiar(ACTUAL, NUEVA, CONFIRMACION)
            mensaje(respuesta)
        }
        return true
    }

    companion object {
        const val NOMBRE = "perfil_nombre"
        const val EMAIL = "perfil_email"
        const val ACTUAL = "pw_actual"
        const val NUEVA = "pw_nueva"
        const val CONFIRMACION = "pw_confirmacion"
    }
}
