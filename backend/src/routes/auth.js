const express = require('express');
const bcrypt = require('bcryptjs');
const rateLimit = require('express-rate-limit');
const { pool } = require('../db');
const { HttpError, asyncH, ms, texto } = require('../util');
const { firmar, auditar } = require('../middleware/auth');

const router = express.Router();

const limitador = rateLimit({
  windowMs: 15 * 60 * 1000,
  limit: 20,
  standardHeaders: true,
  legacyHeaders: false,
  message: { error: 'Demasiados intentos. Espera unos minutos e inténtalo de nuevo.' },
});

// Hash falso para igualar tiempos de respuesta cuando el usuario no existe
const HASH_FALSO = bcrypt.hashSync('no-existe', 10);

// ---------- Psicólogo: usuario + contraseña ----------
router.post('/psicologo/login', limitador, asyncH(async (req, res) => {
  const usuario = texto(req.body.usuario, 'usuario', { max: 50 });
  const password = texto(req.body.password, 'contraseña', { max: 100 });

  const [rows] = await pool.query(
    "SELECT * FROM usuarios WHERE nombre_usuario = ? AND rol = 'PSICOLOGO' AND activo = 1",
    [usuario]
  );
  const u = rows[0];
  const ok = await bcrypt.compare(password, u ? u.password_hash : HASH_FALSO);
  if (!u || !ok) throw new HttpError(401, 'Usuario o contraseña incorrectos.');

  await auditar(null, u.id, 'INICIAR_SESION', 'Inicio de sesión del profesional');
  res.json({ token: firmar(u, {}, '8h'), usuario: { id: u.id, nombreUsuario: u.nombre_usuario, nombreCompleto: u.nombre_completo } });
}));

// ---------- Alumno: solo el código que le asignó el psicólogo ----------
const limitadorAlumno = rateLimit({
  windowMs: 15 * 60 * 1000,
  limit: 20,
  skipSuccessfulRequests: true, // solo cuentan los intentos fallidos
  message: { error: 'Demasiados intentos. Espera unos minutos e inténtalo de nuevo.' },
});
router.post('/alumno/ingresar', limitadorAlumno, asyncH(async (req, res) => {
  const codigo = texto(req.body.codigo, 'código', { max: 6 });
  const errorGenerico = new HttpError(401, 'Código inválido, vencido o ya utilizado.');
  if (!/^\d{6}$/.test(codigo)) throw errorGenerico;

  const [rows] = await pool.query(
    `SELECT a.id, a.estado, a.codigo_usado, a.codigo_expira_en, u.id AS alumno_id, u.rol, u.nombre_usuario, u.nombre_completo
       FROM aplicaciones a
       JOIN usuarios u ON u.id = a.alumno_id
      WHERE u.rol = 'ALUMNO' AND u.activo = 1 AND a.codigo_acceso = ?
        AND a.codigo_usado = 0 AND a.estado = 'PENDIENTE' AND a.codigo_expira_en > ?`,
    [codigo, new Date()]
  );
  const a = rows.length === 1 ? rows[0] : null; // si se repite, no se adivina a quién es
  const ahora = new Date();
  if (!a || a.codigo_usado || a.estado !== 'PENDIENTE' || ahora > new Date(a.codigo_expira_en)) throw errorGenerico;

  // Actualización atómica: evita que dos dispositivos usen el mismo código a la vez
  const [r] = await pool.query(
    "UPDATE aplicaciones SET codigo_usado = 1, estado = 'EN_DESARROLLO', fecha_inicio = ? WHERE id = ? AND codigo_usado = 0 AND estado = 'PENDIENTE'",
    [ahora, a.id]
  );
  if (r.affectedRows !== 1) throw errorGenerico;

  const alumno = { id: a.alumno_id, rol: a.rol };
  res.json({
    token: firmar(alumno, { aplicacionId: a.id }, '2h'),
    aplicacionId: a.id,
    alumno: { id: a.alumno_id, nombreUsuario: a.nombre_usuario, nombreCompleto: a.nombre_completo },
  });
}));

module.exports = router;
