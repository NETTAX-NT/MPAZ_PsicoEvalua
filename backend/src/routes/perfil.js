const express = require('express');
const bcrypt = require('bcryptjs');
const { pool } = require('../db');
const { HttpError, asyncH, ms, texto, email } = require('../util');
const { autenticar, auditar } = require('../middleware/auth');

const router = express.Router();

function perfilJson(u) {
  return {
    id: u.id,
    rol: u.rol,
    nombreUsuario: u.nombre_usuario,
    nombreCompleto: u.nombre_completo,
    email: u.email,
    telefono: u.telefono,
    especialidad: u.especialidad,
    curso: u.curso,
    fechaNacimiento: u.fecha_nacimiento ? new Date(u.fecha_nacimiento).toISOString().slice(0, 10) : null,
    creadoEn: ms(u.creado_en),
  };
}

// Perfil propio (psicólogo o alumno)
router.get('/', autenticar(), asyncH(async (req, res) => {
  const [rows] = await pool.query('SELECT * FROM usuarios WHERE id = ?', [req.usuario.id]);
  res.json(perfilJson(rows[0]));
}));

// Solo el psicólogo edita su perfil (el alumno es administrado por el profesional)
router.put('/', autenticar('PSICOLOGO'), asyncH(async (req, res) => {
  const nombreCompleto = texto(req.body.nombreCompleto, 'nombre completo', { max: 120 });
  const mail = email(req.body.email);
  const telefono = texto(req.body.telefono, 'teléfono', { max: 30, opcional: true });
  const especialidad = texto(req.body.especialidad, 'especialidad', { max: 120, opcional: true });

  await pool.query(
    'UPDATE usuarios SET nombre_completo = ?, email = ?, telefono = ?, especialidad = ? WHERE id = ?',
    [nombreCompleto, mail, telefono, especialidad, req.usuario.id]
  );
  await auditar(null, req.usuario.id, 'ACTUALIZAR_PERFIL', 'Perfil profesional actualizado');
  const [rows] = await pool.query('SELECT * FROM usuarios WHERE id = ?', [req.usuario.id]);
  res.json(perfilJson(rows[0]));
}));

router.put('/password', autenticar('PSICOLOGO'), asyncH(async (req, res) => {
  const actual = texto(req.body.actual, 'contraseña actual', { max: 100 });
  const nueva = texto(req.body.nueva, 'contraseña nueva', { min: 8, max: 100 });
  if (!/[A-Za-z]/.test(nueva) || !/\d/.test(nueva)) {
    throw new HttpError(400, 'La contraseña nueva debe tener letras y números.');
  }
  const [rows] = await pool.query('SELECT password_hash FROM usuarios WHERE id = ?', [req.usuario.id]);
  if (!(await bcrypt.compare(actual, rows[0].password_hash))) {
    throw new HttpError(400, 'La contraseña actual no es correcta.');
  }
  await pool.query('UPDATE usuarios SET password_hash = ? WHERE id = ?', [await bcrypt.hash(nueva, 10), req.usuario.id]);
  await auditar(null, req.usuario.id, 'CAMBIAR_PASSWORD', 'Contraseña actualizada');
  res.json({ ok: true });
}));

module.exports = router;
module.exports.perfilJson = perfilJson;
