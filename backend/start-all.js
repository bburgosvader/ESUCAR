// Levanta ambos microservicios con un solo comando: npm start
const { spawn } = require('node:child_process');
const path = require('node:path');

const servicios = ['usuarios-service', 'avances-service'];
const procesos = servicios.map((nombre) => {
  const p = spawn(process.execPath, ['--disable-warning=ExperimentalWarning', 'src/server.js'], {
    cwd: path.join(__dirname, nombre), stdio: 'inherit', env: process.env,
  });
  p.on('exit', (code) => { if (code) console.error(`${nombre} terminó con código ${code}`); });
  return p;
});
const cerrar = () => { procesos.forEach((p) => p.kill()); process.exit(0); };
process.on('SIGINT', cerrar);
process.on('SIGTERM', cerrar);
