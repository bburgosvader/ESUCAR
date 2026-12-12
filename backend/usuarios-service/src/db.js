// Base de datos del microservicio de usuarios (SQLite embebido de Node.js, sin dependencias nativas).
const { DatabaseSync } = require('node:sqlite');
const fs = require('node:fs');
const path = require('node:path');
const bcrypt = require('bcryptjs');

const ROLES = ['ESTUDIANTE', 'PROFESOR', 'COORDINADOR', 'ADMINISTRADOR'];

function abrirBase(archivo = process.env.DB_FILE || path.join(__dirname, '..', 'data', 'usuarios.db')) {
  if (archivo !== ':memory:') fs.mkdirSync(path.dirname(archivo), { recursive: true });
  const db = new DatabaseSync(archivo);
  db.exec(`
    PRAGMA foreign_keys = ON;
    CREATE TABLE IF NOT EXISTS usuarios (
      id            INTEGER PRIMARY KEY AUTOINCREMENT,
      nombre        TEXT    NOT NULL,
      email         TEXT    NOT NULL UNIQUE,
      password_hash TEXT    NOT NULL,
      rol           TEXT    NOT NULL DEFAULT 'ESTUDIANTE'
                    CHECK (rol IN ('ESTUDIANTE','PROFESOR','COORDINADOR','ADMINISTRADOR')),
      reset_hash    TEXT,
      reset_expira  INTEGER,
      creado        INTEGER NOT NULL,
      actualizado   INTEGER NOT NULL
    );
  `);
  return db;
}

/** Crea una cuenta por rol para poder demostrar los privilegios en la defensa. */
function sembrarDemo(db, password = process.env.DEMO_PASSWORD || 'Esucar2026!') {
  const demo = [
    ['Administrador ESUCAR', 'admin@esucar.cl', 'ADMINISTRADOR'],
    ['Coordinación Académica', 'coordinador@esucar.cl', 'COORDINADOR'],
    ['Profesor Guía Demo', 'profesor@esucar.cl', 'PROFESOR'],
    ['Estudiante Demo', 'estudiante@esucar.cl', 'ESTUDIANTE'],
  ];
  const existe = db.prepare('SELECT 1 FROM usuarios WHERE email = ?');
  const insertar = db.prepare(
    'INSERT INTO usuarios (nombre, email, password_hash, rol, creado, actualizado) VALUES (?, ?, ?, ?, ?, ?)'
  );
  const ahora = Date.now();
  for (const [nombre, email, rol] of demo) {
    if (!existe.get(email)) insertar.run(nombre, email, bcrypt.hashSync(password, 10), rol, ahora, ahora);
  }
}

module.exports = { abrirBase, sembrarDemo, ROLES };
