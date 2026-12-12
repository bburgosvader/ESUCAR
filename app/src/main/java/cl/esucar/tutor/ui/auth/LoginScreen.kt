package cl.esucar.tutor.ui.auth

import android.graphics.Color
import android.text.InputType
import android.text.method.PasswordTransformationMethod
import android.widget.*
import cl.esucar.tutor.ui.components.*
import cl.esucar.tutor.ui.navegacion.TutorScreenHost

internal fun TutorScreenHost.loginScreen() {
    val state=auth.state.value
    addText(content,"Bienvenido a tu tutor virtual",24f,ink,true)
    addText(content,"Tu guía para avanzar en Trabajo de Título.",15f,muted)
    val titulo=when {
        state.recover -> "Recuperar contraseña"
        state.register -> "Crear tu cuenta"
        else -> "Inicia sesión"
    }
    card { box ->
        addText(box,titulo,24f,ink,true)
        fun field(key: String,title: String,value: String,hint: String,password: Boolean=false) {
            val component=ValidatedField(this,title,value,false,hint)
            component.editor.isSaveEnabled=false
            component.editor.inputType=when {
                password -> InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
                key=="email" -> InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
                key=="code" -> InputType.TYPE_CLASS_NUMBER
                else -> InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS
            }
            if(password) component.editor.transformationMethod=PasswordTransformationMethod.getInstance()
            authFields[key]=component; box.addView(component)
            watch(component.editor) { auth.edit(key,it) }
            component.showResult(state.errors[key],false)
        }
        if(state.info.isNotBlank()) addText(box,state.info,14f,green,true)
        when {
            state.recover && !state.codeSent -> {
                addText(box,"Escribe el correo de tu cuenta y te daremos un código de 6 dígitos válido por 15 minutos.",14f,muted)
                field("email","Correo electrónico",state.email,"Correo de tu cuenta")
            }
            state.recover -> {
                state.demoCode?.let { codigo ->
                    card(box,pale) { aviso ->
                        addText(aviso,"Código de recuperación (modo demo)",14f,green,true)
                        addText(aviso,codigo,26f,ink,true)
                        addText(aviso,"En producción este código llegaría por correo.",13f,muted)
                    }
                }
                field("code","Código de 6 dígitos",state.code,"Solo números")
                field("password","Nueva contraseña",state.password,"De 8 a 128 caracteres",true)
                field("confirmation","Confirmar contraseña",state.confirmation,"Repite la nueva contraseña",true)
            }
            else -> {
                if(state.register) field("name","Nombre completo",state.name,"De 2 a 60 caracteres")
                field("email","Correo electrónico",state.email,"Correo de tu cuenta")
                field("password","Contraseña",state.password,"De 8 a 128 caracteres",true)
                if(state.register) field("confirmation","Confirmar contraseña",state.confirmation,"Repite la contraseña",true)
            }
        }
        if(authFields.containsKey("password")) box.addView(com.google.android.material.checkbox.MaterialCheckBox(this).apply {
            text="Mostrar contraseña"; minHeight=dp(48)
            setOnCheckedChangeListener { _,shown ->
                listOf("password","confirmation").forEach { key -> authFields[key]?.editor?.let { edit ->
                    edit.transformationMethod=if(shown) null else PasswordTransformationMethod.getInstance(); edit.setSelection(edit.text?.length ?: 0)
                } }
            }
        })
        authError=label(state.message,14f,Color.rgb(160,32,32)).also { it.accessibilityLiveRegion=android.view.View.ACCESSIBILITY_LIVE_REGION_POLITE; box.addView(it) }
        if(state.busy) box.addView(com.google.android.material.progressindicator.CircularProgressIndicator(this).apply { isIndeterminate=true; contentDescription="Comunicando con el servidor" },LinearLayout.LayoutParams(dp(40),dp(40)))
        val principal=when {
            state.recover && !state.codeSent -> "Enviar código"
            state.recover -> "Cambiar contraseña"
            state.register -> "Crear cuenta"
            else -> "Ingresar"
        }
        button(box,principal,true) { auth.submit() }
        (box.getChildAt(box.childCount-1) as Button).isEnabled=!state.busy
        if(state.recover) {
            button(box,"Volver a iniciar sesión") { auth.recover(false) }
        } else {
            button(box,if(state.register) "Ya tengo cuenta · Iniciar sesión" else "Primera vez · Crear cuenta") { auth.mode(!state.register) }
            (box.getChildAt(box.childCount-1) as Button).isEnabled=!state.busy
            if(!state.register) button(box,"¿Olvidaste tu contraseña?") { auth.recover(true) }
        }
    }
    addText(content,"Las cuentas se validan en el microservicio de usuarios del proyecto. Toda cuenta nueva parte con rol Estudiante; el administrador asigna los roles de profesor guía y coordinador.",14f,muted)
}
