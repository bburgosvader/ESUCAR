package cl.esucar.tutor.ui.gestion

import cl.esucar.tutor.domain.model.*
import cl.esucar.tutor.domain.repository.AvancesGateway
import cl.esucar.tutor.domain.repository.UsuariosGateway
import cl.esucar.tutor.domain.validacion.FieldKind
import cl.esucar.tutor.domain.validacion.FormValidator
import cl.esucar.tutor.ui.comun.FormularioViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

/** Datos del panel de gestión. Cada lista se llena solo si el rol tiene el permiso correspondiente. */
data class GestionDatos(
    val cargado: Boolean = false,
    val entregasPendientes: List<Entrega> = emptyList(),
    val avancesPendientes: List<Avance> = emptyList(),
    val resumen: ResumenAvances? = null,
    val usuarios: List<Usuario> = emptyList(),
)

/**
 * Panel de gestión para profesor guía, coordinador y administrador.
 * Lo que se carga y lo que se permite depende de los permisos polimórficos del [Usuario].
 */
class GestionViewModel(
    private val usuarioActual: () -> Usuario?,
    private val usuarios: () -> UsuariosGateway,
    private val avances: () -> AvancesGateway,
    io: CoroutineDispatcher = Dispatchers.IO,
) : FormularioViewModel(io) {
    var datos = GestionDatos()
        private set

    override fun validar(key: String, valor: String): String? = when {
        key.startsWith(RETRO) -> FormValidator.validate(FieldKind.FEEDBACK, valor)
        key.startsWith(COMENTARIO) -> FormValidator.validate(FieldKind.COMENTARIO, valor)
        else -> null
    }

    private var solicitado = false

    /** Carga automática al abrir la pestaña: una sola vez, aunque falle (para no repetir peticiones). */
    fun cargarSiHaceFalta() { if (!solicitado) cargar() }

    fun cargar() {
        val u = usuarioActual() ?: return
        if (!u.tienePanelGestion) return
        solicitado = true
        ejecutar({
            GestionDatos(
                cargado = true,
                entregasPendientes = if (u.revisaHitos) avances().entregas(DeliveryStatus.SUBMITTED) else emptyList(),
                avancesPendientes = if (u.revisaHitos) avances().listar(pendientes = true) else emptyList(),
                resumen = if (u.veResumen) avances().resumen() else null,
                usuarios = if (u.veUsuarios) usuarios().listar() else emptyList(),
            )
        }) { nuevos -> datos = nuevos }
    }

    /** Aprobar no exige retroalimentación; devolver exige al menos 10 caracteres. */
    fun revisar(entrega: Entrega, aprobar: Boolean): Boolean {
        val u = usuarioActual() ?: return false
        val estado = if (aprobar) DeliveryStatus.APPROVED else DeliveryStatus.IN_PROGRESS
        if (!u.puedeCambiarEstado(entrega.estado, estado, true)) return false
        val key = RETRO + entrega.id
        val retro = draft(key, "")
        if (!edit(key, retro)) return false
        if (!aprobar && retro.trim().length < 10) {
            actualizar { it.copy(errors = it.errors + (key to "Para devolver el hito describe las correcciones (mínimo 10 caracteres).")) }
            return false
        }
        ejecutar({ avances().revisarEntrega(entrega.id, estado, retro.trim()) }) {
            limpiar(key)
            mensaje(if (aprobar) "Hito aprobado" else "Hito devuelto con correcciones")
            datos = datos.copy(entregasPendientes = datos.entregasPendientes.filterNot { e -> e.id == entrega.id })
        }
        return true
    }

    fun comentar(avance: Avance): Boolean {
        if (usuarioActual()?.revisaHitos != true) return false
        val key = COMENTARIO + avance.id
        val texto = draft(key, "")
        if (!edit(key, texto)) return false
        ejecutar({ avances().comentar(avance.id, texto.trim()) }) {
            limpiar(key)
            mensaje("Comentario guardado")
            datos = datos.copy(avancesPendientes = datos.avancesPendientes.filterNot { a -> a.id == avance.id })
        }
        return true
    }

    fun cambiarRol(objetivo: Usuario, rol: Role): Boolean {
        val u = usuarioActual() ?: return false
        if (!u.gestionaUsuarios || objetivo.id == u.id || objetivo.rol == rol) return false
        ejecutar({ usuarios().cambiarRol(objetivo.id, rol) }) { actualizado ->
            mensaje("${actualizado.nombre} ahora es ${actualizado.rol.etiqueta}")
            datos = datos.copy(usuarios = datos.usuarios.map { if (it.id == actualizado.id) actualizado else it })
        }
        return true
    }

    fun eliminarUsuario(objetivo: Usuario): Boolean {
        val u = usuarioActual() ?: return false
        if (!u.gestionaUsuarios || objetivo.id == u.id) return false
        ejecutar({ usuarios().eliminar(objetivo.id) }) {
            mensaje("Cuenta eliminada")
            datos = datos.copy(usuarios = datos.usuarios.filterNot { it.id == objetivo.id })
        }
        return true
    }

    /** Al cambiar de sesión se descartan los datos del usuario anterior. */
    override fun reiniciar() {
        datos = GestionDatos()
        solicitado = false
        super.reiniciar()
    }

    companion object {
        const val RETRO = "retro_"
        const val COMENTARIO = "comentario_"
    }
}
