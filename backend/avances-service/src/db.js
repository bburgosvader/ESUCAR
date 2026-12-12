// Base de datos del microservicio de avances (bitácora compartida entre estudiante y docentes).
const { DatabaseSync } = require('node:sqlite');
const fs = require('node:fs');
const path = require('node:path');

function abrirBase(archivo = process.env.DB_FILE || path.join(__dirname, '..', 'data', 'avances.db')) {
  if (archivo !== ':memory:') fs.mkdirSync(path.dirname(archivo), { recursive: true });
  const db = new DatabaseSync(archivo);
  db.exec(`
    CREATE TABLE IF NOT EXISTS avances (
      id           INTEGER PRIMARY KEY AUTOINCREMENT,
      etapa        TEXT    NOT NULL,
      texto        TEXT    NOT NULL,
      autor_id     INTEGER NOT NULL,
      autor_nombre TEXT    NOT NULL,
      autor_email  TEXT    NOT NULL,
      comentario   TEXT    NOT NULL DEFAULT '',
      revisor      TEXT    NOT NULL DEFAULT '',
      creado       INTEGER NOT NULL,
      actualizado  INTEGER NOT NULL
    );
    CREATE INDEX IF NOT EXISTS idx_avances_autor_etapa ON avances (autor_id, etapa);
    CREATE TABLE IF NOT EXISTS entregas (
      id                INTEGER PRIMARY KEY AUTOINCREMENT,
      etapa             TEXT    NOT NULL,
      autor_id          INTEGER NOT NULL,
      autor_nombre      TEXT    NOT NULL,
      estado            TEXT    NOT NULL CHECK (estado IN ('EN_DESARROLLO','ENVIADO','APROBADO')),
      retroalimentacion TEXT    NOT NULL DEFAULT '',
      revisor           TEXT    NOT NULL DEFAULT '',
      actualizado       INTEGER NOT NULL,
      UNIQUE (autor_id, etapa)
    );
  `);
  return db;
}

module.exports = { abrirBase };
