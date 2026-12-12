package cl.esucar.tutor.ui.perfil

import cl.esucar.tutor.domain.model.*
import cl.esucar.tutor.domain.validacion.*
import cl.esucar.tutor.domain.repository.*
import cl.esucar.tutor.data.repository.Repository
import cl.esucar.tutor.data.remote.ContentSync
import cl.esucar.tutor.data.remote.ContentSyncService
import cl.esucar.tutor.nativo.*
import cl.esucar.tutor.ui.navegacion.*
import cl.esucar.tutor.ui.components.*
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import java.text.NumberFormat
import cl.esucar.tutor.data.remote.ProductosApi
import android.Manifest
import android.app.*
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter

import cl.esucar.tutor.ui.estudiante.*
import cl.esucar.tutor.ui.perfil.*
import cl.esucar.tutor.ui.profesor.*
import cl.esucar.tutor.ui.theme.TutorTheme
import cl.esucar.tutor.R

internal fun TutorScreenHost.settings() {
        addText(content, "Tu espacio de estudio", 28f, ink, true)
        addText(content,auth.state.value.session.orEmpty(),14f,green)
        button(content,"Cerrar sesión") {
            AlertDialog.Builder(this).setTitle("Cerrar sesión")
                .setMessage("Tus avances quedarán guardados en esta cuenta local.")
                .setNegativeButton("Cancelar",null).setPositiveButton("Cerrar sesión") { _,_ -> auth.logout() }.show()
        }
        val cuenta = perfil.usuario
        val form = perfil.estado
        card { box ->
            addText(box, "Tu cuenta", 20f, ink, true)
            addText(box, "Rol: ${vm.usuario.rol.etiqueta}", 16f, green, true)
            addText(box, "Los cambios se guardan en el microservicio de usuarios.", 14f, muted)
            formInput(perfil, perfilFields, box, "Nombre completo", cuenta?.nombre.orEmpty(), PerfilViewModel.NOMBRE, "Obligatorio · de 2 a 60 caracteres")
            formInput(perfil, perfilFields, box, "Correo de la cuenta", cuenta?.email.orEmpty(), PerfilViewModel.EMAIL, "Correo válido · se usa para iniciar sesión", email = true)
            busyButton(box, "Guardar perfil", form.busy) { if (!perfil.guardarPerfil()) focusFirstFormError(perfilFields, perfil) }
        }
        card { box ->
            addText(box, "Cambiar contraseña", 20f, ink, true)
            formInput(perfil, perfilFields, box, "Contraseña actual", "", PerfilViewModel.ACTUAL, "La que usas hoy para ingresar", password = true)
            formInput(perfil, perfilFields, box, "Nueva contraseña", "", PerfilViewModel.NUEVA, "De 8 a 128 caracteres", password = true)
            formInput(perfil, perfilFields, box, "Confirmar nueva contraseña", "", PerfilViewModel.CONFIRMACION, "Repite la nueva contraseña", password = true)
            busyButton(box, "Cambiar contraseña", form.busy, primary = false) { if (!perfil.cambiarPassword()) focusFirstFormError(perfilFields, perfil) }
        }
        card { box ->
            addText(box, "Recordatorios de entrega", 20f, ink, true)
            addText(box, "Aviso local a las 09:00 del día anterior; si ya pasó, se programa para las 09:00 del día de entrega. Android puede retrasarlo para ahorrar batería.", 15f, muted)
            val toggle = com.google.android.material.materialswitch.MaterialSwitch(this).apply {
                text = "Activar recordatorios"; textSize = 16f; minHeight = dp(56); isChecked = vm.reminders
                setOnCheckedChangeListener { _, enabled ->
                    vm.setReminders(enabled)
                    if (enabled && android.os.Build.VERSION.SDK_INT >= 33 && !Reminders.allowed(this@settings))
                        notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    Reminders.schedule(this@settings)
                }
            }
            box.addView(toggle)
            button(box, "Probar notificación") {
                if (!Reminders.allowed(this)) toast("Autoriza las notificaciones en Ajustes de Android.")
                else { Reminders.show(this, 999, "Tutor Virtual ESUCAR", "Tus recordatorios están disponibles. Revisa tus próximas entregas."); toast("Notificación de prueba enviada") }
            }
        }
        card { box ->
            addText(box, "Contenidos sin conexión", 20f, ink, true)
            addText(box, "Guías y avances siempre disponibles. Puedes agregar FAQ desde una fuente JSON HTTPS del docente. No se suben tus notas ni documentos.", 15f, muted)
            val endpoint = input(box,"URL de actualización (opcional)",vm.endpoint,false,"endpoint",FieldKind.ENDPOINT,"HTTPS · dejar vacío desactiva la actualización remota")
            endpoint.inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_URI
            addText(box, vm.syncTime, 14f, green)
            button(box, "Guardar fuente") {
                if(vm.saveEndpoint()) ContentSyncService.schedule(this) else focusFirstError()
            }
            syncStatus=label(vm.ui.syncMessage,14f,muted).also { it.accessibilityLiveRegion=View.ACCESSIBILITY_LIVE_REGION_POLITE; box.addView(it) }
            syncSpinner=com.google.android.material.progressindicator.CircularProgressIndicator(this).apply { isIndeterminate=true; contentDescription="Actualizando preguntas"; visibility=if(vm.ui.busy) View.VISIBLE else View.GONE }.also { box.addView(it,LinearLayout.LayoutParams(dp(40),dp(40))) }
            button(box,"Actualizar ahora") {
                val appContext=applicationContext
                vm.synchronize { ContentSync.update(appContext) }
            }
            syncButton=(box.getChildAt(box.childCount-1) as Button).apply { isEnabled=!vm.ui.busy }
        }

        card { box ->
            addText(box, "Productos demo (API externa)", 20f, ink, true)
            addText(box, "Demostración de consumo de una API REST por HTTPS. Los productos son datos ficticios y no se guardan en el dispositivo.", 15f, muted)
            button(box, "Cargar productos") { cargarProductos() }
            productosBox = column().also { box.addView(it) }
            mostrarProductos()
        }

        card { box ->
            addText(box, "Acerca del proyecto", 20f, ink, true)
            addText(box, "Tutor Virtual · DSY1105 · v2.0\nProyecto académico basado en el caso ESUCAR. No es una aplicación oficial de Carabineros de Chile.\n\nAlmacenamiento externo: cuentas, roles, bitácora y entregas en los microservicios propios (usuarios-service y avances-service).\nAlmacenamiento local: sesión, checklist, notas, documentos vinculados y copia de la bitácora para uso sin conexión.\nAPIs externas: productos demo y feriados de Chile (date.nager.at).", 15f, muted)
        }
    }

