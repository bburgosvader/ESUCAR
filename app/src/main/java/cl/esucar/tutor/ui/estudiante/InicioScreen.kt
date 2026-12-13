package cl.esucar.tutor.ui.estudiante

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

internal fun TutorScreenHost.home() {
        addText(content, vm.usuario.saludo(), 28f, ink, true)
        addText(content, "Cada avance cuenta. Continúa con tu próximo hito.", 16f, muted)
        val approved = vm.approved
        card(tint = green) { box ->
            addText(box, "MI RUTA ACADÉMICA", 12f, Color.WHITE, true)
            addText(box, "$approved de ${vm.stages.size} hitos aprobados", 25f, Color.WHITE, true)
            box.addView(com.google.android.material.progressindicator.LinearProgressIndicator(this).apply {
                max = vm.stages.size; UiAnimations.progress(this,approved)
                progressTintList = android.content.res.ColorStateList.valueOf(Color.rgb(204, 230, 143))
                contentDescription = "$approved de ${vm.stages.size} hitos aprobados"
            }, LinearLayout.LayoutParams(-1, dp(14)))
            addText(box, "Trabajo de Título I · II · III", 14f, Color.WHITE)
        }
        vm.sincronizarEntregas()
        if (vm.usuario.tienePanelGestion) card(tint = pale) { box ->
            addText(box, vm.usuario.panel, 18f, green, true)
            addText(box, "Revisa hitos, comentarios, resumen o usuarios según tu rol.", 15f, muted)
            button(box, "Ir a Gestión", true) { navigate("Gestión") }
        }
        val next = vm.next
        addText(content, "Próximo paso", 21f, ink, true)
        if (next == null) card { addText(it, "¡Ruta completada! Todos tus hitos están aprobados.", 18f, green, true) }
        else stageCard(next)
        val late = vm.overdue
        if (late > 0) card(tint = Color.rgb(255, 236, 220)) { addText(it, "$late hito(s) con fecha vencida. Revisa tu planificación con el docente.", 16f) }
        calendarioCard()
        feriadosCard()
        button(content, "Explorar guía metodológica", true) { navigate("Guía") }
        button(content, "Resolver una duda") { navigate("Consultas") }
        addText(content, "PROYECTO ACADÉMICO · DSY1105", 12f, muted, true)
        addText(content, "Guías, checklist y notas se guardan en este dispositivo. Cuentas, bitácora y entregas se guardan en los microservicios del proyecto.", 14f, muted)
    }

internal fun TutorScreenHost.stageCard(stage: Stage) {
        val p = vm.progress(stage)
        card { box ->
            addText(box, "${stage.courseLabel.uppercase()}  •  ${p.status.label}", 12f, green, true)
            addText(box, stage.title, 21f, ink, true)
            addText(box, stage.description, 15f, muted)
            addText(box, "Entrega: ${p.date.format(dateFormat)}${if (Rules.overdue(p, LocalDate.now())) " · Vencido" else ""}", 14f, ink, true)
            addText(box, "Lista de avance: ${p.checked.size}/${stage.steps.size}", 14f, muted)
            button(box, "Abrir etapa") { vm.navigate("Guía",stage.id) }
        }
    }

/** Próximas actividades del calendario académico ESUCAR (contenido local, disponible sin conexión). */
internal fun TutorScreenHost.calendarioCard() {
        card { box ->
            addText(box, "Calendario académico ESUCAR", 19f, ink, true)
            addText(box, "Fechas oficiales 2026; la institución puede modificarlas.", 13f, muted)
            val eventos = vm.proximosEventos()
            if (eventos.isEmpty()) addText(box, "El calendario 2026 terminó. Consulta con tu coordinación las fechas del próximo año.", 15f)
            eventos.forEach { e ->
                val fecha = if (e.hasta == e.desde) e.desde.format(dateFormat) else "${e.desde.format(dateFormat)} al ${e.hasta.format(dateFormat)}"
                addText(box, "$fecha · ${e.nombre}", 15f)
            }
        }
    }

/** Datos de la API externa (Nager.Date) integrados al flujo: ayudan a planificar entregas. */
internal fun TutorScreenHost.feriadosCard() {
        vm.cargarFeriados()
        card { box ->
            addText(box, "Próximos feriados en Chile", 19f, ink, true)
            addText(box, "Considéralos al planificar tus entregas. Fuente: API pública date.nager.at", 13f, muted)
            val proximos = vm.ui.proximosFeriados
            when {
                vm.ui.feriadosError.isNotBlank() -> {
                    addText(box, vm.ui.feriadosError, 14f, Color.rgb(160, 32, 32))
                    button(box, "Reintentar") { vm.reintentarFeriados() }
                }
                proximos.isEmpty() -> box.addView(com.google.android.material.progressindicator.LinearProgressIndicator(this).apply {
                    isIndeterminate = true; contentDescription = "Cargando feriados"
                })
                else -> proximos.forEach { f -> addText(box, "${f.fecha.format(dateFormat)} · ${f.nombre}", 15f) }
            }
        }
    }
