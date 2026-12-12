package cl.esucar.tutor.data.remote

import cl.esucar.tutor.domain.model.Role
import cl.esucar.tutor.domain.model.Usuario
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

// ---------- DTO: forma exacta del JSON de usuarios-service ----------
data class UsuarioDto(val id: Long, val nombre: String, val email: String, val rol: String) {
    fun aDominio(): Usuario = Usuario.crear(Role.desdeApi(rol), id, nombre, email)
}
data class SesionDto(val token: String, val usuario: UsuarioDto)
data class RegistroRequest(val nombre: String, val email: String, val password: String)
data class LoginRequest(val email: String, val password: String)
data class RecuperarRequest(val email: String)
data class RecuperarResponse(val mensaje: String, val codigo: String?)
data class RestablecerRequest(val email: String, val codigo: String, val password: String)
data class MensajeResponse(val mensaje: String)
data class PerfilRequest(val nombre: String, val email: String)
data class PasswordRequest(val actual: String, val nueva: String)
data class RolRequest(val rol: String)

/** Endpoints de usuarios-service (puerto 3001). */
interface UsuariosApi {
    @POST("api/auth/registro") suspend fun registro(@Body body: RegistroRequest): SesionDto
    @POST("api/auth/login") suspend fun login(@Body body: LoginRequest): SesionDto
    @POST("api/auth/recuperar") suspend fun recuperar(@Body body: RecuperarRequest): RecuperarResponse
    @POST("api/auth/restablecer") suspend fun restablecer(@Body body: RestablecerRequest): MensajeResponse
    @GET("api/usuarios/me") suspend fun yo(): UsuarioDto
    @PUT("api/usuarios/me") suspend fun actualizarPerfil(@Body body: PerfilRequest): SesionDto
    @PUT("api/usuarios/me/password") suspend fun cambiarPassword(@Body body: PasswordRequest): MensajeResponse
    @GET("api/usuarios") suspend fun listar(): List<UsuarioDto>
    @PUT("api/usuarios/{id}/rol") suspend fun cambiarRol(@Path("id") id: Long, @Body body: RolRequest): UsuarioDto
    @DELETE("api/usuarios/{id}") suspend fun eliminar(@Path("id") id: Long): Response<Unit>
}
