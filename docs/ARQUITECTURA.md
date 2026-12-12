# Arquitectura

## Vista general

```mermaid
flowchart LR
    subgraph App Android
        UI[Pantallas] -->|eventos| VM[ViewModels]
        VM -->|StateFlow| UI
        VM --> REPO[Repositorios]
        REPO --> LOCAL[(SharedPreferences + SQLite)]
        REPO --> RF[Retrofit]
    end
    RF -->|JWT| US[usuarios-service :3001]
    RF -->|JWT| AS[avances-service :3002]
    RF -->|sin token| EXT[API Nager.Date feriados]
    US --> DBU[(usuarios.db)]
    AS --> DBA[(avances.db)]
```

## Capas de la app (MVVM)

- **Vista (`ui/*Screen.kt`, `TutorScreenHost`)**: dibuja controles y envía eventos. No valida ni llama a la red.
- **ViewModel**: `TutorViewModel` (guía, etapas, bitácora, entregas, feriados), `LoginViewModel` (ingreso, registro, recuperación), `PerfilViewModel` y `GestionViewModel`. Los dos últimos heredan de `FormularioViewModel`, que resuelve borradores, errores, carga y mensajes. Todos exponen `StateFlow` y reciben el `CoroutineDispatcher` por constructor para poder probarlos.
- **Dominio (`domain/`)**: modelos, jerarquía `Usuario` (4 roles), reglas (`Rules`, `FormValidator`, `AuthValidator`) y contratos (`UsuariosGateway`, `AvancesGateway`, `FeriadosGateway`, `BitacoraStore`, `TutorStore`). Sin dependencias de Android.
- **Datos (`data/`)**:
  - `remote/`: interfaces Retrofit, DTO y adaptadores `Remote*Gateway`; `ApiClient` agrega el token JWT solo a los microservicios propios; `ApiErrors` traduce errores.
  - `local/`: `SesionStore` (token y rol), `BitacoraDb` (SQLite v2), `Catalog` (guías y FAQ).
  - `repository/`: `AuthRepository`, `AvancesRepository` (servidor + caché SQLite), `FeriadosRepository`, `Repository` (progreso local por cuenta), `BitacoraRepository`.
- **DI (`di/AppContainer.kt`)**: construye todo a mano. Los gateways remotos se pueden reemplazar en las pruebas.

## Roles (POO)

```text
Usuario (abstracta)
├── Estudiante          trabaja etapas, registra avances, envía hitos
├── Docente (abstracta) revisa hitos y edita pauta
│   ├── ProfesorGuia
│   └── Coordinador     + resumen general y listado de usuarios
└── Administrador       gestiona usuarios y roles, no evalúa
```

La interfaz pregunta al objeto (`usuario.revisaHitos`, `usuario.puedeCambiarEstado(...)`) en vez de comparar roles. El backend aplica las mismas reglas en cada endpoint.

## Flujo de un hito

1. El estudiante completa la lista y pulsa **Marcar como enviado** → `PUT /api/entregas/:etapa`.
2. El profesor guía o coordinador lo ve en **Gestión** → aprueba o devuelve con retroalimentación (`PUT /api/entregas/:id/revision`).
3. Al abrir Inicio, la app del estudiante sincroniza las entregas y actualiza su progreso local.

## Paquetes

```text
cl/esucar/tutor/
├── MainActivity.kt, TutorApp.kt
├── di/AppContainer.kt
├── domain/
│   ├── model/        Domain.kt (etapas, avances, entregas, feriados), Usuario.kt (roles)
│   ├── repository/   contratos de datos
│   └── validacion/   FormValidator, AuthValidator
├── data/
│   ├── local/        SesionStore, BitacoraDb, Catalog
│   ├── remote/       ApiClient, UsuariosApi, AvancesApi, FeriadosApi, Remote*Gateway, ContentSync
│   └── repository/   Auth, Avances, Feriados, Bitacora, Repository
├── nativo/           documentos, calendario, notificaciones y alarmas
└── ui/
    ├── auth/         ingreso, registro y recuperación
    ├── comun/        FormularioViewModel
    ├── components/   campos validados, botones, animaciones
    ├── estudiante/   Inicio, Guía, Etapa, Consultas
    ├── gestion/      panel por rol
    ├── navegacion/   host, navegación y TutorViewModel
    ├── perfil/       perfil, contraseña y ajustes
    ├── profesor/     pauta de referencia
    └── theme/
```

## Animaciones

`UiAnimations` concentra la entrada de pantalla (180 ms), la sacudida del campo con error (220 ms) y la transición de barras de progreso (350 ms). Respeta la configuración de animaciones del sistema.
