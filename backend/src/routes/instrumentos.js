const express = require('express');
const { pool, tx } = require('../db');
const { HttpError, asyncH, ms, texto, entero, enumerado } = require('../util');
const { autenticar, auditar } = require('../middleware/auth');

const router = express.Router();
router.use(autenticar('PSICOLOGO'));

const TIPOS = ['CUESTIONARIO_EDUCATIVO', 'PRUEBA_SIMULADA'];
const ESTADOS = ['DISPONIBLE', 'NO_DISPONIBLE', 'PENDIENTE_AUTORIZACION'];

const opcionesDe = (escala) => (escala || '').split('|').filter((o) => o.trim() !== '');

function instrumentoJson(i, usuarioId, extra = {}) {
  return {
    id: i.id,
    nombre: i.nombre,
    tipo: i.tipo,
    descripcion: i.descripcion,
    rangoEdad: i.rango_edad,
    instrucciones: i.instrucciones,
    tiempoEstimadoMin: i.tiempo_estimado_min,
    opciones: opcionesDe(i.escala),
    permitePuntaje: !!i.permite_puntaje,
    estado: i.estado,
    creadoPor: i.creado_por,
    esPropio: i.creado_por === usuarioId,
    actualizadoEn: ms(i.actualizado_en),
    ...extra,
  };
}

function leerOpciones(valor) {
  if (!Array.isArray(valor)) throw new HttpError(400, 'Las opciones de respuesta deben ser una lista.');
  const opciones = valor.map((o) => String(o).trim()).filter((o) => o !== '');
  if (opciones.some((o) => o.includes('|') || o.length > 60)) {
    throw new HttpError(400, 'Cada opción debe tener hasta 60 caracteres y no puede contener "|".');
  }
  if (opciones.length > 10) throw new HttpError(400, 'Máximo 10 opciones de respuesta.');
  return opciones;
}

function leerCampos(b) {
  return {
    nombre: texto(b.nombre, 'nombre', { max: 150 }),
    tipo: enumerado(b.tipo, 'tipo', TIPOS),
    descripcion: texto(b.descripcion, 'descripción', { max: 2000 }),
    rangoEdad: texto(b.rangoEdad, 'rango de edad', { max: 40 }),
    instrucciones: texto(b.instrucciones, 'instrucciones', { max: 2000 }),
    tiempoEstimadoMin: entero(b.tiempoEstimadoMin, 'tiempo estimado', { min: 0, max: 240 }),
    opciones: leerOpciones(b.opciones),
    permitePuntaje: b.permitePuntaje !== false,
    estado: enumerado(b.estado, 'estado', ESTADOS),
  };
}

function validarDisponible(campos, nPreguntas) {
  if (campos.estado === 'DISPONIBLE') {
    if (campos.opciones.length < 2) throw new HttpError(400, 'Para dejarlo disponible necesita al menos 2 opciones de respuesta.');
    if (nPreguntas < 1) throw new HttpError(400, 'Para dejarlo disponible necesita al menos 1 pregunta.');
  }
}

async function cargarPropio(conn, id, usuarioId) {
  const [rows] = await conn.query('SELECT * FROM instrumentos WHERE id = ? FOR UPDATE', [id]);
  const i = rows[0];
  if (!i) throw new HttpError(404, 'Material no encontrado.');
  if (i.creado_por !== usuarioId) {
    throw new HttpError(403, 'Solo quien creó el material puede modificarlo. Puedes duplicarlo y editar tu copia.');
  }
  return i;
}

async function tieneAplicaciones(conn, id) {
  const [r] = await conn.query('SELECT COUNT(*) AS n FROM aplicaciones WHERE instrumento_id = ?', [id]);
  return r[0].n > 0;
}

// ---------- Listado ----------
router.get('/', asyncH(async (req, res) => {
  const [rows] = await pool.query(
    `SELECT i.*, u.nombre_completo AS autor,
            (SELECT COUNT(*) FROM preguntas p WHERE p.instrumento_id = i.id)    AS n_preguntas,
            (SELECT COUNT(*) FROM aplicaciones a WHERE a.instrumento_id = i.id) AS n_aplicaciones
       FROM instrumentos i
       JOIN usuarios u ON u.id = i.creado_por
      ORDER BY i.nombre`
  );
  res.json(rows.map((i) => instrumentoJson(i, req.usuario.id, {
    autor: i.autor, nPreguntas: i.n_preguntas, nAplicaciones: i.n_aplicaciones,
  })));
}));

