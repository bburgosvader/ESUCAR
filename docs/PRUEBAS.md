# Pruebas

## App Android (108 pruebas escritas)

Herramientas: **JUnit 4**, **MockK**, **kotlinx-coroutines-test** y **Robolectric 4.17** (Android simulado en la JVM).

| Archivo | Qué valida |
|---|---|
| `UsuarioTest` | Herencia y polimorfismo de los 4 roles |
| `TutorViewModelTest` | Etapas, bitácora (CRUD, sin conexión), envío de hitos, feriados, búsqueda, navegación |
| `LoginViewModelTest` | Ingreso, registro, recuperación en dos pasos, errores del servidor (MockK) |
| `PerfilViewModelTest` | Modificación de perfil y cambio de contraseña (MockK) |
| `GestionViewModelTest` | Revisión de hitos, comentarios, resumen y gestión de usuarios por rol |
| `AuthRepositoryTest`, `AvancesRepositoryTest` | Validación previa, sesión, caché local vs. servidor (MockK) |
| `RemoteGatewaysTest`, `ApiErrorsTest`, `FeriadosTest`, `ProductosApiTest` | DTO de Retrofit → dominio, mensajes de error y lectura de la API de productos |
| `FormValidatorTest`, `RulesTest` | Reglas puras de formularios y estados |
| `SesionStoreTest`, `RepositoryTest`, `BitacoraIntegrationTest` | Persistencia local real (SharedPreferences y SQLite) |
| `AuthIntegrationTest`, `AndroidIntegrationTest`, `MaterialVisualTest` | Flujos de interfaz completos con backend simulado |

```bash
./gradlew testDebugUnitTest          # ejecutar pruebas
./gradlew jacocoLogicReport          # reporte: app/build/reports/jacoco/jacocoLogicReport/html/index.html
./gradlew jacocoLogicVerification    # falla si la cobertura de la lógica es < 80 %
```

La cobertura se mide sobre la **lógica**: dominio, repositorios, adaptadores remotos y ViewModels. Se excluyen las funciones que solo dibujan vistas, la Activity, la inyección de dependencias, las interfaces Retrofit y el código generado (lista en `app/build.gradle.kts`).

## Backend (17 pruebas)

```bash
cd backend && npm test
```

`node:test` + `supertest` con bases SQLite en memoria: registro, login, recuperación, perfil, permisos por rol, CRUD de avances, entregas y resumen.

## Prueba manual sugerida antes de la defensa

1. `cd backend && npm start` y ejecutar la app en el emulador.
2. Ingresar como `estudiante@esucar.cl` (`Esucar2026!`): abrir una etapa, registrar, editar y eliminar avances; completar la lista y enviar el hito.
3. Cerrar sesión e ingresar como `profesor@esucar.cl`: en **Gestión**, comentar el avance y devolver o aprobar el hito.
4. Volver como estudiante: ver el comentario y el estado actualizado.
5. Ingresar como `admin@esucar.cl`: cambiar el rol de un usuario. Como `coordinador@esucar.cl`: revisar el resumen.
6. Probar **¿Olvidaste tu contraseña?**, cambiar el perfil y la contraseña.
7. Apagar el backend: la bitácora muestra la copia local y los formularios avisan el error de conexión.
8. Recursos nativos: vincular un documento, agregar la fecha al calendario y probar la notificación con **Ajustes → Probar notificación**. Las fechas de los hitos son las del calendario 2026; si ya pasaron, los recordatorios automáticos no se programan.
