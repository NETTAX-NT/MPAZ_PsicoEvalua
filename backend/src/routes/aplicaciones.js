const express = require('express');
const { pool, tx } = require('../db');
const { HttpError, asyncH, ms, entero, texto, generarCodigo } = require('../util');
const { autenticar, auditar } = require('../middleware/auth');
const { opcionesDe } = require('./instrumentos');

const router = express.Router();
router.use(autenticar('PSICOLOGO'));

const VIGENCIA_MIN = Number(process.env.CODIGO_VIGENCIA_MIN || 30);

/** Código que ningún otro alumno tenga vigente. */
async function codigoLibre(conn) {
  for (let intento = 0; intento < 20; intento++) {
    const codigo = generarCodigo();
    const [rows] = await conn.query(
      "SELECT id FROM aplicaciones WHERE codigo_acceso = ? AND codigo_usado = 0 AND estado = 'PENDIENTE' AND codigo_expira_en > ?",
      [codigo, new Date()]
    );
    if (rows.length === 0) return codigo;
  }
  throw new HttpError(500, 'No se pudo generar un código único. Inténtalo de nuevo.');
}

/** Inserta con un código nuevo; reintenta si el código ya existe para ese alumno. */
async function insertarConCodigo(conn, base) {
  for (let intento = 0; intento < 10; intento++) {
    const codigo = await codigoLibre(conn);
    try {
      const [r] = await conn.query(
        `INSERT INTO aplicaciones (instrumento_id, alumno_id, psicologo_id, codigo_acceso, codigo_expira_en, fecha_creacion)
         VALUES (?, ?, ?, ?, ?, ?)`,
        [base.instrumentoId, base.alumnoId, base.psicologoId, codigo, base.expira, base.ahora]
      );
      return { id: r.insertId, codigo };
    } catch (e) {
      if (e.code !== 'ER_DUP_ENTRY') throw e;
    }
  }
  throw new HttpError(500, 'No se pudo generar un código único. Inténtalo de nuevo.');
}

// ---------- Listado (solo las aplicaciones del psicólogo) ----------
router.get('/', asyncH(async (req, res) => {
  const [rows] = await pool.query(
    `SELECT a.id, a.estado, a.fecha_creacion, a.fecha_fin, i.nombre AS instrumento_nombre,
            u.nombre_usuario, u.nombre_completo, u.curso
       FROM aplicaciones a
       JOIN instrumentos i ON i.id = a.instrumento_id
       JOIN usuarios u ON u.id = a.alumno_id
      WHERE a.psicologo_id = ?
      ORDER BY a.fecha_creacion DESC`,
    [req.usuario.id]
  );
  res.json(rows.map((r) => ({
    id: r.id,
    estado: r.estado,
    fechaCreacion: ms(r.fecha_creacion),
    fechaFin: ms(r.fecha_fin),
    instrumentoNombre: r.instrumento_nombre,
    alumnoUsuario: r.nombre_usuario,
    alumnoNombre: r.nombre_completo,
    curso: r.curso,
  })));
}));

// ---------- Asignar evaluación a un alumno y generar código ----------
router.post('/', asyncH(async (req, res) => {
  const instrumentoId = entero(req.body.instrumentoId, 'instrumentoId', { min: 1 });
  const alumnoId = entero(req.body.alumnoId, 'alumnoId', { min: 1 });

  const out = await tx(async (conn) => {
    const [ins] = await conn.query('SELECT * FROM instrumentos WHERE id = ?', [instrumentoId]);
    if (!ins[0]) throw new HttpError(404, 'Material no encontrado.');
    if (ins[0].estado !== 'DISPONIBLE') throw new HttpError(409, 'El material no está disponible para aplicar.');
    const [np] = await conn.query('SELECT COUNT(*) AS n FROM preguntas WHERE instrumento_id = ?', [instrumentoId]);
    if (np[0].n === 0) throw new HttpError(409, 'El material no tiene preguntas.');

    const [al] = await conn.query("SELECT id FROM usuarios WHERE id = ? AND rol = 'ALUMNO' AND activo = 1", [alumnoId]);
    if (!al[0]) throw new HttpError(404, 'Alumno no encontrado o inactivo.');

    const ahora = new Date();
    const expira = new Date(ahora.getTime() + VIGENCIA_MIN * 60_000);
    const { id, codigo } = await insertarConCodigo(conn, {
      instrumentoId, alumnoId, psicologoId: req.usuario.id, expira, ahora,
    });
    await auditar(conn, req.usuario.id, 'CREAR_APLICACION', `Aplicación #${id} creada (${ins[0].nombre})`, id);
    return { id, codigo, expiraEn: expira.getTime() };
  });
  res.status(201).json(out);
}));

