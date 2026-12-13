const jwt = require('jsonwebtoken');
const { pool } = require('../db');
const { HttpError, asyncH } = require('../util');

const SECRET = process.env.JWT_SECRET;

function firmar(usuario, extra = {}, expiraEn = '8h') {
  return jwt.sign({ sub: String(usuario.id), rol: usuario.rol, ...extra }, SECRET, { expiresIn: expiraEn });
}

/**
 * Exige un token válido y que el usuario siga activo en la base de datos.
 * Si se indican roles, además exige que el usuario tenga uno de ellos.
 */
function autenticar(...roles) {
  return asyncH(async (req, _res, next) => {
    const [tipo, token] = (req.headers.authorization || '').split(' ');
    if (tipo !== 'Bearer' || !token) throw new HttpError(401, 'Debes iniciar sesión.');

    let payload;
    try {
      payload = jwt.verify(token, SECRET);
    } catch {
      throw new HttpError(401, 'Tu sesión venció. Vuelve a ingresar.');
    }

    const [rows] = await pool.query(
      'SELECT id, rol, nombre_usuario, nombre_completo, activo FROM usuarios WHERE id = ?',
      [Number(payload.sub)]
    );
    const u = rows[0];
    if (!u || !u.activo || u.rol !== payload.rol) throw new HttpError(401, 'Tu sesión ya no es válida.');
    if (roles.length && !roles.includes(u.rol)) throw new HttpError(403, 'No tienes permiso para esta acción.');

    req.usuario = u;
    req.token = payload;
    next();
  });
}

async function auditar(conn, usuarioId, accion, detalle, aplicacionId = null) {
  await (conn || pool).query(
    'INSERT INTO auditoria (usuario_id, accion, detalle, aplicacion_id, fecha) VALUES (?, ?, ?, ?, ?)',
    [usuarioId, accion, String(detalle).slice(0, 300), aplicacionId, new Date()]
  );
}

module.exports = { firmar, autenticar, auditar };
