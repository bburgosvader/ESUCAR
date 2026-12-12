const { test, beforeEach } = require('node:test');
const assert = require('node:assert/strict');
const request = require('supertest');
const { abrirBase, sembrarDemo } = require('../src/db');
const { crearApp } = require('../src/app');

let app;
const PASS = 'Esucar2026!';
beforeEach(() => {
  const db = abrirBase(':memory:');
  sembrarDemo(db, PASS);
  app = crearApp(db, { jwtSecret: 'test', devolverCodigo: true });
});
const login = async (email, password = PASS) => (await request(app).post('/api/auth/login').send({ email, password })).body.token;

test('registro crea un ESTUDIANTE y entrega token', async () => {
  const r = await request(app).post('/api/auth/registro').send({ nombre: 'Ana Pérez', email: 'Ana@Mail.cl', password: '12345678' });
  assert.equal(r.status, 201);
  assert.equal(r.body.usuario.rol, 'ESTUDIANTE');
  assert.equal(r.body.usuario.email, 'ana@mail.cl');
  assert.ok(r.body.token);
});

test('registro valida campos y correo duplicado', async () => {
  assert.equal((await request(app).post('/api/auth/registro').send({ nombre: 'A', email: 'x@y.cl', password: '12345678' })).status, 400);
  assert.equal((await request(app).post('/api/auth/registro').send({ nombre: 'Ana', email: 'malo', password: '12345678' })).status, 400);
  assert.equal((await request(app).post('/api/auth/registro').send({ nombre: 'Ana', email: 'x@y.cl', password: 'corta' })).status, 400);
  assert.equal((await request(app).post('/api/auth/registro').send({ nombre: 'Ana', email: 'estudiante@esucar.cl', password: '12345678' })).status, 409);
});

test('login correcto e incorrecto', async () => {
  const ok = await request(app).post('/api/auth/login').send({ email: 'profesor@esucar.cl', password: PASS });
  assert.equal(ok.status, 200);
  assert.equal(ok.body.usuario.rol, 'PROFESOR');
  const mal = await request(app).post('/api/auth/login').send({ email: 'profesor@esucar.cl', password: 'otra-clave' });
  assert.equal(mal.status, 401);
});

test('recuperación de contraseña con código', async () => {
  const r = await request(app).post('/api/auth/recuperar').send({ email: 'estudiante@esucar.cl' });
  assert.equal(r.status, 200);
  assert.match(r.body.codigo, /^\d{6}$/);
  const malo = await request(app).post('/api/auth/restablecer').send({ email: 'estudiante@esucar.cl', codigo: '000000x', password: 'NuevaClave1' });
  assert.equal(malo.status, 400);
  const ok = await request(app).post('/api/auth/restablecer').send({ email: 'estudiante@esucar.cl', codigo: r.body.codigo, password: 'NuevaClave1' });
  assert.equal(ok.status, 200);
  assert.ok(await login('estudiante@esucar.cl', 'NuevaClave1'));
  // El código es de un solo uso.
  const repetido = await request(app).post('/api/auth/restablecer').send({ email: 'estudiante@esucar.cl', codigo: r.body.codigo, password: 'OtraClave22' });
  assert.equal(repetido.status, 400);
});

test('recuperar no revela si el correo existe', async () => {
  const r = await request(app).post('/api/auth/recuperar').send({ email: 'nadie@esucar.cl' });
  assert.equal(r.status, 200);
  assert.equal(r.body.codigo, undefined);
});

test('perfil: ver, modificar y cambiar contraseña', async () => {
  const t = await login('estudiante@esucar.cl');
  assert.equal((await request(app).get('/api/usuarios/me')).status, 401);
  const me = await request(app).get('/api/usuarios/me').set('Authorization', `Bearer ${t}`);
  assert.equal(me.body.email, 'estudiante@esucar.cl');
  const upd = await request(app).put('/api/usuarios/me').set('Authorization', `Bearer ${t}`).send({ nombre: 'Juan Soto', email: 'juan@esucar.cl' });
  assert.equal(upd.status, 200);
  assert.equal(upd.body.usuario.nombre, 'Juan Soto');
  const dup = await request(app).put('/api/usuarios/me').set('Authorization', `Bearer ${t}`).send({ email: 'admin@esucar.cl' });
  assert.equal(dup.status, 409);
  const malPw = await request(app).put('/api/usuarios/me/password').set('Authorization', `Bearer ${t}`).send({ actual: 'x', nueva: 'NuevaClave1' });
  assert.equal(malPw.status, 400);
  const pw = await request(app).put('/api/usuarios/me/password').set('Authorization', `Bearer ${t}`).send({ actual: PASS, nueva: 'NuevaClave1' });
  assert.equal(pw.status, 200);
  assert.ok(await login('juan@esucar.cl', 'NuevaClave1'));
});

test('roles: solo ADMINISTRADOR gestiona, COORDINADOR solo lista', async () => {
  const est = await login('estudiante@esucar.cl');
  const coord = await login('coordinador@esucar.cl');
  const admin = await login('admin@esucar.cl');
  assert.equal((await request(app).get('/api/usuarios').set('Authorization', `Bearer ${est}`)).status, 403);
  const lista = await request(app).get('/api/usuarios').set('Authorization', `Bearer ${coord}`);
  assert.equal(lista.status, 200);
  assert.equal(lista.body.length, 4);
  const estudiante = lista.body.find((u) => u.rol === 'ESTUDIANTE');
  assert.equal((await request(app).put(`/api/usuarios/${estudiante.id}/rol`).set('Authorization', `Bearer ${coord}`).send({ rol: 'PROFESOR' })).status, 403);
  assert.equal((await request(app).put(`/api/usuarios/${estudiante.id}/rol`).set('Authorization', `Bearer ${admin}`).send({ rol: 'JEFE' })).status, 400);
  const cambio = await request(app).put(`/api/usuarios/${estudiante.id}/rol`).set('Authorization', `Bearer ${admin}`).send({ rol: 'PROFESOR' });
  assert.equal(cambio.body.rol, 'PROFESOR');
  assert.equal((await request(app).delete(`/api/usuarios/${estudiante.id}`).set('Authorization', `Bearer ${admin}`)).status, 204);
  assert.equal((await request(app).delete(`/api/usuarios/${estudiante.id}`).set('Authorization', `Bearer ${admin}`)).status, 404);
});

test('el administrador no puede quitarse su rol ni eliminarse', async () => {
  const admin = await login('admin@esucar.cl');
  const me = (await request(app).get('/api/usuarios/me').set('Authorization', `Bearer ${admin}`)).body;
  assert.equal((await request(app).put(`/api/usuarios/${me.id}/rol`).set('Authorization', `Bearer ${admin}`).send({ rol: 'ESTUDIANTE' })).status, 400);
  assert.equal((await request(app).delete(`/api/usuarios/${me.id}`).set('Authorization', `Bearer ${admin}`)).status, 400);
});

test('token inválido y JSON mal formado', async () => {
  assert.equal((await request(app).get('/api/usuarios/me').set('Authorization', 'Bearer basura')).status, 401);
  const r = await request(app).post('/api/auth/login').set('Content-Type', 'application/json').send('{malo');
  assert.equal(r.status, 400);
});
