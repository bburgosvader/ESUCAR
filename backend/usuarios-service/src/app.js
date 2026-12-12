// Microservicio de usuarios: registro, inicio de sesión, recuperación de contraseña, perfil y roles.
const express = require('express');
const bcrypt = require('bcryptjs');
const jwt = require('jsonwebtoken');
const crypto = require('node:crypto');
const { ROLES } = require('./db');

const EMAIL = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
const QUINCE_MINUTOS = 15 * 60 * 1000;

function crearApp(db, opciones = {}) {
  const secreto = opciones.jwtSecret || process.env.JWT_SECRET || 'esucar-dev-secret';
  // En la demo académica no hay servidor de correo: el código se devuelve en la respuesta.
  const devolverCodigo = opciones.devolverCodigo ?? process.env.RETURN_RESET_CODE !== 'false';
  const app = express();
  app.use(express.json({ limit: '20kb' }));

  const publico = (u) => ({ id: u.id, nombre: u.nombre, email: u.email, rol: u.rol, creado: u.creado });
  const token = (u) => jwt.sign({ sub: u.id, nombre: u.nombre, email: u.email, rol: u.rol }, secreto, { expiresIn: '8h' });
  const porEmail = db.prepare('SELECT * FROM usuarios WHERE email = ?');
  const porId = db.prepare('SELECT * FROM usuarios WHERE id = ?');
  const normalizar = (email) => String(email || '').trim().toLowerCase();
  const error = (res, status, mensaje) => res.status(status).json({ error: mensaje });

  function validarNombre(nombre) {
    const v = String(nombre || '').trim();
    if (v.length < 2 || v.length > 60 || !/\p{L}/u.test(v)) return 'El nombre debe tener entre 2 y 60 caracteres e incluir letras.';
    return null;
  }
  function validarEmail(email) {
    const v = normalizar(email);
    return v.length <= 254 && EMAIL.test(v) ? null : 'Escribe un correo válido.';
  }
  function validarPassword(pw) {
    return typeof pw === 'string' && pw.length >= 8 && pw.length <= 128 ? null : 'La contraseña debe tener entre 8 y 128 caracteres.';
  }

  function autenticar(req, res, next) {
    const [tipo, valor] = String(req.headers.authorization || '').split(' ');
    if (tipo !== 'Bearer' || !valor) return error(res, 401, 'Falta el token de sesión.');
    try {
      const datos = jwt.verify(valor, secreto);
      const usuario = porId.get(datos.sub);
      if (!usuario) return error(res, 401, 'La cuenta ya no existe.');
      req.usuario = usuario;
      next();
    } catch {
      error(res, 401, 'Sesión inválida o vencida. Inicia sesión nuevamente.');
    }
  }
  const permitir = (...roles) => (req, res, next) =>
    roles.includes(req.usuario.rol) ? next() : error(res, 403, 'Tu rol no tiene permiso para esta acción.');

  app.get('/health', (_req, res) => res.json({ servicio: 'usuarios', estado: 'ok' }));

  // ---------- Autenticación ----------
  app.post('/api/auth/registro', (req, res) => {
    const { nombre, email, password } = req.body || {};
    const problema = validarNombre(nombre) || validarEmail(email) || validarPassword(password);
    if (problema) return error(res, 400, problema);
    const correo = normalizar(email);
    if (porEmail.get(correo)) return error(res, 409, 'Ya existe una cuenta con este correo.');
    const ahora = Date.now();
    // Toda cuenta nueva parte como ESTUDIANTE; solo un administrador puede asignar otro rol.
    const r = db.prepare(
      'INSERT INTO usuarios (nombre, email, password_hash, rol, creado, actualizado) VALUES (?, ?, ?, ?, ?, ?)'
    ).run(String(nombre).trim(), correo, bcrypt.hashSync(password, 10), 'ESTUDIANTE', ahora, ahora);
    const usuario = porId.get(r.lastInsertRowid);
    res.status(201).json({ token: token(usuario), usuario: publico(usuario) });
  });

  app.post('/api/auth/login', (req, res) => {
    const { email, password } = req.body || {};
    const usuario = porEmail.get(normalizar(email));
    if (!usuario || typeof password !== 'string' || !bcrypt.compareSync(password, usuario.password_hash))
      return error(res, 401, 'Correo o contraseña incorrectos.');
    res.json({ token: token(usuario), usuario: publico(usuario) });
  });

  app.post('/api/auth/recuperar', (req, res) => {
    const { email } = req.body || {};
    const problema = validarEmail(email);
    if (problema) return error(res, 400, problema);
    const usuario = porEmail.get(normalizar(email));
    const respuesta = { mensaje: 'Si el correo está registrado, se generó un código de recuperación válido por 15 minutos.' };
    if (usuario) {
      const codigo = String(crypto.randomInt(0, 1_000_000)).padStart(6, '0');
      db.prepare('UPDATE usuarios SET reset_hash = ?, reset_expira = ? WHERE id = ?')
        .run(bcrypt.hashSync(codigo, 8), Date.now() + QUINCE_MINUTOS, usuario.id);
      if (devolverCodigo) respuesta.codigo = codigo;
    }
    res.json(respuesta);
  });

  app.post('/api/auth/restablecer', (req, res) => {
    const { email, codigo, password } = req.body || {};
    const problema = validarEmail(email) || validarPassword(password);
    if (problema) return error(res, 400, problema);
    const usuario = porEmail.get(normalizar(email));
    const valido = usuario && usuario.reset_hash && usuario.reset_expira > Date.now() &&
      /^\d{6}$/.test(String(codigo || '')) && bcrypt.compareSync(String(codigo), usuario.reset_hash);
    if (!valido) return error(res, 400, 'El código no es válido o ya venció.');
    db.prepare('UPDATE usuarios SET password_hash = ?, reset_hash = NULL, reset_expira = NULL, actualizado = ? WHERE id = ?')
      .run(bcrypt.hashSync(password, 10), Date.now(), usuario.id);
    res.json({ mensaje: 'Contraseña actualizada. Ya puedes iniciar sesión.' });
  });

  // ---------- Perfil propio ----------
  app.get('/api/usuarios/me', autenticar, (req, res) => res.json(publico(req.usuario)));

  app.put('/api/usuarios/me', autenticar, (req, res) => {
    const nombre = req.body?.nombre ?? req.usuario.nombre;
    const email = req.body?.email ?? req.usuario.email;
    const problema = validarNombre(nombre) || validarEmail(email);
    if (problema) return error(res, 400, problema);
    const correo = normalizar(email);
    const otro = porEmail.get(correo);
    if (otro && otro.id !== req.usuario.id) return error(res, 409, 'Ese correo ya pertenece a otra cuenta.');
    db.prepare('UPDATE usuarios SET nombre = ?, email = ?, actualizado = ? WHERE id = ?')
      .run(String(nombre).trim(), correo, Date.now(), req.usuario.id);
    const usuario = porId.get(req.usuario.id);
    // Se entrega un token nuevo porque el nombre y el correo viajan dentro del token.
    res.json({ token: token(usuario), usuario: publico(usuario) });
  });

  app.put('/api/usuarios/me/password', autenticar, (req, res) => {
    const { actual, nueva } = req.body || {};
    if (typeof actual !== 'string' || !bcrypt.compareSync(actual, req.usuario.password_hash))
      return error(res, 400, 'La contraseña actual no es correcta.');
    const problema = validarPassword(nueva);
    if (problema) return error(res, 400, problema);
    db.prepare('UPDATE usuarios SET password_hash = ?, actualizado = ? WHERE id = ?')
      .run(bcrypt.hashSync(nueva, 10), Date.now(), req.usuario.id);
    res.json({ mensaje: 'Contraseña cambiada.' });
  });

  // ---------- Gestión de usuarios ----------
  app.get('/api/usuarios', autenticar, permitir('ADMINISTRADOR', 'COORDINADOR'), (req, res) => {
    const rol = req.query.rol;
    if (rol && !ROLES.includes(rol)) return error(res, 400, 'Rol desconocido.');
    const filas = rol
      ? db.prepare('SELECT * FROM usuarios WHERE rol = ? ORDER BY nombre').all(rol)
      : db.prepare('SELECT * FROM usuarios ORDER BY rol, nombre').all();
    res.json(filas.map(publico));
  });

  app.put('/api/usuarios/:id/rol', autenticar, permitir('ADMINISTRADOR'), (req, res) => {
    const id = Number(req.params.id);
    const { rol } = req.body || {};
    if (!ROLES.includes(rol)) return error(res, 400, `El rol debe ser uno de: ${ROLES.join(', ')}.`);
    const usuario = porId.get(id);
    if (!usuario) return error(res, 404, 'Usuario no encontrado.');
    if (usuario.id === req.usuario.id && rol !== 'ADMINISTRADOR')
      return error(res, 400, 'No puedes quitarte tu propio rol de administrador.');
    db.prepare('UPDATE usuarios SET rol = ?, actualizado = ? WHERE id = ?').run(rol, Date.now(), id);
    res.json(publico(porId.get(id)));
  });

  app.delete('/api/usuarios/:id', autenticar, permitir('ADMINISTRADOR'), (req, res) => {
    const id = Number(req.params.id);
    if (id === req.usuario.id) return error(res, 400, 'No puedes eliminar tu propia cuenta.');
    const r = db.prepare('DELETE FROM usuarios WHERE id = ?').run(id);
    if (r.changes === 0) return error(res, 404, 'Usuario no encontrado.');
    res.status(204).end();
  });

  app.use((_req, res) => error(res, 404, 'Ruta no encontrada.'));
  // eslint-disable-next-line no-unused-vars
  app.use((err, _req, res, _next) => {
    if (err.type === 'entity.parse.failed') return error(res, 400, 'El cuerpo debe ser JSON válido.');
    console.error(err);
    error(res, 500, 'Error interno del servidor.');
  });
  return app;
}

module.exports = { crearApp };
