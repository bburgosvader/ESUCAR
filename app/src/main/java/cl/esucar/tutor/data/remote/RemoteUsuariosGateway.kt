package cl.esucar.tutor.data.remote

import cl.esucar.tutor.domain.model.Role
import cl.esucar.tutor.domain.model.Usuario
import cl.esucar.tutor.domain.repository.Recuperacion
import cl.esucar.tutor.domain.repository.SesionRemota
import cl.esucar.tutor.domain.repository.UsuariosGateway
import retrofit2.HttpException

/** Adapta UsuariosApi (Retrofit + DTO) al contrato del dominio. */
class RemoteUsuariosGateway(private val api: UsuariosApi) : UsuariosGateway {
    private fun SesionDto.aDominio() = SesionRemota(token, usuario.aDominio())

    override suspend fun registrar(nombre: String, email: String, password: String) =
        api.registro(RegistroRequest(nombre, email, password)).aDominio()
    override suspend fun login(email: String, password: String) =
        api.login(LoginRequest(email, password)).aDominio()
    override suspend fun recuperar(email: String): Recuperacion =
        api.recuperar(RecuperarRequest(email)).let { Recuperacion(it.mensaje, it.codigo) }
    override suspend fun restablecer(email: String, codigo: String, password: String) =
        api.restablecer(RestablecerRequest(email, codigo, password)).mensaje
    override suspend fun actualizarPerfil(nombre: String, email: String) =
        api.actualizarPerfil(PerfilRequest(nombre, email)).aDominio()
    override suspend fun cambiarPassword(actual: String, nueva: String) =
        api.cambiarPassword(PasswordRequest(actual, nueva)).mensaje
    override suspend fun listar(): List<Usuario> = api.listar().map { it.aDominio() }
    override suspend fun cambiarRol(id: Long, rol: Role): Usuario = api.cambiarRol(id, RolRequest(rol.api)).aDominio()
    override suspend fun eliminar(id: Long) {
        val respuesta = api.eliminar(id)
        if (!respuesta.isSuccessful) throw HttpException(respuesta)
    }
}
