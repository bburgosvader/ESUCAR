package cl.esucar.tutor

import android.content.Context
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import cl.esucar.tutor.data.local.SesionStore
import cl.esucar.tutor.data.repository.Repository
import cl.esucar.tutor.data.local.Catalog
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[35])
class AuthIntegrationTest {
    private val context get()=RuntimeEnvironment.getApplication()
    private lateinit var backend: FakeUsuariosGateway
    private val auth get()=TestApp.app.container.authRepository
    @Before fun reset() {
        context.getSharedPreferences("tutor_v1",Context.MODE_PRIVATE).edit().clear().commit()
        backend=TestApp.preparar()
    }
    private fun idle()=Shadows.shadowOf(Looper.getMainLooper()).idle()
    private fun children(v: View): List<View> = listOf(v)+if(v is ViewGroup) (0 until v.childCount).flatMap { children(v.getChildAt(it)) } else emptyList()
    private fun esperar(condicion: () -> Boolean) {
        val limite=System.nanoTime()+10_000_000_000L
        while(!condicion() && System.nanoTime()<limite) { Thread.sleep(20); idle() }
        Thread.sleep(50); idle()
    }

    @Test fun freshLaunchShowsLoginAndNoAcademicNavigation() {
        val controller=Robolectric.buildActivity(MainActivity::class.java).setup(); idle()
        val buttons=children(controller.get().window.decorView).filterIsInstance<Button>().map { it.text.toString() }
        assertTrue("Ingresar" in buttons); assertTrue("¿Olvidaste tu contraseña?" in buttons); assertFalse("Guía" in buttons)
        controller.pause().stop().destroy()
    }
    @Test fun loginFormShowsErrorsForEmptyFields() {
        val controller=Robolectric.buildActivity(MainActivity::class.java).setup(); idle()
        children(controller.get().window.decorView).filterIsInstance<Button>().first { it.text=="Ingresar" }.performClick(); idle()
        val fields=children(controller.get().window.decorView).filterIsInstance<EditText>()
        assertNotNull(((fields.first { it.contentDescription=="Correo electrónico" }.parent.parent) as com.google.android.material.textfield.TextInputLayout).error)
        assertNotNull(((fields.first { it.contentDescription=="Contraseña" }.parent.parent) as com.google.android.material.textfield.TextInputLayout).error)
        controller.pause().stop().destroy()
    }
    @Test fun registrationStoresTokenAndRoleButNeverThePassword() = runBlocking<Unit> {
        auth.register("Ana Pérez"," ANA@example.org ","ClaveSegura123")
        assertEquals("ana@example.org",SesionStore(context).email)
        assertEquals(cl.esucar.tutor.domain.model.Role.STUDENT,SesionStore(context).usuario?.rol)
        assertNotNull(SesionStore(context).token)
        assertFalse(context.getSharedPreferences(SesionStore.ARCHIVO,Context.MODE_PRIVATE).all.values.any { it.toString().contains("ClaveSegura123") })
        auth.logout(); assertNull(auth.currentEmail)
        assertTrue(runCatching { auth.login("ana@example.org","incorrecta") }.isFailure)
        assertNull(auth.currentEmail)
        auth.login("ANA@example.org","ClaveSegura123"); assertEquals("ana@example.org",auth.currentEmail)
    }
    @Test fun duplicateRegistrationIsRejectedByBackend() = runBlocking<Unit> {
        auth.register("Ana","ana@example.org","ClaveSegura123")
        assertTrue(runCatching { auth.register("Otra","ANA@example.org","NuevaClave123") }.isFailure)
        auth.logout(); auth.login("ana@example.org","ClaveSegura123")
        assertEquals("ana@example.org",auth.currentEmail)
    }
    @Test fun withoutConnectionLoginFailsAndNoSessionIsSaved() = runBlocking<Unit> {
        backend.crear("Ana","ana@example.org","ClaveSegura123",cl.esucar.tutor.domain.model.Role.STUDENT)
        backend.sinConexion=true
        assertTrue(runCatching { auth.login("ana@example.org","ClaveSegura123") }.exceptionOrNull() is java.io.IOException)
        assertNull(auth.currentEmail)
    }
    @Test fun passwordRecoveryWithCode() = runBlocking<Unit> {
        backend.crear("Ana","ana@example.org","ClaveVieja123",cl.esucar.tutor.domain.model.Role.STUDENT)
        val r=auth.solicitarRecuperacion("ana@example.org")
        assertEquals(backend.codigo,r.codigo)
        assertTrue(runCatching { auth.restablecer("ana@example.org","999999","ClaveNueva123") }.isFailure)
        auth.restablecer("ana@example.org",r.codigo!!,"ClaveNueva123")
        assertTrue(runCatching { auth.login("ana@example.org","ClaveVieja123") }.isFailure)
        auth.login("ana@example.org","ClaveNueva123")
        assertEquals("ana@example.org",auth.currentEmail)
    }
    @Test fun accountsKeepSeparateLocalProgress() = runBlocking<Unit> {
        val repo=Repository(context); val stage=Catalog.stages.first()
        auth.register("Ana","ana@example.org","ClaveSegura123")
        repo.save(stage,repo.progress(stage).copy(notes="Solo Ana")); auth.logout()
        auth.register("Luis","luis@example.org","ClaveSegura123")
        assertEquals("",repo.progress(stage).notes)
        auth.logout(); auth.login("ana@example.org","ClaveSegura123")
        assertEquals("Solo Ana",repo.progress(stage).notes)
    }
    @Test fun recoveryUiShowsDemoCodeAndReturnsToLogin() {
        backend.crear("Ana","ana@example.org","ClaveVieja123",cl.esucar.tutor.domain.model.Role.STUDENT)
        val controller=Robolectric.buildActivity(MainActivity::class.java).setup(); idle()
        fun views()=children(controller.get().window.decorView)
        fun click(title: String) { views().filterIsInstance<Button>().first { it.text==title }.performClick(); idle() }
        fun fill(title: String,value: String) { views().filterIsInstance<EditText>().first { it.contentDescription==title }.setText(value); idle() }
        click("¿Olvidaste tu contraseña?")
        fill("Correo electrónico","ana@example.org"); click("Enviar código")
        esperar { views().any { it is TextView && it.text.toString()==backend.codigo } }
        assertTrue(views().any { it is TextView && it.text.toString()==backend.codigo })
        fill("Código de 6 dígitos",backend.codigo); fill("Nueva contraseña","ClaveNueva123"); fill("Confirmar contraseña","ClaveNueva123")
        click("Cambiar contraseña")
        esperar { views().filterIsInstance<Button>().any { it.text=="Ingresar" } }
        assertEquals("ClaveNueva123",backend.cuentas.single().password)
        controller.pause().stop().destroy()
    }
    @Test fun registrationUiEntersHomeAndLogoutReturnsToLogin() {
        val controller=Robolectric.buildActivity(MainActivity::class.java).setup(); idle()
        fun views()=children(controller.get().window.decorView)
        fun click(title: String) { val button=views().filterIsInstance<Button>().firstOrNull { it.text==title }
            if(button!=null) button.performClick() else {
                val nav=views().filterIsInstance<com.google.android.material.bottomnavigation.BottomNavigationView>().first()
                nav.selectedItemId=(0 until nav.menu.size()).map { nav.menu.getItem(it) }.first { it.title==title }.itemId
            }; idle() }
        fun fill(title: String,value: String) { views().filterIsInstance<EditText>().first { it.contentDescription==title }.setText(value); idle() }
        click("Primera vez · Crear cuenta")
        fill("Nombre completo","Ana Pérez"); fill("Correo electrónico","ana@example.org")
        fill("Contraseña","ClaveSegura123"); fill("Confirmar contraseña","ClaveSegura123")
        click("Crear cuenta")
        esperar { SesionStore(context).email!=null && views().any { it is com.google.android.material.bottomnavigation.BottomNavigationView } }
        assertTrue(views().any { it is com.google.android.material.bottomnavigation.BottomNavigationView })
        click("Ajustes"); click("Cerrar sesión")
        org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog().getButton(android.app.AlertDialog.BUTTON_POSITIVE).performClick(); idle()
        assertNull(SesionStore(context).email)
        assertTrue(views().filterIsInstance<Button>().any { it.text=="Ingresar" })
        controller.pause().stop().destroy()
    }
}
