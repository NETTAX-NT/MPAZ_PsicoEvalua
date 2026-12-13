const express = require('express');
const { pool } = require('../db');
const { asyncH, ms } = require('../util');
const { autenticar } = require('../middleware/auth');

const router = express.Router();

router.get('/', autenticar('PSICOLOGO'), asyncH(async (req, res) => {
  const [rows] = await pool.query(
    'SELECT id, accion, detalle, aplicacion_id, fecha FROM auditoria WHERE usuario_id = ? ORDER BY fecha DESC, id DESC LIMIT 200',
    [req.usuario.id]
  );
  res.json(rows.map((r) => ({ id: r.id, accion: r.accion, detalle: r.detalle, aplicacionId: r.aplicacion_id, fecha: ms(r.fecha) })));
}));

module.exports = router;