// ---------- Detalle con preguntas ----------
router.get('/:id', asyncH(async (req, res) => {
  const id = entero(req.params.id, 'id', { min: 1 });
  const [rows] = await pool.query('SELECT * FROM instrumentos WHERE id = ?', [id]);
  if (!rows[0]) throw new HttpError(404, 'Material no encontrado.');
  const [preguntas] = await pool.query('SELECT id, orden, texto FROM preguntas WHERE instrumento_id = ? ORDER BY orden', [id]);
  const [ap] = await pool.query('SELECT COUNT(*) AS n FROM aplicaciones WHERE instrumento_id = ?', [id]);
  res.json(instrumentoJson(rows[0], req.usuario.id, {
    nAplicaciones: ap[0].n,
    preguntas: preguntas.map((p) => ({ id: p.id, orden: p.orden, texto: p.texto })),
  }));
}));

// ---------- Crear ----------
router.post('/', asyncH(async (req, res) => {
  const c = leerCampos(req.body);
  const textos = Array.isArray(req.body.preguntas)
    ? req.body.preguntas.map((t) => texto(t, 'pregunta', { max: 500 }))
    : [];
  validarDisponible(c, textos.length);

  const id = await tx(async (conn) => {
    const ahora = new Date();
    const [r] = await conn.query(
      `INSERT INTO instrumentos (nombre, tipo, descripcion, rango_edad, instrucciones, tiempo_estimado_min, escala,
                                 permite_puntaje, estado, creado_por, creado_en, actualizado_en)
       VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)`,
      [c.nombre, c.tipo, c.descripcion, c.rangoEdad, c.instrucciones, c.tiempoEstimadoMin, c.opciones.join('|'),
       c.permitePuntaje ? 1 : 0, c.estado, req.usuario.id, ahora, ahora]
    );
    for (let k = 0; k < textos.length; k++) {
      await conn.query('INSERT INTO preguntas (instrumento_id, orden, texto) VALUES (?, ?, ?)', [r.insertId, k + 1, textos[k]]);
    }
    await auditar(conn, req.usuario.id, 'CREAR_MATERIAL', `Material #${r.insertId} creado (${c.nombre})`);
    return r.insertId;
  });
  res.status(201).json({ id });
}));

// ---------- Modificar datos generales ----------
router.put('/:id', asyncH(async (req, res) => {
  const id = entero(req.params.id, 'id', { min: 1 });
  const c = leerCampos(req.body);

  await tx(async (conn) => {
    const actual = await cargarPropio(conn, id, req.usuario.id);
    const [np] = await conn.query('SELECT COUNT(*) AS n FROM preguntas WHERE instrumento_id = ?', [id]);
    validarDisponible(c, np[0].n);

    // Si ya fue aplicado, la escala y el puntaje no pueden cambiar (se alterarían resultados históricos)
    if (await tieneAplicaciones(conn, id)) {
      const mismaEscala = c.opciones.join('|') === actual.escala;
      if (!mismaEscala || c.permitePuntaje !== !!actual.permite_puntaje) {
        throw new HttpError(409, 'Este material ya fue aplicado: no se pueden cambiar sus opciones de respuesta ni el puntaje. Duplícalo para crear una versión nueva.');
      }
    }
    await conn.query(
      `UPDATE instrumentos SET nombre = ?, tipo = ?, descripcion = ?, rango_edad = ?, instrucciones = ?,
              tiempo_estimado_min = ?, escala = ?, permite_puntaje = ?, estado = ?, actualizado_en = ? WHERE id = ?`,
      [c.nombre, c.tipo, c.descripcion, c.rangoEdad, c.instrucciones, c.tiempoEstimadoMin, c.opciones.join('|'),
       c.permitePuntaje ? 1 : 0, c.estado, new Date(), id]
    );
    await auditar(conn, req.usuario.id, 'MODIFICAR_MATERIAL', `Material #${id} modificado (${c.nombre})`);
  });
  res.json({ ok: true });
}));

// ---------- Eliminar (solo si nunca se aplicó) ----------
router.delete('/:id', asyncH(async (req, res) => {
  const id = entero(req.params.id, 'id', { min: 1 });
  await tx(async (conn) => {
    const i = await cargarPropio(conn, id, req.usuario.id);
    if (await tieneAplicaciones(conn, id)) {
      throw new HttpError(409, 'Este material ya fue aplicado y no se puede eliminar. Márcalo como "No disponible".');
    }
    await conn.query('DELETE FROM instrumentos WHERE id = ?', [id]);
    await auditar(conn, req.usuario.id, 'ELIMINAR_MATERIAL', `Material #${id} eliminado (${i.nombre})`);
  });
  res.json({ ok: true });
}));

