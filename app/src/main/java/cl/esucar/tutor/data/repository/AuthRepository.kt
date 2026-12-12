package cl.esucar.tutor.data.repository

import cl.esucar.tutor.data.local.SesionStore
import cl.esucar.tutor.domain.model.Usuario
import cl.esucar.tutor.domain.repository.Recuperacion
import cl.esucar.tutor.domain.repository.SesionRemota
import cl.esucar.tutor.domain.repository.UsuariosGateway
import cl.esucar.tutor.domain.validacion.AuthValidator
import cl.esucar.tutor.domain.validacion.FieldKind
import cl.esucar.tutor.domain.validacion.FormValidator
import java.util.Locale

/**
 * Autenticación contra usuarios-service. Valida antes de llamar al servidor y guarda
 * la sesión devuelta (token + usuario) en [SesionStore].
 */
class AuthRepository(private val sesion: SesionStore, private val gateway: () -> UsuariosGateway) {
    val currentEmail: String? get() = sesion.email
    val usuario: Usuario? get() = sesion.usuario

    private fun normalizar(email: String) = email.trim().lowercase(Locale.ROOT)
    private fun guardar(remota: SesionRemota) {
        check(sesion.guardar(remota.token, remota.usuario)) { "No se pudo guardar la sesión." }
    }

    suspend fun register(name: String, email: String, password: String) {
        require(FormValidator.validate(FieldKind.NAME, name) == null && AuthValidator.email(email) == null &&
            AuthValidator.password(password) == null) { "Revisa los campos del formulario." }
        guardar(gateway().registrar(name.trim(), normalizar(email), password))
    }

    suspend fun login(email: String, password: String) {
        require(AuthValidator.email(email) == null && password.isNotEmpty()) { "Correo o contraseña incorrectos." }
        guardar(gateway().login(normalizar(email), password))
    }

    suspend fun solicitarRecuperacion(email: String): Recuperacion {
        require(AuthValidator.email(email) == null) { "Escribe un correo válido." }
        return gateway().recuperar(normalizar(email))
    }

    suspend fun restablecer(email: String, codigo: String, password: String): String {
        require(AuthValidator.codigo(codigo) == null) { "El código tiene 6 dígitos." }
        require(AuthValidator.password(password) == null) { "Usa una contraseña de 8 a 128 caracteres." }
        return gateway().restablecer(normalizar(email), codigo.trim(), password)
    }

    suspend fun actualizarPerfil(nombre: String, email: String) {
        checkNotNull(sesion.usuario) { "Tu sesión terminó. Inicia sesión nuevamente." }
        guardar(gateway().actualizarPerfil(nombre.trim(), normalizar(email)))
    }

    suspend fun cambiarPassword(actual: String, nueva: String): String {
        checkNotNull(sesion.usuario) { "Tu sesión terminó. Inicia sesión nuevamente." }
        return gateway().cambiarPassword(actual, nueva)
    }

    fun logout() { sesion.cerrar() }
}
