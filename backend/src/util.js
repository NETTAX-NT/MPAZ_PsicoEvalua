const crypto = require('crypto');

class HttpError extends Error {
  constructor(status, message) {
    super(message);
    this.status = status;
  }
}

const asyncH = (fn) => (req, res, next) => Promise.resolve(fn(req, res, next)).catch(next);

/** Date | string | null -> milisegundos (o null) */
const ms = (d) => (d ? new Date(d).getTime() : null);

function generarCodigo() {
  return String(crypto.randomInt(0, 1_000_000)).padStart(6, '0');
}

function texto(valor, campo, { min = 1, max = 255, opcional = false } = {}) {
  if (valor === undefined || valor === null || String(valor).trim() === '') {
    if (opcional) return null;
    throw new HttpError(400, `El campo "${campo}" es obligatorio.`);
  }
  const t = String(valor).trim();
  if (t.length < min || t.length > max) {
    throw new HttpError(400, `El campo "${campo}" debe tener entre ${min} y ${max} caracteres.`);
  }
  return t;
}

function entero(valor, campo, { min = 0, max = 1_000_000 } = {}) {
  const n = Number(valor);
  if (!Number.isInteger(n) || n < min || n > max) {
    throw new HttpError(400, `El campo "${campo}" debe ser un número entero entre ${min} y ${max}.`);
  }
  return n;
}

function enumerado(valor, campo, permitidos) {
  if (!permitidos.includes(valor)) {
    throw new HttpError(400, `El campo "${campo}" debe ser uno de: ${permitidos.join(', ')}.`);
  }
  return valor;
}

function email(valor) {
  const t = texto(valor, 'email', { max: 120, opcional: true });
  if (t && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(t)) throw new HttpError(400, 'El correo electrónico no es válido.');
  return t;
}

function fecha(valor, campo) {
  const t = texto(valor, campo, { max: 10, opcional: true });
  if (t && !/^\d{4}-\d{2}-\d{2}$/.test(t)) throw new HttpError(400, `"${campo}" debe tener formato AAAA-MM-DD.`);
  return t;
}

module.exports = { HttpError, asyncH, ms, generarCodigo, texto, entero, enumerado, email, fecha };
