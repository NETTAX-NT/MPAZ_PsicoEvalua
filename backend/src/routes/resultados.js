const express = require('express');
const { pool } = require('../db');
const { asyncH, ms } = require('../util');
const { autenticar, auditar } = require('../middleware/auth');
const { opcionesDe } = require('./instrumentos');

const router = express.Router();
router.use(autenticar('PSICOLOGO'));

const redondear = (n, d = 2) => (n === null || n === undefined ? null : Math.round(n * 10 ** d) / 10 ** d);

/**
 * Resultados y análisis de las aplicaciones finalizadas del psicólogo, agrupados por material.
 * Los puntajes son valores de apoyo: no constituyen diagnóstico.
 */
router.get('/', asyncH(async (req, res) => {
  const psicologoId = req.usuario.id;

  const [conteos] = await pool.query(
    'SELECT estado, COUNT(*) AS n FROM aplicaciones WHERE psicologo_id = ? GROUP BY estado',
    [psicologoId]
  );
  const porEstado = Object.fromEntries(conteos.map((c) => [c.estado, c.n]));

  const [aplicaciones] = await pool.query(
    `SELECT a.id, a.instrumento_id, a.alumno_id, a.estado, a.puntaje_prueba, a.fecha_fin,
            u.nombre_usuario, u.nombre_completo, u.curso
       FROM aplicaciones a JOIN usuarios u ON u.id = a.alumno_id
      WHERE a.psicologo_id = ? AND a.estado IN ('FINALIZADA','REVISADA')
      ORDER BY a.fecha_fin DESC`,
    [psicologoId]
  );

  const [dist] = await pool.query(
    `SELECT r.pregunta_id, r.valor, COUNT(*) AS n
       FROM respuestas r JOIN aplicaciones a ON a.id = r.aplicacion_id
      WHERE a.psicologo_id = ? AND a.estado IN ('FINALIZADA','REVISADA')
      GROUP BY r.pregunta_id, r.valor`,
    [psicologoId]
  );

  const idsInstrumentos = [...new Set(aplicaciones.map((a) => a.instrumento_id))];
  let instrumentos = [];
  let preguntas = [];
  if (idsInstrumentos.length) {
    [instrumentos] = await pool.query('SELECT * FROM instrumentos WHERE id IN (?) ORDER BY nombre', [idsInstrumentos]);
    [preguntas] = await pool.query('SELECT id, instrumento_id, orden, texto FROM preguntas WHERE instrumento_id IN (?) ORDER BY orden', [idsInstrumentos]);
  }

  const resultado = instrumentos.map((ins) => {
    const opciones = opcionesDe(ins.escala);
    const nOpc = opciones.length;
    const qs = preguntas.filter((p) => p.instrumento_id === ins.id);
    const apps = aplicaciones.filter((a) => a.instrumento_id === ins.id);
    const puntajeMax = ins.permite_puntaje ? qs.length * nOpc : null;

    const puntajes = apps.map((a) => a.puntaje_prueba).filter((p) => p !== null);
    const promedio = puntajes.length ? puntajes.reduce((s, p) => s + p, 0) / puntajes.length : null;

    return {
      instrumentoId: ins.id,
      nombre: ins.nombre,
      opciones,
      nPreguntas: qs.length,
      permitePuntaje: !!ins.permite_puntaje,
      puntajeMax,
      finalizadas: apps.length,
      promedio: redondear(promedio),
      minimo: puntajes.length ? Math.min(...puntajes) : null,
      maximo: puntajes.length ? Math.max(...puntajes) : null,
      preguntas: qs.map((q) => {
        const filas = dist.filter((d) => d.pregunta_id === q.id);
        const distribucion = opciones.map((_, k) => filas.find((f) => f.valor === k + 1)?.n || 0);
        const total = distribucion.reduce((s, n) => s + n, 0);
        const suma = distribucion.reduce((s, n, k) => s + n * (k + 1), 0);
        return { orden: q.orden, texto: q.texto, promedio: total ? redondear(suma / total) : null, distribucion };
      }),
      alumnos: apps.map((a) => ({
        aplicacionId: a.id,
        alumnoId: a.alumno_id,
        alumnoUsuario: a.nombre_usuario,
        alumnoNombre: a.nombre_completo,
        curso: a.curso,
        estado: a.estado,
        puntaje: a.puntaje_prueba,
        porcentaje: puntajeMax && a.puntaje_prueba !== null ? redondear((a.puntaje_prueba / puntajeMax) * 100, 1) : null,
        diferenciaConPromedio: promedio !== null && a.puntaje_prueba !== null ? redondear(a.puntaje_prueba - promedio) : null,
        fechaFin: ms(a.fecha_fin),
      })),
    };
  });

  await auditar(null, psicologoId, 'CONSULTAR_RESULTADOS', 'Consulta de resultados y análisis');
  res.json({
    totales: {
      pendientes: porEstado.PENDIENTE || 0,
      enDesarrollo: porEstado.EN_DESARROLLO || 0,
      finalizadas: (porEstado.FINALIZADA || 0) + (porEstado.REVISADA || 0),
      revisadas: porEstado.REVISADA || 0,
    },
    instrumentos: resultado,
  });
}));

module.exports = router;
