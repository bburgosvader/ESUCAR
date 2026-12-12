const { test, beforeEach } = require('node:test');
const assert = require('node:assert/strict');
const request = require('supertest');
const jwt = require('jsonwebtoken');
const { abrirBase } = require('../src/db');
const { crearApp } = require('../src/app');

let app;
beforeEach(() => { app = crearApp(abrirBase(':memory:'), { jwtSecret: 'test' }); });
const token = (id, rol, nombre = `Usuario ${id}`) => `Bearer ${jwt.sign({ sub: id, nombre, email: `u${id}@esucar.cl`, rol }, 'test')}`;
const EST = token(1, 'ESTUDIANTE', 'Ana');
const EST2 = token(2, 'ESTUDIANTE', 'Beto');
const PROF = token(3, 'PROFESOR', 'Profe');
const COORD = token(4, 'COORDINADOR');
const ADMIN = token(5, 'ADMINISTRADOR');
const crear = (auth, etapa = 'planteamiento', texto = 'Redacté el problema') =>
  request(app).post('/api/avances').set('Authorization', auth).send({ etapa, texto });

test('sin token responde 401', async () => {
  assert.equal((await request(app).get('/api/avances')).status, 401);
  assert.equal((await request(app).get('/api/avances').set('Authorization', 'Bearer x')).status, 401);
});

test('CRUD completo del estudiante', async () => {
  const c = await crear(EST);
  assert.equal(c.status, 201);
  assert.equal(c.body.autorNombre, 'Ana');
  const lista = await request(app).get('/api/avances?etapa=planteamiento').set('Authorization', EST);
  assert.equal(lista.body.length, 1);
  const uno = await request(app).get(`/api/avances/${c.body.id}`).set('Authorization', EST);
  assert.equal(uno.body.texto, 'Redacté el problema');
  const upd = await request(app).put(`/api/avances/${c.body.id}`).set('Authorization', EST).send({ texto: 'Texto corregido' });
  assert.equal(upd.body.texto, 'Texto corregido');
  assert.equal((await request(app).delete(`/api/avances/${c.body.id}`).set('Authorization', EST)).status, 204);
  assert.equal((await request(app).get('/api/avances').set('Authorization', EST)).body.length, 0);
});

test('validaciones de creación', async () => {
  assert.equal((await crear(EST, 'etapa con espacios')).status, 400);
  assert.equal((await crear(EST, 'marco', 'no')).status, 400);
  assert.equal((await crear(PROF)).status, 403);
  assert.equal((await request(app).get('/api/avances?etapa=$$').set('Authorization', EST)).status, 400);
});

test('cada estudiante ve solo sus avances; docentes ven todos', async () => {
  const a = await crear(EST);
  await crear(EST2, 'marco', 'Busqué bibliografía');
  assert.equal((await request(app).get('/api/avances').set('Authorization', EST)).body.length, 1);
  assert.equal((await request(app).get(`/api/avances/${a.body.id}`).set('Authorization', EST2)).status, 404);
  assert.equal((await request(app).put(`/api/avances/${a.body.id}`).set('Authorization', EST2).send({ texto: 'hackeado' })).status, 404);
  assert.equal((await request(app).get('/api/avances').set('Authorization', PROF)).body.length, 2);
});

test('profesor comenta; luego el estudiante no puede editar ni borrar', async () => {
  const a = await crear(EST);
  assert.equal((await request(app).put(`/api/avances/${a.body.id}`).set('Authorization', PROF).send({ comentario: 'x' })).status, 400);
  const rev = await request(app).put(`/api/avances/${a.body.id}`).set('Authorization', PROF).send({ comentario: 'Bien planteado' });
  assert.equal(rev.body.revisor, 'Profe');
  assert.equal((await request(app).get('/api/avances?pendientes=true').set('Authorization', PROF)).body.length, 0);
  assert.equal((await request(app).put(`/api/avances/${a.body.id}`).set('Authorization', EST).send({ texto: 'Cambio tarde' })).status, 409);
  assert.equal((await request(app).delete(`/api/avances/${a.body.id}`).set('Authorization', EST)).status, 409);
});

