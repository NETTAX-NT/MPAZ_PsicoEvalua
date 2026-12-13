const express = require('express');
const { pool } = require('../db');
const { HttpError, asyncH, texto, fecha, entero } = require('../util');
const { autenticar, auditar } = require('../middleware/auth');
const { perfilJson } = require('./perfil');

const router = express.Router();
router.use(autenticar('PSICOLOGO'));

router.get('/', asyncH(async (_req, res) => {
  const [rows] = await pool.query("SELECT * FROM usuarios WHERE rol = 'ALUMNO' ORDER BY nombre_usuario");
  res.json(rows.map((u) => ({ ...perfilJson(u), activo: !!u.activo })));
}));

router.post('/', asyncH(async (req, res) => {
  const nombreUsuario = texto(req.body.nombreUsuario, 'usuario', { min: 3, max: 50 });
  if (!/^[A-Za-z0-9._-]+$/.test(nombreUsuario)) {
    throw new HttpError(400, 'El usuario solo puede tener letras, números, punto, guion y guion bajo.');
  }
  const nombreCompleto = texto(req.body.nombreCompleto, 'nombre completo', { max: 120 });
  const curso = texto(req.body.curso, 'curso', { max: 60 });
  const nacimiento = fecha(req.body.fechaNacimiento, 'fecha de nacimiento');

  try {
    const [r] = await pool.query(
      "INSERT INTO usuarios (rol, nombre_usuario, nombre_completo, curso, fecha_nacimiento, creado_en) VALUES ('ALUMNO', ?, ?, ?, ?, ?)",
      [nombreUsuario, nombreCompleto, curso, nacimiento, new Date()]
    );
    await auditar(null, req.usuario.id, 'CREAR_ALUMNO', `Alumno ${nombreUsuario} creado`);
    const [rows] = await pool.query('SELECT * FROM usuarios WHERE id = ?', [r.insertId]);
    res.status(201).json({ ...perfilJson(rows[0]), activo: true });
  } catch (e) {
    if (e.code === 'ER_DUP_ENTRY') throw new HttpError(409, 'Ya existe un usuario con ese nombre.');
    throw e;
  }
}));

router.put('/:id', asyncH(async (req, res) => {
  const id = entero(req.params.id, 'id', { min: 1 });
  const nombreCompleto = texto(req.body.nombreCompleto, 'nombre completo', { max: 120 });
  const curso = texto(req.body.curso, 'curso', { max: 60 });
  const nacimiento = fecha(req.body.fechaNacimiento, 'fecha de nacimiento');
  const activo = req.body.activo === false ? 0 : 1;

  const [r] = await pool.query(
    "UPDATE usuarios SET nombre_completo = ?, curso = ?, fecha_nacimiento = ?, activo = ? WHERE id = ? AND rol = 'ALUMNO'",
    [nombreCompleto, curso, nacimiento, activo, id]
  );
  if (r.affectedRows === 0) throw new HttpError(404, 'Alumno no encontrado.');
  await auditar(null, req.usuario.id, 'MODIFICAR_ALUMNO', `Alumno #${id} modificado`);
  const [rows] = await pool.query('SELECT * FROM usuarios WHERE id = ?', [id]);
  res.json({ ...perfilJson(rows[0]), activo: !!rows[0].activo });
}));

module.exports = router;
