const express = require('express');
const { pool, tx } = require('../db');
const { HttpError, asyncH, ms, entero } = require('../util');
const { autenticar } = require('../middleware/auth');
const { opcionesDe } = require('./instrumentos');

const router = express.Router();
router.use(autenticar('ALUMNO'));

/** La sesión del alumno está atada a UNA aplicación (la del código que ingresó). */
async function aplicacionDeSesion(conn, req, { exigirEnDesarrollo }) {
  const aplicacionId = Number(req.token.aplicacionId);
  const [rows] = await conn.query(
    `SELECT a.*, i.nombre AS instrumento_nombre, i.instrucciones, i.tiempo_estimado_min, i.escala, i.permite_puntaje
       FROM aplicaciones a JOIN instrumentos i ON i.id = a.instrumento_id
      WHERE a.id = ? AND a.alumno_id = ? FOR UPDATE`,
    [aplicacionId, req.usuario.id]
  );
  const a = rows[0];
  if (!a) throw new HttpError(403, 'Esta sesión no tiene una evaluación asignada.');
  if (exigirEnDesarrollo && a.estado !== 'EN_DESARROLLO') {
    throw new HttpError(409, 'Esta evaluación ya no está disponible. Avisa al profesional.');
  }
  return a;
}

// ---------- Perfil del alumno + evaluación asignada ----------
router.get('/sesion', asyncH(async (req, res) => {
  const [u] = await pool.query('SELECT * FROM usuarios WHERE id = ?', [req.usuario.id]);
  const a = await aplicacionDeSesion(pool, req, { exigirEnDesarrollo: false });
  const [np] = await pool.query('SELECT COUNT(*) AS n FROM preguntas WHERE instrumento_id = ?', [a.instrumento_id]);

  res.json({
    alumno: {
      id: u[0].id,
      nombreUsuario: u[0].nombre_usuario,
      nombreCompleto: u[0].nombre_completo,
      curso: u[0].curso,
      fechaNacimiento: u[0].fecha_nacimiento ? new Date(u[0].fecha_nacimiento).toISOString().slice(0, 10) : null,
    },
    aplicacion: {
      id: a.id,
      estado: a.estado,
      instrumentoNombre: a.instrumento_nombre,
      instrucciones: a.instrucciones,
      tiempoEstimadoMin: a.tiempo_estimado_min,
      nPreguntas: np[0].n,
      fechaInicio: ms(a.fecha_inicio),
    },
  });
}));

// ---------- Preguntas de la prueba ----------
router.get('/prueba', asyncH(async (req, res) => {
  const a = await aplicacionDeSesion(pool, req, { exigirEnDesarrollo: true });
  const [preguntas] = await pool.query('SELECT id, orden, texto FROM preguntas WHERE instrumento_id = ? ORDER BY orden', [a.instrumento_id]);
  res.json({
    aplicacionId: a.id,
    instrumentoNombre: a.instrumento_nombre,
    instrucciones: a.instrucciones,
    tiempoEstimadoMin: a.tiempo_estimado_min,
    opciones: opcionesDe(a.escala),
    preguntas: preguntas.map((p) => ({ id: p.id, orden: p.orden, texto: p.texto })),
  });
}));

// ---------- Registrar respuestas y finalizar ----------
router.post('/respuestas', asyncH(async (req, res) => {
  const lista = req.body.respuestas;
  if (!Array.isArray(lista) || lista.length === 0) throw new HttpError(400, 'No se recibieron respuestas.');

  await tx(async (conn) => {
    const a = await aplicacionDeSesion(conn, req, { exigirEnDesarrollo: true });
    const nOpciones = opcionesDe(a.escala).length;
    const [preguntas] = await conn.query('SELECT id FROM preguntas WHERE instrumento_id = ?', [a.instrumento_id]);
    const idsValidos = new Set(preguntas.map((p) => p.id));

    const porPregunta = new Map();
    for (const r of lista) {
      const preguntaId = entero(r.preguntaId, 'preguntaId', { min: 1 });
      const valor = entero(r.valor, 'valor', { min: 1, max: nOpciones });
      if (!idsValidos.has(preguntaId)) throw new HttpError(400, 'Hay una respuesta que no pertenece a esta prueba.');
      porPregunta.set(preguntaId, valor);
    }
    if (porPregunta.size !== idsValidos.size) throw new HttpError(400, 'Debes responder todas las preguntas.');

    let puntaje = 0;
    for (const [preguntaId, valor] of porPregunta) {
      await conn.query(
        'INSERT INTO respuestas (aplicacion_id, pregunta_id, valor) VALUES (?, ?, ?) ON DUPLICATE KEY UPDATE valor = VALUES(valor)',
        [a.id, preguntaId, valor]
      );
      puntaje += valor;
    }
    await conn.query(
      "UPDATE aplicaciones SET estado = 'FINALIZADA', fecha_fin = ?, puntaje_prueba = ? WHERE id = ?",
      [new Date(), a.permite_puntaje ? puntaje : null, a.id]
    );
  });
  // No se devuelve ningún resultado al alumno
  res.json({ ok: true });
}));

module.exports = router;
