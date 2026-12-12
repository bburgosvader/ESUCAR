const { abrirBase, sembrarDemo } = require('./db');
const { crearApp } = require('./app');

const db = abrirBase();
if (process.env.SEED_DEMO !== 'false') sembrarDemo(db);

const puerto = Number(process.env.PORT || 3001);
crearApp(db).listen(puerto, '0.0.0.0', () => {
  console.log(`usuarios-service escuchando en http://localhost:${puerto}`);
});
