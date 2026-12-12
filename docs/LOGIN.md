# Acceso, roles y recuperación de contraseña · versión 2.0.0

Las cuentas viven en **usuarios-service**. La app guarda localmente solo el token JWT y los datos básicos de la sesión (`SesionStore`).

- **Registro:** nombre, correo y contraseña (8–128 caracteres). Toda cuenta nueva es **Estudiante**.
- **Ingreso:** correo y contraseña. La sesión se recuerda hasta cerrar sesión o hasta que el token venza (8 horas).
- **Recuperar contraseña:** *¿Olvidaste tu contraseña?* → correo → código de 6 dígitos válido por 15 minutos → nueva contraseña. Como la demo no tiene servidor de correo, el código se muestra en la app (en producción se enviaría por correo con `RETURN_RESET_CODE=false`).
- **Perfil:** en Ajustes se cambia el nombre, el correo y la contraseña.
- **Roles:** solo el administrador cambia roles desde **Gestión → Usuarios registrados**.

Las contraseñas se guardan en el backend con **bcrypt**; nunca se guardan en el teléfono.

| Rol | Cuenta demo | Qué puede hacer |
|---|---|---|
| Estudiante | estudiante@esucar.cl | Trabaja sus etapas, bitácora y envíos |
| Profesor guía | profesor@esucar.cl | Aprueba o devuelve hitos y comenta avances |
| Coordinador | coordinador@esucar.cl | Lo del profesor + resumen general y listado de usuarios |
| Administrador | admin@esucar.cl | Gestiona usuarios y roles |

Contraseña de todas las cuentas demo: `Esucar2026!`
