package cl.esucar.tutor.ui.gestion

import android.app.AlertDialog
import android.graphics.Color
import android.widget.LinearLayout
import cl.esucar.tutor.data.local.Catalog
import cl.esucar.tutor.domain.model.DeliveryStatus
import cl.esucar.tutor.domain.model.Role
import cl.esucar.tutor.ui.components.*
import cl.esucar.tutor.ui.navegacion.TutorScreenHost
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val fechaHora = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
private fun tituloEtapa(id: String) = Catalog.stages.firstOrNull { it.id == id }?.title ?: id

/** Pestaña "Gestión": su contenido cambia según los permisos del rol que inició sesión. */
internal fun TutorScreenHost.gestionScreen() {
    val usuario = vm.usuario
    val datos = gestion.datos
    val busy = gestion.estado.busy
    addText(content, "Gestión", 28f, ink, true)
    addText(content, usuario.panel, 16f, muted)
    if (!datos.cargado && !busy) gestion.cargar()
    busyButton(content, "Actualizar datos del servidor", busy, primary = false) { gestion.cargar() }
    if (busy && !datos.cargado) {
        content.addView(com.google.android.material.progressindicator.CircularProgressIndicator(this).apply {
            isIndeterminate = true; contentDescription = "Cargando panel"
        }, LinearLayout.LayoutParams(dp(40), dp(40)))
        return
    }
    if (usuario.revisaHitos) {
        revisionEntregas(datos)
        revisionAvances(datos)
    }
    if (usuario.veResumen) resumen(datos)
    if (usuario.veUsuarios) usuarios(datos)
}

private fun TutorScreenHost.revisionEntregas(datos: GestionDatos) = card { box ->
    addText(box, "Hitos enviados para revisión", 20f, ink, true)
    if (datos.entregasPendientes.isEmpty()) addText(box, "No hay hitos pendientes de revisión.", 14f, muted)
    datos.entregasPendientes.forEach { entrega ->
        card(box, pale) { item ->
            addText(item, entrega.autorNombre, 17f, ink, true)
            addText(item, tituloEtapa(entrega.etapa), 15f, green, true)
            formInput(gestion, gestionFields, item, "Retroalimentación", "", GestionViewModel.RETRO + entrega.id,
                "Opcional al aprobar · mínimo 10 caracteres al devolver", multiline = true)
            busyButton(item, "Aprobar hito", gestion.estado.busy) { gestion.revisar(entrega, aprobar = true) }
            busyButton(item, "Solicitar correcciones", gestion.estado.busy, primary = false) {
                if (!gestion.revisar(entrega, aprobar = false)) focusFirstFormError(gestionFields, gestion)
            }
        }
    }
}

private fun TutorScreenHost.revisionAvances(datos: GestionDatos) = card { box ->
    addText(box, "Avances sin comentario", 20f, ink, true)
    if (datos.avancesPendientes.isEmpty()) addText(box, "Todos los avances tienen comentario.", 14f, muted)
    datos.avancesPendientes.forEach { avance ->
        card(box, pale) { item ->
            val fecha = Instant.ofEpochMilli(avance.creado).atZone(ZoneId.systemDefault()).format(fechaHora)
            addText(item, "${avance.autorNombre} · ${tituloEtapa(avance.etapa)}", 15f, green, true)
            addText(item, fecha, 13f, muted)
            addText(item, avance.texto)
            formInput(gestion, gestionFields, item, "Comentario", "", GestionViewModel.COMENTARIO + avance.id,
                "De 3 a 1000 caracteres", multiline = true)
            busyButton(item, "Guardar comentario", gestion.estado.busy) {
                if (!gestion.comentar(avance)) focusFirstFormError(gestionFields, gestion)
            }
        }
    }
}

private fun TutorScreenHost.resumen(datos: GestionDatos) = card { box ->
    addText(box, "Resumen general", 20f, ink, true)
    val r = datos.resumen
    if (r == null) { addText(box, "Sin datos.", 14f, muted); return@card }
    addText(box, "${r.total} avances registrados · ${r.sinRevisar} sin comentario", 16f, green, true)
    val entregas = DeliveryStatus.entries.filter { it != DeliveryStatus.NOT_STARTED }
        .joinToString(" · ") { "${it.label}: ${r.entregas[it] ?: 0}" }
    addText(box, "Hitos — $entregas", 15f)
    if (r.porEstudiante.isNotEmpty()) addText(box, "Por estudiante", 17f, ink, true)
    r.porEstudiante.forEach { addText(box, "• ${it.nombre}: ${it.total} avances (${it.revisados} revisados)", 15f) }
    if (r.porEtapa.isNotEmpty()) addText(box, "Por etapa", 17f, ink, true)
    r.porEtapa.forEach { (etapa, total) -> addText(box, "• ${tituloEtapa(etapa)}: $total", 15f) }
}

private fun TutorScreenHost.usuarios(datos: GestionDatos) = card { box ->
    val actual = gestionUsuarioActual()
    val puedeGestionar = vm.usuario.gestionaUsuarios
    addText(box, "Usuarios registrados (${datos.usuarios.size})", 20f, ink, true)
    if (!puedeGestionar) addText(box, "Solo el administrador puede cambiar roles o eliminar cuentas.", 14f, muted)
    Role.entries.forEach { rol ->
        val grupo = datos.usuarios.filter { it.rol == rol }
        if (grupo.isEmpty()) return@forEach
        addText(box, "${rol.etiqueta} (${grupo.size})", 16f, green, true)
        grupo.forEach { u ->
            card(box, pale) { item ->
                addText(item, u.nombre, 16f, ink, true)
                addText(item, u.email, 14f, muted)
                if (puedeGestionar && u.id != actual) {
                    busyButton(item, "Cambiar rol", gestion.estado.busy, primary = false) {
                        val roles = Role.entries.toTypedArray()
                        var elegido = roles.indexOf(u.rol)
                        AlertDialog.Builder(this).setTitle("Rol de ${u.nombre}")
                            .setSingleChoiceItems(roles.map { it.etiqueta }.toTypedArray(), elegido) { _, i -> elegido = i }
                            .setNegativeButton("Cancelar", null)
                            .setPositiveButton("Guardar") { _, _ -> gestion.cambiarRol(u, roles[elegido]) }.show()
                    }
                    busyButton(item, "Eliminar cuenta", gestion.estado.busy, primary = false) {
                        AlertDialog.Builder(this).setTitle("Eliminar cuenta")
                            .setMessage("Se eliminará la cuenta de ${u.email}. Esta acción no se puede deshacer.")
                            .setNegativeButton("Cancelar", null)
                            .setPositiveButton("Eliminar") { _, _ -> gestion.eliminarUsuario(u) }.show()
                    }
                } else if (u.id == actual) addText(item, "Tu cuenta", 13f, Color.rgb(90, 90, 90))
            }
        }
    }
}

private fun TutorScreenHost.gestionUsuarioActual(): Long? = (application as cl.esucar.tutor.TutorApp).container.sesion.usuario?.id
