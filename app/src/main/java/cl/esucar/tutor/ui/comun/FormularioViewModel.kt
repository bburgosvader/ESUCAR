package cl.esucar.tutor.ui.comun

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.esucar.tutor.data.remote.ApiErrors
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Estado común de un formulario: borradores, errores por campo, carga y mensajes. */
data class FormularioState(
    val drafts: Map<String, String> = emptyMap(),
    val errors: Map<String, String> = emptyMap(),
    val touched: Set<String> = emptySet(),
    val busy: Boolean = false,
    val message: String = "",
    val messageId: Int = 0,
    val revision: Int = 0,
)

/**
 * Clase base (herencia) para ViewModels con formularios que llaman al backend.
 * Cada subclase implementa [validar] con sus propias reglas (polimorfismo); la base
 * resuelve borradores, errores, el indicador de carga y la traducción de errores de red.
 */
abstract class FormularioViewModel(protected val io: CoroutineDispatcher) : ViewModel() {
    private val mutable = MutableStateFlow(FormularioState())
    val form: StateFlow<FormularioState> = mutable.asStateFlow()
    val estado: FormularioState get() = mutable.value

    /** Devuelve el mensaje de error del campo o null si es válido. */
    protected abstract fun validar(key: String, valor: String): String?

    protected fun actualizar(cambio: (FormularioState) -> FormularioState) { mutable.value = cambio(mutable.value) }

    fun draft(key: String, fallback: String): String = estado.drafts[key] ?: fallback

    fun edit(key: String, valor: String): Boolean {
        val error = validar(key, valor)
        actualizar {
            it.copy(drafts = it.drafts + (key to valor), touched = it.touched + key,
                errors = if (error == null) it.errors - key else it.errors + (key to error))
        }
        return error == null
    }

    /** Valida todos los campos (sin cortar en el primero) para mostrar todos los errores a la vez. */
    protected fun validarTodos(vararg campos: Pair<String, String>): Boolean =
        campos.map { (key, valor) -> edit(key, valor) }.all { it }

    protected fun limpiar(vararg keys: String) {
        val set = keys.toSet()
        actualizar { it.copy(drafts = it.drafts - set, touched = it.touched - set, errors = it.errors - set) }
    }

    protected fun mensaje(texto: String) = actualizar { it.copy(message = texto, messageId = it.messageId + 1) }

    protected fun refrescar() = actualizar { it.copy(revision = it.revision + 1) }

    /** Descarta borradores y errores (por ejemplo, al cerrar sesión). Las subclases limpian además sus datos. */
    open fun reiniciar() = actualizar { FormularioState(revision = it.revision + 1) }

    /** Ejecuta una llamada al backend fuera del hilo principal y publica el resultado o el error. */
    protected fun <T> ejecutar(accion: suspend () -> T, alTerminar: (T) -> Unit) {
        if (estado.busy) return
        actualizar { it.copy(busy = true, revision = it.revision + 1) }
        viewModelScope.launch {
            val resultado = withContext(io) { runCatching { accion() } }
            actualizar { it.copy(busy = false) }
            resultado.onSuccess(alTerminar).onFailure { mensaje(ApiErrors.mensaje(it)) }
            refrescar()
        }
    }
}
