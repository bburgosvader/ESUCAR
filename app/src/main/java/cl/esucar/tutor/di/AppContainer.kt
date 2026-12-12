package cl.esucar.tutor.di

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import cl.esucar.tutor.BuildConfig
import cl.esucar.tutor.data.local.SesionStore
import cl.esucar.tutor.data.remote.ApiClient
import cl.esucar.tutor.data.remote.RemoteAvancesGateway
import cl.esucar.tutor.data.remote.RemoteFeriadosGateway
import cl.esucar.tutor.data.repository.FeriadosRepository
import cl.esucar.tutor.domain.repository.FeriadosGateway
import cl.esucar.tutor.data.remote.RemoteUsuariosGateway
import cl.esucar.tutor.data.repository.AvancesRepository
import cl.esucar.tutor.data.repository.AuthRepository
import cl.esucar.tutor.data.repository.BitacoraRepository
import cl.esucar.tutor.data.repository.Repository
import cl.esucar.tutor.domain.repository.AvancesGateway
import cl.esucar.tutor.domain.repository.BitacoraStore
import cl.esucar.tutor.domain.repository.TutorStore
import cl.esucar.tutor.domain.repository.UsuariosGateway
import cl.esucar.tutor.ui.auth.LoginViewModel
import cl.esucar.tutor.ui.gestion.GestionViewModel
import cl.esucar.tutor.ui.navegacion.TutorViewModel
import cl.esucar.tutor.ui.perfil.PerfilViewModel

/**
 * Composición manual de dependencias; usa el contexto de aplicación.
 * Los gateways remotos se pueden reemplazar en las pruebas por versiones en memoria.
 */
class AppContainer(context: Context) {
    private val app = context.applicationContext
    val sesion by lazy { SesionStore(app) }
    private val api by lazy { ApiClient(BuildConfig.USUARIOS_URL, BuildConfig.AVANCES_URL) { sesion.token } }

    private val usuariosRemoto: UsuariosGateway by lazy { RemoteUsuariosGateway(api.usuarios) }
    private var usuariosReemplazo: UsuariosGateway? = null
    var usuariosGateway: UsuariosGateway
        get() = usuariosReemplazo ?: usuariosRemoto
        set(value) { usuariosReemplazo = value }

    private val avancesRemoto: AvancesGateway by lazy { RemoteAvancesGateway(api.avances) }
    private var avancesReemplazo: AvancesGateway? = null
    var avancesGateway: AvancesGateway
        get() = avancesReemplazo ?: avancesRemoto
        set(value) { avancesReemplazo = value }

    private val feriadosRemoto: FeriadosGateway by lazy { RemoteFeriadosGateway(api.feriados) }
    private var feriadosReemplazo: FeriadosGateway? = null
    var feriadosGateway: FeriadosGateway
        get() = feriadosReemplazo ?: feriadosRemoto
        set(value) { feriadosReemplazo = value }

    val authRepository by lazy { AuthRepository(sesion) { usuariosGateway } }
    val tutorStore: TutorStore by lazy { Repository(app) }
    /** Caché local SQLite de la bitácora. */
    val bitacora: BitacoraStore by lazy { BitacoraRepository(app) }
    val avancesRepository by lazy { AvancesRepository({ avancesGateway }, bitacora) }
    val feriadosRepository by lazy { FeriadosRepository { feriadosGateway } }

    val viewModelFactory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = when {
            modelClass.isAssignableFrom(LoginViewModel::class.java) -> LoginViewModel(authRepository)
            modelClass.isAssignableFrom(PerfilViewModel::class.java) -> PerfilViewModel(authRepository)
            modelClass.isAssignableFrom(TutorViewModel::class.java) -> TutorViewModel(tutorStore, avancesRepository, feriadosRepository)
            modelClass.isAssignableFrom(GestionViewModel::class.java) ->
                GestionViewModel({ sesion.usuario }, { usuariosGateway }, { avancesGateway })
            else -> throw IllegalArgumentException("ViewModel desconocido: ${modelClass.name}")
        } as T
    }
}
