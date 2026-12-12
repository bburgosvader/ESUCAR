# Backend ESUCAR · Microservicios

Dos microservicios propios en **Node.js 22 + Express**, cada uno con su propia base de datos **SQLite** (módulo `node:sqlite`, sin dependencias nativas). Se autentican con **JWT**: `usuarios-service` emite el token y `avances-service` lo valida con el mismo secreto (`JWT_SECRET`).

| Servicio | Puerto | Base de datos | Responsabilidad |
|---|---|---|---|
| `usuarios-service` | 3001 | `usuarios-service/data/usuarios.db` | Registro, login, recuperación de contraseña, perfil y roles |
| `avances-service` | 3002 | `avances-service/data/avances.db` | CRUD de la bitácora, entregas de hitos y revisión docente |

## Ejecutar

Requiere **Node.js 22.13 o superior** (recomendado Node 24 LTS).

```bash
cd backend
npm run install:all   # instala dependencias de ambos servicios
npm start             # levanta 3001 y 3002
npm test              # 17 pruebas de integración (node:test + supertest)
```

Con Docker: `docker compose up --build`.

Desde el **emulador de Android** los servicios se ven en `http://10.0.2.2:3001` y `http://10.0.2.2:3002`. En un teléfono físico, usa la IP del PC en la misma red Wi‑Fi (ver README principal).

### Cuentas de demostración (una por rol)

Se crean al iniciar (desactivar con `SEED_DEMO=false`). Contraseña de todas: `Esucar2026!`

| Rol | Correo | Privilegios |
|---|---|---|
| ESTUDIANTE | estudiante@esucar.cl | Crea, edita y elimina sus avances (mientras no estén revisados) |
| PROFESOR | profesor@esucar.cl | Ve los avances de todos y escribe comentarios de revisión |
| COORDINADOR | coordinador@esucar.cl | Igual que profesor + resumen general y listado de usuarios |
| ADMINISTRADOR | admin@esucar.cl | Gestiona usuarios (cambiar rol, eliminar) y puede borrar avances |

Toda cuenta registrada desde la app parte como ESTUDIANTE; solo el administrador asigna otros roles.

## Endpoints

### usuarios-service (`:3001`)

| Método | Ruta | Rol | Descripción |
|---|---|---|---|
| GET | `/health` | público | Estado del servicio |
| POST | `/api/auth/registro` | público | `{nombre,email,password}` → `{token,usuario}` |
| POST | `/api/auth/login` | público | `{email,password}` → `{token,usuario}` |
| POST | `/api/auth/recuperar` | público | `{email}` → genera código de 6 dígitos (15 min) |
| POST | `/api/auth/restablecer` | público | `{email,codigo,password}` |
| GET | `/api/usuarios/me` | autenticado | Perfil propio |
| PUT | `/api/usuarios/me` | autenticado | `{nombre,email}` → `{token,usuario}` |
| PUT | `/api/usuarios/me/password` | autenticado | `{actual,nueva}` |
| GET | `/api/usuarios?rol=` | ADMINISTRADOR, COORDINADOR | Lista de usuarios |
| PUT | `/api/usuarios/:id/rol` | ADMINISTRADOR | `{rol}` |
| DELETE | `/api/usuarios/:id` | ADMINISTRADOR | Elimina una cuenta |

> Recuperación de contraseña: como la demo no tiene servidor de correo, el código se devuelve en la respuesta y la app lo muestra. En producción se enviaría por correo y se configuraría `RETURN_RESET_CODE=false`.

### avances-service (`:3002`) — todas requieren `Authorization: Bearer <token>`

| Método | Ruta | Rol | Descripción |
|---|---|---|---|
| GET | `/health` | público | Estado del servicio |
| GET | `/api/avances?etapa=&pendientes=` | todos | Estudiante: los suyos · Docentes: todos |
| GET | `/api/avances/:id` | todos | Detalle |
| POST | `/api/avances` | ESTUDIANTE | `{etapa,texto}` |
| PUT | `/api/avances/:id` | ESTUDIANTE (texto) · PROFESOR/COORDINADOR (comentario) | Actualiza |
| DELETE | `/api/avances/:id` | autor o ADMINISTRADOR | Elimina |
| GET | `/api/avances/resumen` | PROFESOR, COORDINADOR, ADMINISTRADOR | Totales por etapa y por estudiante |
| GET | `/api/entregas?estado=` | todos | Estado de los hitos. Estudiante: los suyos · Docentes: todos |
| PUT | `/api/entregas/:etapa` | ESTUDIANTE | `{estado:"ENVIADO"}` registra el envío de un hito |
| PUT | `/api/entregas/:id/revision` | PROFESOR, COORDINADOR | `{estado:"APROBADO"\|"EN_DESARROLLO", retroalimentacion}` |

## Variables de entorno

| Variable | Por defecto | Uso |
|---|---|---|
| `PORT` | 3001 / 3002 | Puerto del servicio |
| `DB_FILE` | `data/*.db` | Ruta del archivo SQLite |
| `JWT_SECRET` | `esucar-dev-secret` | Secreto compartido del token (cámbialo fuera de la demo) |
| `SEED_DEMO` | `true` | Crea las cuentas de demostración |
| `DEMO_PASSWORD` | `Esucar2026!` | Contraseña de las cuentas demo |
| `RETURN_RESET_CODE` | `true` | Devuelve el código de recuperación en la respuesta |