// ---------- Detalle (respuestas visibles solo cuando ya finalizó) ----------
router.get('/:id', asyncH(async (req, res) => {
  const id = entero(req.params.id, 'id', { min: 1 });
  const registrar = req.query.registrar !== 'false';

  const [rows] = await pool.query(
    `SELECT a.*, i.nombre AS instrumento_nombre, i.escala, i.permite_puntaje,
            u.nombre_usuario, u.nombre_completo, u.curso
       FROM aplicaciones a
       JOIN instrumentos i ON i.id = a.instrumento_id
       JOIN usuarios u ON u.id = a.alumno_id
      WHERE a.id = ? AND a.psicologo_id = ?`,
    [id, req.usuario.id]
  );
  const a = rows[0];
  if (!a) throw new HttpError(404, 'Aplicación no encontrada.');

  const finalizada = a.estado === 'FINALIZADA' || a.estado === 'REVISADA';
  let respuestas = [];
  if (finalizada) {
    const [rs] = await pool.query(
      `SELECT p.orden, p.texto, r.valor
         FROM respuestas r JOIN preguntas p ON p.id = r.pregunta_id
        WHERE r.aplicacion_id = ? ORDER BY p.orden`,
      [id]
    );
    respuestas = rs;
  }
  if (registrar) {
    await auditar(null, req.usuario.id, 'CONSULTAR_APLICACION', `Consulta de la aplicación #${id}`, id);
  }

  res.json({
    id: a.id,
    estado: a.estado,
    instrumentoNombre: a.instrumento_nombre,
    opciones: opcionesDe(a.escala),
    alumnoUsuario: a.nombre_usuario,
    alumnoNombre: a.nombre_completo,
    curso: a.curso,
    codigoAcceso: a.estado === 'PENDIENTE' ? a.codigo_acceso : null,
    codigoExpiraEn: ms(a.codigo_expira_en),
    fechaCreacion: ms(a.fecha_creacion),
    fechaInicio: ms(a.fecha_inicio),
    fechaFin: ms(a.fecha_fin),
    puntajePrueba: a.puntaje_prueba,
    observacion: a.observacion,
    respuestas: respuestas.map((r) => ({ orden: r.orden, texto: r.texto, valor: r.valor })),
  });
}));

// ---------- Observación profesional ----------
router.put('/:id/observacion', asyncH(async (req, res) => {
  const id = entero(req.params.id, 'id', { min: 1 });
  const obs = texto(req.body.observacion, 'observación', { max: 4000, opcional: true });

  await tx(async (conn) => {
    const [rows] = await conn.query('SELECT estado FROM aplicaciones WHERE id = ? AND psicologo_id = ? FOR UPDATE', [id, req.usuario.id]);
    if (!rows[0]) throw new HttpError(404, 'Aplicación no encontrada.');
    const finalizada = rows[0].estado === 'FINALIZADA' || rows[0].estado === 'REVISADA';
    if (!finalizada) throw new HttpError(409, 'Solo puedes registrar observaciones cuando el alumno ya finalizó.');
    await conn.query("UPDATE aplicaciones SET observacion = ?, estado = 'REVISADA' WHERE id = ?", [obs, id]);
    await auditar(conn, req.usuario.id, 'GUARDAR_OBSERVACION', `Observación guardada en la aplicación #${id}`, id);
  });
  res.json({ ok: true });
}));

// ---------- Regenerar código (si venció o el alumno no pudo terminar) ----------
router.post('/:id/codigo', asyncH(async (req, res) => {
  const id = entero(req.params.id, 'id', { min: 1 });

  const out = await tx(async (conn) => {
    const [rows] = await conn.query('SELECT * FROM aplicaciones WHERE id = ? AND psicologo_id = ? FOR UPDATE', [id, req.usuario.id]);
    const a = rows[0];
    if (!a) throw new HttpError(404, 'Aplicación no encontrada.');
    if (a.estado !== 'PENDIENTE' && a.estado !== 'EN_DESARROLLO') {
      throw new HttpError(409, 'La aplicación ya fue finalizada: no necesita un código nuevo.');
    }
    const expira = new Date(Date.now() + VIGENCIA_MIN * 60_000);
    for (let intento = 0; intento < 10; intento++) {
      const codigo = await codigoLibre(conn);
      try {
        await conn.query(
          `UPDATE aplicaciones SET codigo_acceso = ?, codigo_expira_en = ?, codigo_usado = 0, estado = 'PENDIENTE', fecha_inicio = NULL
            WHERE id = ?`,
          [codigo, expira, id]
        );
        await auditar(conn, req.usuario.id, 'REGENERAR_CODIGO', `Nuevo código para la aplicación #${id}`, id);
        return { id, codigo, expiraEn: expira.getTime() };
      } catch (e) {
        if (e.code !== 'ER_DUP_ENTRY') throw e;
      }
    }
    throw new HttpError(500, 'No se pudo generar un código único. Inténtalo de nuevo.');
  });
  res.json(out);
}));

module.exports = router;
