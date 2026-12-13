// Prueba de humo de extremo a extremo. Requiere la API corriendo y la base con seed.sql cargado.
//   API_URL=http://localhost:3000 node test/smoke.js
const BASE = process.env.API_URL || 'http://localhost:3000';
let fallos = 0;

async function http(metodo, ruta, { token, cuerpo } = {}) {
  const r = await fetch(BASE + ruta, {
    method: metodo,
    headers: { 'Content-Type': 'application/json', ...(token ? { Authorization: `Bearer ${token}` } : {}) },
    body: cuerpo ? JSON.stringify(cuerpo) : undefined,
  });
  let json = null;
  try { json = await r.json(); } catch { /* sin cuerpo */ }
  return { status: r.status, json };
}
function ok(cond, nombre, extra = '') {
  console.log(`${cond ? 'OK   ' : 'FALLA'} ${nombre}${!cond && extra ? '  -> ' + extra : ''}`);
  if (!cond) fallos++;
}

(async () => {
  // --- Navegación segura: rutas protegidas ---
  ok((await http('GET', '/api/instrumentos')).status === 401, 'sin token -> 401');
  ok((await http('GET', '/api/instrumentos', { token: 'basura' })).status === 401, 'token inválido -> 401');

  // --- Psicólogo ---
  ok((await http('POST', '/api/auth/psicologo/login', { cuerpo: { usuario: 'psicologo', password: 'mala' } })).status === 401, 'login incorrecto -> 401');
  const login = await http('POST', '/api/auth/psicologo/login', { cuerpo: { usuario: 'psicologo', password: 'Psico2026!' } });
  ok(login.status === 200 && login.json.token, 'login psicólogo');
  const P = login.json.token;

  const perfil = await http('GET', '/api/perfil', { token: P });
  ok(perfil.json.rol === 'PSICOLOGO' && perfil.json.especialidad, 'perfil psicólogo');
  const upd = await http('PUT', '/api/perfil', { token: P, cuerpo: { nombreCompleto: 'Psicólogo PIE (Demo)', email: 'nuevo@demo.cl', telefono: '123', especialidad: 'Psicología educacional' } });
  ok(upd.status === 200 && upd.json.email === 'nuevo@demo.cl', 'editar perfil psicólogo');
  ok((await http('PUT', '/api/perfil', { token: P, cuerpo: { nombreCompleto: 'X', email: 'no-es-correo' } })).status === 400, 'email inválido -> 400');

  // --- Materiales: crear / modificar ---
  const nuevo = await http('POST', '/api/instrumentos', { token: P, cuerpo: {
    nombre: 'Material de prueba', tipo: 'CUESTIONARIO_EDUCATIVO', descripcion: 'desc', rangoEdad: '8 a 12', instrucciones: 'inst',
    tiempoEstimadoMin: 5, opciones: ['No', 'Sí'], permitePuntaje: true, estado: 'DISPONIBLE', preguntas: ['P uno', 'P dos', 'P tres'] } });
  ok(nuevo.status === 201, 'crear material', JSON.stringify(nuevo.json));
  const mid = nuevo.json.id;
  ok((await http('POST', '/api/instrumentos', { token: P, cuerpo: { nombre: 'Sin preguntas', tipo: 'PRUEBA_SIMULADA', descripcion: 'd', rangoEdad: 'x', instrucciones: 'i', tiempoEstimadoMin: 1, opciones: ['a','b'], estado: 'DISPONIBLE' } })).status === 400, 'disponible sin preguntas -> 400');
  const mod = await http('PUT', `/api/instrumentos/${mid}`, { token: P, cuerpo: { nombre: 'Material editado', tipo: 'CUESTIONARIO_EDUCATIVO', descripcion: 'desc2', rangoEdad: '8 a 12', instrucciones: 'inst', tiempoEstimadoMin: 6, opciones: ['No', 'Sí'], permitePuntaje: true, estado: 'DISPONIBLE' } });
  ok(mod.status === 200, 'modificar material');
  const add = await http('POST', `/api/instrumentos/${mid}/preguntas`, { token: P, cuerpo: { texto: 'P cuatro' } });
  ok(add.status === 201, 'agregar pregunta');
  let det = await http('GET', `/api/instrumentos/${mid}`, { token: P });
  ok(det.json.preguntas.length === 4 && det.json.nombre === 'Material editado', 'detalle material');
  const p2 = det.json.preguntas[1].id;
  ok((await http('PUT', `/api/instrumentos/${mid}/preguntas/${p2}`, { token: P, cuerpo: { texto: 'P dos editada' } })).status === 200, 'editar pregunta');
  ok((await http('DELETE', `/api/instrumentos/${mid}/preguntas/${p2}`, { token: P })).status === 200, 'eliminar pregunta');
  det = await http('GET', `/api/instrumentos/${mid}`, { token: P });
  ok(det.json.preguntas.map((p) => p.orden).join() === '1,2,3', 'reenumeración de preguntas', det.json.preguntas.map((p) => p.orden).join());

  // --- Alumno (perfil) ---
  const nombreUsuario = 'TEST-' + Date.now().toString().slice(-6);
  const alta = await http('POST', '/api/alumnos', { token: P, cuerpo: { nombreUsuario, nombreCompleto: 'Alumno de Prueba', curso: '5° Básico A', fechaNacimiento: '2015-05-05' } });
  ok(alta.status === 201, 'crear alumno', JSON.stringify(alta.json));
  const alumnoId = alta.json.id;
  ok((await http('POST', '/api/alumnos', { token: P, cuerpo: { nombreUsuario, nombreCompleto: 'Dup', curso: 'x' } })).status === 409, 'alumno duplicado -> 409');

  // --- Asignar evaluación + código ---
  const asig = await http('POST', '/api/aplicaciones', { token: P, cuerpo: { instrumentoId: mid, alumnoId } });
  ok(asig.status === 201 && /^\d{6}$/.test(asig.json.codigo), 'asignar evaluación y generar código', JSON.stringify(asig.json));
  const { id: appId, codigo } = asig.json;
  ok((await http('POST', '/api/aplicaciones', { token: P, cuerpo: { instrumentoId: 3, alumnoId } })).status === 409, 'material no disponible -> 409');

  // --- Alumno ingresa con código ---
  ok((await http('POST', '/api/auth/alumno/ingresar', { cuerpo: { usuario: nombreUsuario, codigo: '000000' } })).status === 401, 'código incorrecto -> 401');
  const ing = await http('POST', '/api/auth/alumno/ingresar', { cuerpo: { usuario: nombreUsuario, codigo } });
  ok(ing.status === 200 && ing.json.aplicacionId === appId, 'alumno ingresa con su código');
  const A = ing.json.token;
  ok((await http('POST', '/api/auth/alumno/ingresar', { cuerpo: { usuario: nombreUsuario, codigo } })).status === 401, 'código de un solo uso');

  // --- Seguridad entre roles ---
  ok((await http('GET', '/api/instrumentos', { token: A })).status === 403, 'alumno NO accede a rutas de psicólogo -> 403');
  ok((await http('GET', '/api/resultados', { token: A })).status === 403, 'alumno NO ve resultados -> 403');
  ok((await http('GET', '/api/alumno/sesion', { token: P })).status === 403, 'psicólogo NO usa rutas de alumno -> 403');

  // --- Alumno: perfil, prueba, respuestas ---
  const ses = await http('GET', '/api/alumno/sesion', { token: A });
  ok(ses.status === 200 && ses.json.alumno.curso === '5° Básico A' && ses.json.aplicacion.nPreguntas === 3, 'perfil/sesión del alumno');
  const prueba = await http('GET', '/api/alumno/prueba', { token: A });
  ok(prueba.status === 200 && prueba.json.preguntas.length === 3 && prueba.json.opciones.length === 2, 'alumno carga la prueba');
  const qs = prueba.json.preguntas;
  ok((await http('POST', '/api/alumno/respuestas', { token: A, cuerpo: { respuestas: [{ preguntaId: qs[0].id, valor: 1 }] } })).status === 400, 'respuestas incompletas -> 400');
  ok((await http('POST', '/api/alumno/respuestas', { token: A, cuerpo: { respuestas: qs.map((q) => ({ preguntaId: q.id, valor: 9 })) } })).status === 400, 'valor fuera de escala -> 400');
  const env = await http('POST', '/api/alumno/respuestas', { token: A, cuerpo: { respuestas: qs.map((q, k) => ({ preguntaId: q.id, valor: k === 0 ? 1 : 2 })) } });
  ok(env.status === 200 && Object.keys(env.json).join() === 'ok', 'alumno registra respuestas (sin devolver resultados)');
  ok((await http('POST', '/api/alumno/respuestas', { token: A, cuerpo: { respuestas: qs.map((q) => ({ preguntaId: q.id, valor: 1 })) } })).status === 409, 'no se puede responder dos veces -> 409');

  // --- Psicólogo ve y analiza resultados ---
  const d = await http('GET', `/api/aplicaciones/${appId}`, { token: P });
  ok(d.status === 200 && d.json.estado === 'FINALIZADA' && d.json.respuestas.length === 3 && d.json.puntajePrueba === 5, 'psicólogo ve detalle y puntaje (1+2+2=5)', JSON.stringify(d.json));
  const res = await http('GET', '/api/resultados', { token: P });
  const grupo = res.json.instrumentos.find((i) => i.instrumentoId === mid);
  ok(res.status === 200 && grupo && grupo.finalizadas === 1 && grupo.puntajeMax === 6 && grupo.promedio === 5, 'análisis de resultados por material', JSON.stringify(grupo && { f: grupo.finalizadas, m: grupo.puntajeMax, p: grupo.promedio }));
  ok(grupo.preguntas[0].distribucion.join() === '1,0' && grupo.preguntas[1].distribucion.join() === '0,1', 'distribución de respuestas por pregunta');
  ok(grupo.alumnos[0].porcentaje === 83.3, 'porcentaje del alumno', String(grupo.alumnos[0].porcentaje));
  const obs = await http('PUT', `/api/aplicaciones/${appId}/observacion`, { token: P, cuerpo: { observacion: 'Observación de prueba' } });
  ok(obs.status === 200, 'guardar observación');
  ok((await http('GET', `/api/aplicaciones/${appId}`, { token: P })).json.estado === 'REVISADA', 'estado REVISADA');

  // --- Material ya aplicado: protegido ---
  ok((await http('DELETE', `/api/instrumentos/${mid}`, { token: P })).status === 409, 'material aplicado no se elimina -> 409');
  ok((await http('POST', `/api/instrumentos/${mid}/preguntas`, { token: P, cuerpo: { texto: 'x' } })).status === 409, 'material aplicado no admite preguntas nuevas -> 409');
  const camb = await http('PUT', `/api/instrumentos/${mid}`, { token: P, cuerpo: { nombre: 'Material editado', tipo: 'CUESTIONARIO_EDUCATIVO', descripcion: 'desc2', rangoEdad: '8 a 12', instrucciones: 'inst', tiempoEstimadoMin: 6, opciones: ['No', 'Sí', 'Tal vez'], permitePuntaje: true, estado: 'DISPONIBLE' } });
  ok(camb.status === 409, 'material aplicado no cambia su escala -> 409');

  // --- Regenerar código ---
  const asig2 = await http('POST', '/api/aplicaciones', { token: P, cuerpo: { instrumentoId: mid, alumnoId } });
  const reg = await http('POST', `/api/aplicaciones/${asig2.json.id}/codigo`, { token: P });
  ok(reg.status === 200 && /^\d{6}$/.test(reg.json.codigo), 'regenerar código');
  ok((await http('POST', `/api/aplicaciones/${appId}/codigo`, { token: P })).status === 409, 'no regenera código de una aplicación finalizada -> 409');

  // --- Duplicar material, eliminar uno sin uso ---
  const dup = await http('POST', `/api/instrumentos/${mid}/duplicar`, { token: P });
  ok(dup.status === 201, 'duplicar material');
  ok((await http('DELETE', `/api/instrumentos/${dup.json.id}`, { token: P })).status === 200, 'eliminar material sin aplicaciones');

  // --- Auditoría y contraseña ---
  const aud = await http('GET', '/api/auditoria', { token: P });
  ok(aud.status === 200 && aud.json.length > 5, 'auditoría registrada');
  ok((await http('PUT', '/api/perfil/password', { token: P, cuerpo: { actual: 'incorrecta', nueva: 'Nueva1234' } })).status === 400, 'cambio de contraseña con actual incorrecta -> 400');

  // --- Alumno desactivado pierde acceso ---
  await http('PUT', `/api/alumnos/${alumnoId}`, { token: P, cuerpo: { nombreCompleto: 'Alumno de Prueba', curso: '5° Básico A', activo: false } });
  ok((await http('GET', '/api/alumno/sesion', { token: A })).status === 401, 'alumno desactivado -> token deja de valer (401)');

  console.log(fallos === 0 ? '\nTODO OK' : `\n${fallos} PRUEBA(S) FALLARON`);
  process.exit(fallos === 0 ? 0 : 1);
})().catch((e) => { console.error(e); process.exit(1); });