test('permisos de borrado y comentario por rol', async () => {
  const a = await crear(EST);
  assert.equal((await request(app).delete(`/api/avances/${a.body.id}`).set('Authorization', PROF)).status, 403);
  assert.equal((await request(app).put(`/api/avances/${a.body.id}`).set('Authorization', ADMIN).send({ comentario: 'Hola mundo' })).status, 403);
  assert.equal((await request(app).delete(`/api/avances/${a.body.id}`).set('Authorization', ADMIN)).status, 204);
  assert.equal((await request(app).delete(`/api/avances/${a.body.id}`).set('Authorization', ADMIN)).status, 404);
});

test('resumen solo para docentes', async () => {
  await crear(EST);
  await crear(EST, 'marco', 'Leí tres papers');
  const b = await crear(EST2);
  await request(app).put(`/api/avances/${b.body.id}`).set('Authorization', COORD).send({ comentario: 'Revisado por coordinación' });
  assert.equal((await request(app).get('/api/avances/resumen').set('Authorization', EST)).status, 403);
  const r = await request(app).get('/api/avances/resumen').set('Authorization', COORD);
  assert.equal(r.body.total, 3);
  assert.equal(r.body.sinRevisar, 2);
  assert.equal(r.body.porEstudiante.length, 2);
  assert.deepEqual(r.body.porEtapa.map((e) => e.etapa), ['marco', 'planteamiento']);
});

test('entregas: el estudiante envía y el profesor aprueba o devuelve', async () => {
  const envio = await request(app).put('/api/entregas/problema').set('Authorization', EST).send({ estado: 'ENVIADO' });
  assert.equal(envio.status, 201);
  assert.equal(envio.body.estado, 'ENVIADO');
  assert.equal((await request(app).put('/api/entregas/problema').set('Authorization', EST).send({ estado: 'APROBADO' })).status, 400);
  assert.equal((await request(app).put('/api/entregas/problema').set('Authorization', PROF).send({ estado: 'ENVIADO' })).status, 403);
  const pendientes = await request(app).get('/api/entregas?estado=ENVIADO').set('Authorization', PROF);
  assert.equal(pendientes.body.length, 1);
  const id = pendientes.body[0].id;
  assert.equal((await request(app).put(`/api/entregas/${id}/revision`).set('Authorization', EST).send({ estado: 'APROBADO' })).status, 403);
  assert.equal((await request(app).put(`/api/entregas/${id}/revision`).set('Authorization', PROF).send({ estado: 'EN_DESARROLLO', retroalimentacion: 'corto' })).status, 400);
  const devuelto = await request(app).put(`/api/entregas/${id}/revision`).set('Authorization', PROF).send({ estado: 'EN_DESARROLLO', retroalimentacion: 'Delimita mejor la población' });
  assert.equal(devuelto.body.estado, 'EN_DESARROLLO');
  assert.equal(devuelto.body.revisor, 'Profe');
  assert.equal((await request(app).put(`/api/entregas/${id}/revision`).set('Authorization', PROF).send({ estado: 'APROBADO' })).status, 409);
  // Reenvío y aprobación
  const reenvio = await request(app).put('/api/entregas/problema').set('Authorization', EST).send({ estado: 'ENVIADO' });
  assert.equal(reenvio.status, 200);
  const ok = await request(app).put(`/api/entregas/${id}/revision`).set('Authorization', COORD).send({ estado: 'APROBADO', retroalimentacion: '' });
  assert.equal(ok.body.estado, 'APROBADO');
  assert.equal((await request(app).put('/api/entregas/problema').set('Authorization', EST).send({ estado: 'ENVIADO' })).status, 409);
  // Cada estudiante ve solo sus entregas
  assert.equal((await request(app).get('/api/entregas').set('Authorization', EST2)).body.length, 0);
  assert.equal((await request(app).get('/api/entregas').set('Authorization', EST)).body.length, 1);
  assert.equal((await request(app).get('/api/entregas?estado=OTRO').set('Authorization', PROF)).status, 400);
  const resumen = await request(app).get('/api/avances/resumen').set('Authorization', ADMIN);
  assert.deepEqual(resumen.body.entregas, [{ estado: 'APROBADO', total: 1 }]);
});