// ---------- Duplicar ----------
router.post('/:id/duplicar', asyncH(async (req, res) => {
  const id = entero(req.params.id, 'id', { min: 1 });
  const nuevoId = await tx(async (conn) => {
    const [rows] = await conn.query('SELECT * FROM instrumentos WHERE id = ?', [id]);
    const o = rows[0];
    if (!o) throw new HttpError(404, 'Material no encontrado.');
    const ahora = new Date();
    const [r] = await conn.query(
      `INSERT INTO instrumentos (nombre, tipo, descripcion, rango_edad, instrucciones, tiempo_estimado_min, escala,
                                 permite_puntaje, estado, creado_por, creado_en, actualizado_en)
       VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)`,
      [`${o.nombre} (copia)`.slice(0, 150), o.tipo, o.descripcion, o.rango_edad, o.instrucciones, o.tiempo_estimado_min,
       o.escala, o.permite_puntaje, o.estado === 'DISPONIBLE' ? 'NO_DISPONIBLE' : o.estado, req.usuario.id, ahora, ahora]
    );
    await conn.query(
      'INSERT INTO preguntas (instrumento_id, orden, texto) SELECT ?, orden, texto FROM preguntas WHERE instrumento_id = ?',
      [r.insertId, id]
    );
    await auditar(conn, req.usuario.id, 'CREAR_MATERIAL', `Material #${r.insertId} creado como copia de #${id}`);
    return r.insertId;
  });
  res.status(201).json({ id: nuevoId });
}));

// ---------- Preguntas ----------
router.post('/:id/preguntas', asyncH(async (req, res) => {
  const id = entero(req.params.id, 'id', { min: 1 });
  const t = texto(req.body.texto, 'pregunta', { max: 500 });
  const preguntaId = await tx(async (conn) => {
    await cargarPropio(conn, id, req.usuario.id);
    if (await tieneAplicaciones(conn, id)) {
      throw new HttpError(409, 'Este material ya fue aplicado: no se pueden agregar preguntas. Duplícalo para crear una versión nueva.');
    }
    const [m] = await conn.query('SELECT COALESCE(MAX(orden), 0) AS maxOrden FROM preguntas WHERE instrumento_id = ?', [id]);
    const [r] = await conn.query('INSERT INTO preguntas (instrumento_id, orden, texto) VALUES (?, ?, ?)', [id, m[0].maxOrden + 1, t]);
    await conn.query('UPDATE instrumentos SET actualizado_en = ? WHERE id = ?', [new Date(), id]);
    await auditar(conn, req.usuario.id, 'MODIFICAR_MATERIAL', `Pregunta agregada al material #${id}`);
    return r.insertId;
  });
  res.status(201).json({ id: preguntaId });
}));

router.put('/:id/preguntas/:preguntaId', asyncH(async (req, res) => {
  const id = entero(req.params.id, 'id', { min: 1 });
  const preguntaId = entero(req.params.preguntaId, 'preguntaId', { min: 1 });
  const t = texto(req.body.texto, 'pregunta', { max: 500 });
  await tx(async (conn) => {
    await cargarPropio(conn, id, req.usuario.id);
    const [r] = await conn.query('UPDATE preguntas SET texto = ? WHERE id = ? AND instrumento_id = ?', [t, preguntaId, id]);
    if (r.affectedRows === 0) throw new HttpError(404, 'Pregunta no encontrada.');
    await conn.query('UPDATE instrumentos SET actualizado_en = ? WHERE id = ?', [new Date(), id]);
    await auditar(conn, req.usuario.id, 'MODIFICAR_MATERIAL', `Pregunta #${preguntaId} editada en el material #${id}`);
  });
  res.json({ ok: true });
}));

router.delete('/:id/preguntas/:preguntaId', asyncH(async (req, res) => {
  const id = entero(req.params.id, 'id', { min: 1 });
  const preguntaId = entero(req.params.preguntaId, 'preguntaId', { min: 1 });
  await tx(async (conn) => {
    const i = await cargarPropio(conn, id, req.usuario.id);
    if (await tieneAplicaciones(conn, id)) {
      throw new HttpError(409, 'Este material ya fue aplicado: no se pueden eliminar preguntas. Duplícalo para crear una versión nueva.');
    }
    const [r] = await conn.query('DELETE FROM preguntas WHERE id = ? AND instrumento_id = ?', [preguntaId, id]);
    if (r.affectedRows === 0) throw new HttpError(404, 'Pregunta no encontrada.');

    // Reenumerar en orden ascendente (así nunca choca con la clave única)
    const [resto] = await conn.query('SELECT id FROM preguntas WHERE instrumento_id = ? ORDER BY orden', [id]);
    for (let k = 0; k < resto.length; k++) {
      await conn.query('UPDATE preguntas SET orden = ? WHERE id = ?', [k + 1, resto[k].id]);
    }
    if (resto.length === 0 && i.estado === 'DISPONIBLE') {
      await conn.query("UPDATE instrumentos SET estado = 'NO_DISPONIBLE' WHERE id = ?", [id]);
    }
    await conn.query('UPDATE instrumentos SET actualizado_en = ? WHERE id = ?', [new Date(), id]);
    await auditar(conn, req.usuario.id, 'MODIFICAR_MATERIAL', `Pregunta eliminada del material #${id}`);
  });
  res.json({ ok: true });
}));

module.exports = router;
module.exports.opcionesDe = opcionesDe;
