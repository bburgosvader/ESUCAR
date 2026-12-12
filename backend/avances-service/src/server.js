const { abrirBase } = require('./db');
const { crearApp } = require('./app');

const puerto = Number(process.env.PORT || 3002);
crearApp(abrirBase()).listen(puerto, '0.0.0.0', () => {
  console.log(`avances-service escuchando en http://localhost:${puerto}`);
});
