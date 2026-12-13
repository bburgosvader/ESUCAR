# Tutor Virtual ESUCAR

Aplicación móvil Android (**Kotlin + Android Views + Material 3**) con **microservicios propios** (Node.js + Express + SQLite) que acompaña a los estudiantes de la Escuela de Suboficiales de Carabineros de Chile (ESUCAR) en su Trabajo de Título I, II y III. Guía cada etapa, registra avances en una bitácora que el profesor guía puede comentar, gestiona la revisión de hitos y avisa de los feriados que afectan las entregas.

> Proyecto académico **DSY1105 · Desarrollo de Aplicaciones Móviles**, Duoc UC · Evaluación Final Transversal · Versión **2.0.0**. No es una aplicación oficial de la institución.

## Integrantes

| Nombre | GitHub |
|---|---|
| Ignacio Moya | — |
| Bryan Burgos | [bburgosvader](https://github.com/bburgosvader) |
| Felipe Rios | [rfelipe715](https://github.com/rfelipe715) |

## Video explicativo

[![Ver tutorial de uso de ESUCAR](docs/video/VideoESUCAR.png)](docs/video/VideoESUCAR.mp4)

[**Ver o descargar VideoESUCAR.mp4**](docs/video/VideoESUCAR.mp4) · [Guion](docs/video/GuionVideoESUCAR.txt) · [Ficha técnica](docs/video/FichaVideoESUCAR.txt). *(Video de la versión 1.3; no muestra el backend ni los roles.)*

## Estructura del repositorio

| Carpeta | Contenido |
|---|---|
| `app/` | Código fuente de la app Android |
| `backend/usuarios-service/` | Microservicio de usuarios, autenticación y roles |
| `backend/avances-service/` | Microservicio de bitácora, entregas y resumen |
| `keystore/` | Keystore `esucar-release.jks` para firmar el APK |
| `docs/` | Arquitectura, rúbrica, pruebas, planificación y video |

## Funcionalidades

### Acceso y perfil
- Registro, inicio de sesión y **recuperación de contraseña** con código de 6 dígitos.
- **Modificación de perfil** (nombre y correo) y cambio de contraseña.
- Sesión recordada con token JWT; contraseñas protegidas con bcrypt en el backend.

### Cuatro roles con privilegios diferenciados
| Rol | Privilegios |
|---|---|
| **Estudiante** | Trabaja las etapas (checklist, notas, documentos), crea/edita/elimina avances y envía hitos a revisión |
| **Profesor guía** | Aprueba o devuelve hitos con retroalimentación, comenta avances, edita la pauta de referencia |
| **Coordinador** | Lo del profesor guía + resumen general de avances y listado de usuarios |
| **Administrador** | Cambia roles y elimina cuentas; ve el resumen. No evalúa trabajos |

Los roles se modelan con herencia y polimorfismo (`domain/model/Usuario.kt`).

### Trabajo de título
- **Guía metodológica** con los 10 hitos evaluados de Trabajo de Título I (anteproyecto), II (estudio de caso) y III (informe final y defensa), tomados de los programas de asignatura de ESUCAR: orientación, formato y ponderación, criterios simplificados y checklist.
- **Fechas oficiales** del calendario académico ESUCAR 2026 para cada hito, y tarjeta con las próximas actividades del calendario en Inicio.
- **Bitácora de avances** (CRUD completo) guardada en `avances-service`, con copia SQLite para verla sin conexión.
- **Entregas:** Por iniciar → En desarrollo → Enviado → Aprobado / devuelto. La revisión del profesor llega a la app del estudiante.
- **Panel de Gestión** según el rol: hitos por revisar, avances sin comentario, resumen y usuarios.
- **Productos demo** (API externa indicada por el docente): listado en Ajustes.
- **Feriados de Chile** (API externa): próximos feriados en Inicio y aviso si una entrega cae en feriado.
- **Consultas:** 125 preguntas frecuentes (121 de la *Guía metodológica para Trabajo de Título* de ESUCAR, filtrables por capítulo, y 4 sobre el uso de la app) con búsqueda sin distinguir tildes; actualización opcional desde JSON HTTPS.

### Recursos nativos
- **Documentos:** vincular y abrir archivos con el selector de Android (SAF).
- **Notificaciones y alarmas:** recordatorios de entrega con permiso `POST_NOTIFICATIONS`, reprogramados al reiniciar.
- **Calendario:** crear un evento con la fecha de entrega.

## Endpoints

### Propios · `usuarios-service` (`http://<host>:3001`)

| Método | Ruta | Uso en la app |
|---|---|---|
| POST | `/api/auth/registro` | Crear cuenta |
| POST | `/api/auth/login` | Iniciar sesión |
| POST | `/api/auth/recuperar` | Pedir código de recuperación |
| POST | `/api/auth/restablecer` | Cambiar contraseña con el código |
| GET / PUT | `/api/usuarios/me` | Ver / modificar perfil |
| PUT | `/api/usuarios/me/password` | Cambiar contraseña |
| GET | `/api/usuarios` | Listado (coordinador, administrador) |
| PUT | `/api/usuarios/:id/rol` | Cambiar rol (administrador) |
| DELETE | `/api/usuarios/:id` | Eliminar cuenta (administrador) |

### Propios · `avances-service` (`http://<host>:3002`)

| Método | Ruta | Uso en la app |
|---|---|---|
| GET | `/api/avances?etapa=&pendientes=` | Bitácora de una etapa / avances sin comentario |
| POST | `/api/avances` | Registrar avance (estudiante) |
| PUT | `/api/avances/:id` | Editar texto (estudiante) o comentar (profesor/coordinador) |
| DELETE | `/api/avances/:id` | Eliminar avance |
| GET | `/api/avances/resumen` | Resumen general (docentes, administrador) |
| GET | `/api/entregas?estado=` | Estado de los hitos |
| PUT | `/api/entregas/:etapa` | Enviar hito a revisión (estudiante) |
| PUT | `/api/entregas/:id/revision` | Aprobar o devolver (profesor/coordinador) |

Detalle de cuerpos, roles y variables de entorno: [backend/README.md](backend/README.md).

### Externos

| Método | URL | Uso |
|---|---|---|
| GET | `https://nora-core.tech-solutions.cl/api/demo/mobile/productos` | API de productos indicada por el docente; se muestra en **Ajustes → Productos demo** |
| GET | `https://date.nager.at/api/v3/PublicHolidays/{año}/CL` | Feriados nacionales de Chile (consumido con Retrofit) |

## Cómo ejecutar

### 1. Backend

Requiere **Node.js 22.13 o superior** (recomendado Node 24 LTS).

```bash
cd backend
npm run install:all
npm start          # usuarios-service :3001 y avances-service :3002
```

Alternativa: `docker compose up --build` dentro de `backend/`. Pruebas: `npm test`.

**Cuentas demo** (contraseña `Esucar2026!`): `estudiante@esucar.cl`, `profesor@esucar.cl`, `coordinador@esucar.cl`, `admin@esucar.cl`.

### 2. App Android

Requisitos: Android Studio compatible con **AGP 9.2.1 / Gradle 9.4.1**, JDK 17+ y SDK 37. Dispositivo Android 8.0 (API 26) o superior.

1. Abre la carpeta `ESUCAR` en Android Studio y espera la sincronización de Gradle.
2. **Emulador:** no hay que configurar nada; la app usa `10.0.2.2` (tu PC visto desde el emulador).
3. **Teléfono físico** (misma red Wi‑Fi que el PC):
   - En `gradle.properties` agrega `esucar.backendHost=192.168.X.X` con la IP de tu PC.
   - Agrega esa IP en `app/src/main/res/xml/network_security_config.xml`.
4. Ejecuta **app → Run**.

```bash
./gradlew testDebugUnitTest            # pruebas unitarias
./gradlew jacocoLogicReport            # cobertura de la lógica (≥ 80 %)
./gradlew assembleRelease              # APK firmado
```

En Windows usa `.\gradlew.bat` en vez de `./gradlew`.

## APK firmado

| Elemento | Ubicación |
|---|---|
| Keystore (.jks) | `keystore/esucar-release.jks` (alias `esucar`, RSA 2048, validez 10 000 días) |
| Configuración de firma | `keystore.properties` + `signingConfigs.release` en `app/build.gradle.kts` |
| APK generado | `app/build/outputs/apk/release/app-release.apk` (tras `assembleRelease` o *Build → Generate Signed App Bundle / APK*) |

> El `.jks` y sus contraseñas se versionan solo porque la pauta lo exige. En un proyecto real se mantienen fuera del repositorio.

## Arquitectura

**MVVM** por capas con inyección manual de dependencias. Detalle en [docs/ARQUITECTURA.md](docs/ARQUITECTURA.md).

```text
Pantallas ──eventos──▶ ViewModels ──▶ Repositorios ──▶ SharedPreferences / SQLite (local)
    ▲                     │                    └──────▶ Retrofit ──▶ microservicios propios (JWT)
    └──── StateFlow ──────┘                                    └──▶ API externa de feriados
```

| Almacenamiento | Qué guarda |
|---|---|
| **Externo** (SQLite de cada microservicio) | Cuentas, roles, bitácora, comentarios y estado de las entregas |
| **Local** (SharedPreferences + SQLite) | Sesión, checklist, notas, documento vinculado, preferencias y copia de la bitácora |

**Tecnologías:** Kotlin · Android Views · Material Components 1.14 (Material 3) · ViewModel + StateFlow + Coroutines · Retrofit 2.11 + Gson + OkHttp · SQLite · AlarmManager · JobScheduler · JUnit 4 · MockK · Robolectric · JaCoCo · Node.js 22 · Express 4 · SQLite · JWT · bcrypt.

## Documentación

| Documento | Para qué sirve |
|---|---|
| [Rúbrica EFT](docs/RUBRICA.md) | Dónde se cumple cada indicador y qué queda pendiente |
| [Arquitectura](docs/ARQUITECTURA.md) | Capas, roles, flujo de entregas y paquetes |
| [Pruebas](docs/PRUEBAS.md) | Pruebas automatizadas, cobertura y prueba manual |
| [Acceso y roles](docs/LOGIN.md) | Registro, recuperación, perfil y cuentas demo |
| [Backend](backend/README.md) | Microservicios, endpoints y variables |
| [Planificación](docs/PLANIFICACION.md) | Seguimiento de tareas y equipo |
| [Diseño Material 3](docs/DISENO_MATERIAL3.md) | Colores, tipografía e identidad visual |

## Trabajo colaborativo

- **Tablero:** [Trello ESUCAR](https://trello.com/b/wgburVCk/esucar).
- **Commits por integrante:** `git shortlog -sne --all` muestra los aportes de cada persona. Los cambios de esta versión se integran por Pull Request para que el resto del equipo los revise.

## Contexto del caso

Caso académico DSY1105 del CITT Duoc UC para acompañar el Trabajo de Título en ESUCAR. Busca reducir las consultas repetitivas y mejorar el seguimiento de entregables con una herramienta móvil. El contenido académico (hitos, ponderaciones, fechas y preguntas frecuentes) proviene de los programas de Trabajo de Título, el calendario académico 2026 y la guía metodológica entregados por ESUCAR. Los criterios de evaluación por hito son una versión simplificada; el profesor guía puede ajustarlos en la app.
