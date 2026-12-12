// Microservicio de avances: CRUD de la bitácora del Trabajo de Título y comentarios docentes.
// Confía en el token JWT emitido por usuarios-service (mismo secreto compartido).
const express = require('express');
const jwt = require('jsonwebtoken');

const ETAPA = /^[a-z0-9_-]{1,40}$/i;
const DOCENTES = ['PROFESOR', 'COORDINADOR', 'ADMINISTRADOR'];

function crearApp(db, opciones = {}) {
  const secreto = opciones.jwtSecret || process.env.JWT_SECRET || 'esucar-dev-secret';
  const app = express();
  app.use(express.json({ limit: '20kb' }));

  const error = (res, status, mensaje) => res.status(status).json({ error: mensaje });
  const porId = db.prepare('SELECT * FROM avances WHERE id = ?');
  const publico = (a) => ({
    id: a.id, etapa: a.etapa, texto: a.texto,
    autorId: a.autor_id, autorNombre: a.autor_nombre, autorEmail: a.autor_email,
    comentario: a.comentario, revisor: a.revisor, creado: a.creado, actualizado: a.actualizado,
  });

  function autenticar(req, res, next) {
    const [tipo, valor] = String(req.headers.authorization || '').split(' ');
    if (tipo !== 'Bearer' || !valor) return error(res, 401, 'Falta el token de sesión.');
    try {
      const d = jwt.verify(valor, secreto);
      req.usuario = { id: Number(d.sub), nombre: d.nombre, email: d.email, rol: d.rol };
      next();
    } catch {
      error(res, 401, 'Sesión inválida o vencida. Inicia sesión nuevamente.');
    }
  }
  const permitir = (...roles) => (req, res, next) =>
    roles.includes(req.usuario.rol) ? next() : error(res, 403, 'Tu rol no tiene permiso para esta acción.');
  const esDocente = (u) => DOCENTES.includes(u.rol);

  function validarTexto(texto) {
    const v = String(texto ?? '').trim();
    return v.length >= 3 && v.length <= 500 ? null : 'El avance debe tener entre 3 y 500 caracteres.';
  }

  app.get('/health', (_req, res) => res.json({ servicio: 'avances', estado: 'ok' }));
  app.use('/api/avances', autenticar);

  // Resumen para coordinación y docentes (debe ir antes de /:id).
  app.get('/api/avances/resumen', permitir(...DOCENTES), (_req, res) => {
    const porEtapa = db.prepare('SELECT etapa, COUNT(*) AS total FROM avances GROUP BY etapa ORDER BY etapa').all();
    const porEstudiante = db.prepare(`
      SELECT autor_id AS autorId, autor_nombre AS autorNombre, COUNT(*) AS total,
             SUM(CASE WHEN comentario <> '' THEN 1 ELSE 0 END) AS revisados, MAX(creado) AS ultimo
      FROM avances GROUP BY autor_id, autor_nombre ORDER BY autor_nombre`).all();
    const total = db.prepare('SELECT COUNT(*) AS n FROM avances').get().n;
    const sinRevisar = db.prepare("SELECT COUNT(*) AS n FROM avances WHERE comentario = ''").get().n;
    const entregas = db.prepare('SELECT estado, COUNT(*) AS total FROM entregas GROUP BY estado').all();
    res.json({ total, sinRevisar, porEtapa, porEstudiante, entregas });
  });

  // READ: el estudiante ve solo los suyos; los docentes ven todos.
  app.get('/api/avances', (req, res) => {
    const { etapa } = req.query;
    if (etapa && !ETAPA.test(etapa)) return error(res, 400, 'Etapa inválida.');
    const condiciones = [];
    const valores = [];
    if (!esDocente(req.usuario)) { condiciones.push('autor_id = ?'); valores.push(req.usuario.id); }
    if (etapa) { condiciones.push('etapa = ?'); valores.push(etapa); }
    if (req.query.pendientes === 'true') condiciones.push("comentario = ''");
    const where = condiciones.length ? `WHERE ${condiciones.join(' AND ')}` : '';
    const filas = db.prepare(`SELECT * FROM avances ${where} ORDER BY creado DESC, id DESC`).all(...valores);
    res.json(filas.map(publico));
  });

  app.get('/api/avances/:id', (req, res) => {
    const a = porId.get(Number(req.params.id));
    if (!a || (!esDocente(req.usuario) && a.autor_id !== req.usuario.id)) return error(res, 404, 'Avance no encontrado.');
    res.json(publico(a));
  });

  // CREATE: solo estudiantes registran avances.
  app.post('/api/avances', permitir('ESTUDIANTE'), (req, res) => {
    const { etapa, texto } = req.body || {};
    if (!ETAPA.test(String(etapa || ''))) return error(res, 400, 'Etapa inválida.');
    const problema = validarTexto(texto);
    if (problema) return error(res, 400, problema);
    const ahora = Date.now();
    const u = req.usuario;
    const r = db.prepare(`INSERT INTO avances (etapa, texto, autor_id, autor_nombre, autor_email, creado, actualizado)
      VALUES (?, ?, ?, ?, ?, ?, ?)`).run(etapa, String(texto).trim(), u.id, u.nombre, u.email, ahora, ahora);
    res.status(201).json(publico(porId.get(r.lastInsertRowid)));
  });

  // UPDATE: el autor edita el texto; profesor/coordinador escriben el comentario de revisión.
  app.put('/api/avances/:id', (req, res) => {
    const a = porId.get(Number(req.params.id));
    const u = req.usuario;
    if (!a || (!esDocente(u) && a.autor_id !== u.id)) return error(res, 404, 'Avance no encontrado.');
    const ahora = Date.now();
    if (u.rol === 'ESTUDIANTE') {
      if (a.comentario) return error(res, 409, 'El avance ya fue revisado y no se puede editar.');
      const problema = validarTexto(req.body?.texto);
      if (problema) return error(res, 400, problema);
      db.prepare('UPDATE avances SET texto = ?, actualizado = ? WHERE id = ?').run(String(req.body.texto).trim(), ahora, a.id);
    } else if (u.rol === 'PROFESOR' || u.rol === 'COORDINADOR') {
      const comentario = String(req.body?.comentario ?? '').trim();
      if (comentario.length < 3 || comentario.length > 1000) return error(res, 400, 'El comentario debe tener entre 3 y 1000 caracteres.');
      db.prepare('UPDATE avances SET comentario = ?, revisor = ?, actualizado = ? WHERE id = ?').run(comentario, u.nombre, ahora, a.id);
    } else {
      return error(res, 403, 'El administrador gestiona cuentas, no revisa avances.');
    }
    res.json(publico(porId.get(a.id)));
  });

  // DELETE: el autor (si no fue revisado) o un administrador.
  app.delete('/api/avances/:id', (req, res) => {
    const a = porId.get(Number(req.params.id));
    const u = req.usuario;
    const esAutor = a && a.autor_id === u.id;
    if (!a || (!esAutor && !esDocente(u))) return error(res, 404, 'Avance no encontrado.');
    if (u.rol !== 'ADMINISTRADOR' && !esAutor) return error(res, 403, 'Solo el autor o un administrador pueden eliminar avances.');
    if (u.rol === 'ESTUDIANTE' && a.comentario) return error(res, 409, 'El avance ya fue revisado y no se puede eliminar.');
    db.prepare('DELETE FROM avances WHERE id = ?').run(a.id);
    res.status(204).end();
  });

  // ---------- Entregas de hitos (estado de cada etapa por estudiante) ----------
  const entregaPorId = db.prepare('SELECT * FROM entregas WHERE id = ?');
  const entregaPublica = (e) => ({
    id: e.id, etapa: e.etapa, autorId: e.autor_id, autorNombre: e.autor_nombre, estado: e.estado,
    retroalimentacion: e.retroalimentacion, revisor: e.revisor, actualizado: e.actualizado,
  });
  app.use('/api/entregas', autenticar);

  app.get('/api/entregas', (req, res) => {
    const { estado } = req.query;
    if (estado && !['EN_DESARROLLO', 'ENVIADO', 'APROBADO'].includes(estado)) return error(res, 400, 'Estado inválido.');
    const condiciones = [];
    const valores = [];
    if (!esDocente(req.usuario)) { condiciones.push('autor_id = ?'); valores.push(req.usuario.id); }
    if (estado) { condiciones.push('estado = ?'); valores.push(estado); }
    const where = condiciones.length ? `WHERE ${condiciones.join(' AND ')}` : '';
    res.json(db.prepare(`SELECT * FROM entregas ${where} ORDER BY actualizado DESC`).all(...valores).map(entregaPublica));
  });

  // El estudiante registra el envío de un hito (crea o actualiza su entrega de esa etapa).
  app.put('/api/entregas/:etapa', permitir('ESTUDIANTE'), (req, res) => {
    const { etapa } = req.params;
    if (!ETAPA.test(etapa)) return error(res, 400, 'Etapa inválida.');
    if (req.body?.estado !== 'ENVIADO') return error(res, 400, 'El estudiante solo puede registrar el estado ENVIADO.');
    const u = req.usuario;
    const actual = db.prepare('SELECT * FROM entregas WHERE autor_id = ? AND etapa = ?').get(u.id, etapa);
    if (actual?.estado === 'APROBADO') return error(res, 409, 'Este hito ya fue aprobado.');
    const ahora = Date.now();
    if (actual) {
      db.prepare("UPDATE entregas SET estado = 'ENVIADO', autor_nombre = ?, actualizado = ? WHERE id = ?").run(u.nombre, ahora, actual.id);
      return res.json(entregaPublica(entregaPorId.get(actual.id)));
    }
    const r = db.prepare("INSERT INTO entregas (etapa, autor_id, autor_nombre, estado, actualizado) VALUES (?, ?, ?, 'ENVIADO', ?)")
      .run(etapa, u.id, u.nombre, ahora);
    res.status(201).json(entregaPublica(entregaPorId.get(r.lastInsertRowid)));
  });

  // Profesor o coordinador aprueban o devuelven un hito enviado.
  app.put('/api/entregas/:id/revision', permitir('PROFESOR', 'COORDINADOR'), (req, res) => {
    const e = entregaPorId.get(Number(req.params.id));
    if (!e) return error(res, 404, 'Entrega no encontrada.');
    if (e.estado !== 'ENVIADO') return error(res, 409, 'Solo se pueden revisar hitos en estado ENVIADO.');
    const estado = req.body?.estado;
    const retro = String(req.body?.retroalimentacion ?? '').trim();
    if (!['APROBADO', 'EN_DESARROLLO'].includes(estado)) return error(res, 400, 'El estado debe ser APROBADO o EN_DESARROLLO.');
    if (retro.length > 2000) return error(res, 400, 'La retroalimentación admite hasta 2000 caracteres.');
    if (estado === 'EN_DESARROLLO' && retro.length < 10) return error(res, 400, 'Para devolver el hito describe las correcciones (mínimo 10 caracteres).');
    db.prepare('UPDATE entregas SET estado = ?, retroalimentacion = ?, revisor = ?, actualizado = ? WHERE id = ?')
      .run(estado, retro, req.usuario.nombre, Date.now(), e.id);
    res.json(entregaPublica(entregaPorId.get(e.id)));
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
