require('dotenv').config();
const express = require('express');
const helmet = require('helmet');
const { pool } = require('./db');
const { HttpError } = require('./util');

if (!process.env.JWT_SECRET || process.env.JWT_SECRET.length < 32) {
  console.error('Falta JWT_SECRET (mínimo 32 caracteres) en el archivo .env');
  process.exit(1);
}

const app = express();
app.disable('x-powered-by');
app.use(helmet());
app.use(express.json({ limit: '100kb' }));

app.get('/api/salud', async (_req, res) => {
  try {
    await pool.query('SELECT 1');
    res.json({ ok: true, baseDeDatos: 'conectada' });
  } catch {
    res.status(503).json({ ok: false, baseDeDatos: 'sin conexión' });
  }
});

app.use('/api/auth', require('./routes/auth'));
app.use('/api/perfil', require('./routes/perfil'));
app.use('/api/alumnos', require('./routes/alumnos'));
app.use('/api/instrumentos', require('./routes/instrumentos'));
app.use('/api/aplicaciones', require('./routes/aplicaciones'));
app.use('/api/resultados', require('./routes/resultados'));
app.use('/api/auditoria', require('./routes/auditoria'));
app.use('/api/alumno', require('./routes/alumno'));

app.use((_req, _res, next) => next(new HttpError(404, 'Ruta no encontrada.')));

// eslint-disable-next-line no-unused-vars
app.use((err, _req, res, _next) => {
  if (err.type === 'entity.parse.failed') return res.status(400).json({ error: 'JSON inválido.' });
  if (err instanceof HttpError) return res.status(err.status).json({ error: err.message });
  console.error(err);
  res.status(500).json({ error: 'Error interno del servidor.' });
});

const PORT = Number(process.env.PORT || 3000);
if (require.main === module) {
  app.listen(PORT, () => console.log(`API MPAZ PsicoEvalúa escuchando en el puerto ${PORT}`));
}
module.exports = app;