private fun TutorScreenHost.cargarProductos() {
    if (productosCargando) return
    productosCargando = true
    mostrarProductos()
    lifecycleScope.launch {
        val resultado = withContext(Dispatchers.IO) { runCatching { ProductosApi.obtener() } }
        productosCargando = false
        resultado.onSuccess { productos = it }
            .onFailure { toast("No se pudieron cargar los productos: ${it.message ?: "revisa tu conexión"}") }
        mostrarProductos()
    }
}

private fun TutorScreenHost.mostrarProductos() {
    val box = productosBox ?: return
    box.removeAllViews()
    if (productosCargando) {
        box.addView(com.google.android.material.progressindicator.CircularProgressIndicator(this).apply {
            isIndeterminate = true; contentDescription = "Cargando productos"
        }, LinearLayout.LayoutParams(dp(40), dp(40)))
        return
    }
    val lista = productos ?: return
    if (lista.isEmpty()) { addText(box, "La API no devolvió productos.", 14f, muted); return }
    val precio = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-CL"))
    addText(box, "${lista.size} productos recibidos", 14f, green, true)
    lista.forEach { p ->
        card(box, pale) { item ->
            addText(item, p.nombre, 17f, ink, true)
            addText(item, p.descripcion, 14f, muted)
            addText(item, "${precio.format(p.precio)} · ${p.categoria} · ${if (p.stock > 0) "Stock: ${p.stock}" else "Sin stock"}", 14f, green)
        }
    }
}
