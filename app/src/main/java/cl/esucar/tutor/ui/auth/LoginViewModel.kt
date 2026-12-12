package cl.esucar.tutor.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.esucar.tutor.data.remote.ApiErrors
import cl.esucar.tutor.data.repository.AuthRepository
import cl.esucar.tutor.domain.validacion.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

/**
 * Estado de la pantalla de acceso. Modos: ingreso, registro y recuperación de contraseña
 * (paso 1: pedir código · paso 2: código + nueva contraseña).
 */
data class LoginState(val email: String="",val name: String="",val password: String="",val confirmation: String="",
    val register: Boolean=false,val recover: Boolean=false,val codeSent: Boolean=false,val code: String="",val demoCode: String?=null,
    val busy: Boolean=false,val errors: Map<String,String> = emptyMap(),val message: String="",val info: String="",val session: String?=null)

class LoginViewModel(
    private val repository: AuthRepository,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {
    private val mutable=MutableStateFlow(LoginState(session=repository.currentEmail))
    val state=mutable.asStateFlow()

    private fun validar(key: String,value: String,s: LoginState): String? = when(key) {
        "email" -> AuthValidator.email(value)
        "password" -> AuthValidator.password(value)
        "name" -> FormValidator.validate(FieldKind.NAME,value)
        "code" -> AuthValidator.codigo(value)
        "confirmation" -> AuthValidator.confirmacion(value,s.password)
        else -> null
    }

    fun edit(key: String,value: String) {
        val s=state.value
        val next=when(key) { "email"->s.copy(email=value); "name"->s.copy(name=value); "password"->s.copy(password=value); "code"->s.copy(code=value); else->s.copy(confirmation=value) }
        val error=validar(key,value,next)
        mutable.value=next.copy(errors=if(error==null) s.errors-key else s.errors+(key to error),message="")
    }

    fun mode(register: Boolean) { if(!state.value.busy) mutable.value=LoginState(register=register,email=state.value.email) }

    fun recover(active: Boolean) { if(!state.value.busy) mutable.value=LoginState(recover=active,email=state.value.email) }

    fun submit() {
        val s=state.value; if(s.busy) return
        val errors=mutableMapOf<String,String>()
        AuthValidator.email(s.email)?.let { errors["email"]=it }
        if(s.recover && !s.codeSent) { return enviar(s,errors) { pedirCodigo(s) } }
        AuthValidator.password(s.password)?.let { errors["password"]=it }
        if(s.recover) {
            AuthValidator.codigo(s.code)?.let { errors["code"]=it }
            AuthValidator.confirmacion(s.confirmation,s.password)?.let { errors["confirmation"]=it }
            return enviar(s,errors) { restablecer(s) }
        }
        if(s.register) {
            FormValidator.validate(FieldKind.NAME,s.name)?.let { errors["name"]=it }
            AuthValidator.confirmacion(s.confirmation,s.password)?.let { errors["confirmation"]=it }
        }
        enviar(s,errors) { ingresar(s) }
    }

    private fun enviar(s: LoginState,errors: Map<String,String>,accion: suspend () -> LoginState) {
        if(errors.isNotEmpty()) { mutable.value=s.copy(errors=errors); return }
        mutable.value=s.copy(busy=true,errors=emptyMap(),message="")
        viewModelScope.launch {
            val result=withContext(io) { runCatching { accion() } }
            mutable.value=result.getOrElse { s.copy(password="",confirmation="",message=ApiErrors.mensaje(it)) }
        }
    }

    private suspend fun ingresar(s: LoginState): LoginState {
        if(s.register) repository.register(s.name,s.email,s.password) else repository.login(s.email,s.password)
        return LoginState(session=repository.currentEmail)
    }

    private suspend fun pedirCodigo(s: LoginState): LoginState {
        val r=repository.solicitarRecuperacion(s.email)
        return s.copy(codeSent=true,demoCode=r.codigo,info=r.mensaje,busy=false)
    }

    private suspend fun restablecer(s: LoginState): LoginState {
        val mensaje=repository.restablecer(s.email,s.code,s.password)
        return LoginState(email=s.email,info=mensaje)
    }

    fun logout() { if(!state.value.busy) { repository.logout(); mutable.value=LoginState() } }
}
