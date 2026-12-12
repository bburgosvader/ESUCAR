package cl.esucar.tutor.domain.repository

import cl.esucar.tutor.domain.model.Role
import cl.esucar.tutor.domain.model.Usuario

/** Sesión entregada por usuarios-service: token JWT + usuario con su rol. */
class SesionRemota(val token: String, val usuario: Usuario)

/** Respuesta de la solicitud de recuperación. [codigo] solo viene en modo demo (sin servidor de correo). */
data class Recuperacion(val mensaje: String, val codigo: String?)

/**
 * Contrato del microservicio de usuarios. La implementación real usa Retrofit
 * (data/remote/RemoteUsuariosGateway); las pruebas usan una versión en memoria.
 */
interface UsuariosGateway {
    suspend fun registrar(nombre: String, email: String, password: String): SesionRemota
    suspend fun login(email: String, password: String): SesionRemota
    suspend fun recuperar(email: String): Recuperacion
    suspend fun restablecer(email: String, codigo: String, password: String): String
    suspend fun actualizarPerfil(nombre: String, email: String): SesionRemota
    suspend fun cambiarPassword(actual: String, nueva: String): String
    suspend fun listar(): List<Usuario>
    suspend fun cambiarRol(id: Long, rol: Role): Usuario
    suspend fun eliminar(id: Long)
}
