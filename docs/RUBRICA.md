# Cumplimiento de la Evaluación Final Transversal · DSY1105

Revisión de la versión **2.0.0** contra el encargo del EFT (requisitos mínimos, apartados del Ítem I y pauta de evaluación). Distingue lo implementado de lo que el equipo debe completar o verificar; no promete una calificación.

## Pauta de evaluación

| Indicador | Peso | Dónde está en el proyecto |
|---|---:|---|
| **IE 1.3.1** POO: clases, herencia y polimorfismo | 10% | `domain/model/Usuario.kt`: clase abstracta `Usuario` → `Estudiante`, `Docente` (abstracta) → `ProfesorGuia`, `Coordinador`, y `Administrador`. Cada subclase sobrescribe permisos y `puedeCambiarEstado()`; fábrica `Usuario.crear()`. `ui/comun/FormularioViewModel.kt`: clase base abstracta con `validar()` sobrescrito por `PerfilViewModel` y `GestionViewModel`. Interfaces `UsuariosGateway`, `AvancesGateway`, `FeriadosGateway`, `BitacoraStore`, `TutorStore` con implementaciones remotas, locales y de prueba. Manejo de excepciones: `runCatching`, `ApiErrors`, `require/check` en repositorios |
| **IE 2.3.1** Modularidad y persistencia local | 10% | MVVM por capas: `domain` (modelos, reglas, contratos), `data` (local, remote, repository), `ui` (pantallas y ViewModels), `di`. Local: SharedPreferences (`SesionStore`, `Repository`) y SQLite (`BitacoraDb`, `BitacoraRepository`) |
| **IE 2.3.2** Colaboración (GitHub + Trello) | 10% | Repositorio con commits por funcionalidad, rama de trabajo y Pull Request; [Trello](https://trello.com/b/wgburVCk/esucar). **Pendiente del equipo:** ver sección final |
| **IE 2.4.1** Dos o más recursos nativos | 15% | Selector de documentos (SAF), notificaciones locales + AlarmManager (con permiso `POST_NOTIFICATIONS`) y calendario del sistema (`nativo/`) |
| **IE 3.1.1** Pantallas, formularios y flujos completos | 15% | Ingreso, registro, recuperación de contraseña, Inicio, Guía, Etapa, Consultas, Gestión y Ajustes (perfil y contraseña). Todos los formularios con validación por campo |
| **IE 3.1.2** Microservicios con base de datos y endpoints | 20% | `backend/usuarios-service` (3001) y `backend/avances-service` (3002), Node.js + Express + SQLite + JWT. 17 pruebas de integración. Endpoints en [backend/README.md](../backend/README.md) |
| **IE 3.1.3** API externa integrada en la interfaz | 5% | API de productos indicada por el docente (`data/remote/ProductosApi.kt`, en Ajustes). Además, feriados de Chile (date.nager.at) vía **Retrofit**: próximos feriados en Inicio y aviso si una entrega cae en feriado. Cliente HTTP separado, sin token y sin escribir en la base local ni en los microservicios |
| **IE 3.2.1** Pruebas unitarias ≥ 80% de la lógica | 10% | JUnit 4 + **MockK** + kotlinx-coroutines-test + Robolectric sobre ViewModels, repositorios, adaptadores Retrofit y dominio. Medición: `./gradlew jacocoLogicReport` y `jacocoLogicVerification` (falla bajo 80%) |
| **IE 3.3.1** APK firmado con `.jks` y configuración | 5% | `keystore/esucar-release.jks`, `keystore.properties` y `signingConfigs.release` en `app/build.gradle.kts`. Generar con `./gradlew assembleRelease` |

## Requisitos mínimos

| Requisito | Cumplimiento |
|---|---|
| Tema contextualizado | Tutor virtual de Trabajo de Título para ESUCAR |
| API externa pública | Productos demo (indicada por el docente) y Nager.Date (feriados, con Retrofit) |
| Backend propio con microservicios, CRUD y endpoints | 2 microservicios; CRUD de usuarios y de avances desde la app |
| Al menos dos recursos nativos | Tres: documentos, notificaciones/alarmas y calendario |
| Pruebas unitarias del frontend | Sí (ver IE 3.2.1) |
| APK firmado | Sí (ver IE 3.3.1) |
| Al menos 4 roles con privilegios diferenciados | Estudiante, Profesor guía, Coordinador, Administrador |
| Formularios internos funcionales | Acceso, registro, recuperación, perfil, contraseña, bitácora, revisión, comentarios, pauta, fecha, notas, URL, búsqueda |
| Personalización visual | Tema Material 3, colores, logo y nombre propios ([diseño](DISENO_MATERIAL3.md)) |
| Inicio de sesión, registro, recuperación de contraseña y modificación de perfil | Sí, contra `usuarios-service` |
| Almacenamiento local y externo diferenciados | Ver tabla siguiente |
| Gestión de estado desacoplada | `StateFlow` en `TutorViewModel`, `LoginViewModel`, `PerfilViewModel`, `GestionViewModel` |
| Animaciones y transiciones | Entrada de pantallas, barras de progreso animadas, sacudida del campo con error, indicadores de carga |

### Almacenamiento: qué va dónde y por qué

| Dato | Dónde | Justificación |
|---|---|---|
| Cuentas, contraseñas (bcrypt) y roles | Externo · `usuarios-service` | Deben ser únicos y compartidos; el rol lo asigna el administrador |
| Bitácora de avances y comentarios | Externo · `avances-service` | El profesor guía debe ver y comentar lo que escribe el estudiante |
| Estado de entregas (enviado/aprobado/devuelto) | Externo · `avances-service` | La revisión la hace otra persona desde otro dispositivo |
| Token y datos básicos de la sesión | Local · SharedPreferences | Recordar el ingreso sin pedir la contraseña cada vez |
| Checklist, notas, documento vinculado, preferencias | Local · SharedPreferences | Trabajo personal del estudiante, disponible sin conexión |
| Copia de la bitácora | Local · SQLite | Consultar avances sin conexión |

## Pendientes del equipo (no los puede resolver el código)

- **Participación de todos:** cada integrante debe tener commits propios. Hoy Ignacio Moya no aparece en el historial. Repartir tareas del Trello y que cada uno revise y comente el Pull Request.
- **Trello:** asignar responsables a las tarjetas y mover las tareas de esta versión.
- **Compilar y probar en Android Studio:** `./gradlew testDebugUnitTest jacocoLogicReport assembleRelease`, y probar en un emulador con el backend encendido.
- **Defensa individual:** cada integrante debe poder explicar y modificar cualquier parte (backend, roles, Retrofit, pruebas, firma).
- **Entrega en AVA** (grupal + formulario individual) dentro del plazo. Cualquier cambio al repositorio después de la fecha límite se califica con 1.0.
