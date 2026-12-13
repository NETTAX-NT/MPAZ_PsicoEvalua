-- =====================================================================
--  MPAZ PsicoEvalúa - Datos de demostración (ficticios)
--  Ejecutar DESPUÉS de schema.sql
--  Cuenta psicólogo demo:  psicologo / Psico2026!
--  Alumnos demo (ingresan con usuario + código): EST-001, EST-002, EST-003
-- =====================================================================
USE mpaz_psicoevalua;

INSERT INTO usuarios (rol, nombre_usuario, password_hash, nombre_completo, email, telefono, especialidad, creado_en) VALUES
('PSICOLOGO', 'psicologo', '$2a$10$CIf7F5GZanjNKOrV77kWbeXiFjcZmsqLFucBJpITba1uKhX9dfhR6',
 'Psicólogo PIE (Demo)', 'psicologo@demo.cl', '+56 9 0000 0000', 'Psicología educacional', UTC_TIMESTAMP());

INSERT INTO usuarios (rol, nombre_usuario, nombre_completo, curso, fecha_nacimiento, creado_en) VALUES
('ALUMNO', 'EST-001', 'Estudiante Uno (Demo)',   '4° Básico A', '2016-03-14', UTC_TIMESTAMP()),
('ALUMNO', 'EST-002', 'Estudiante Dos (Demo)',   '6° Básico B', '2014-07-02', UTC_TIMESTAMP()),
('ALUMNO', 'EST-003', 'Estudiante Tres (Demo)',  '8° Básico A', '2012-11-23', UTC_TIMESTAMP());

SET @psico = (SELECT id FROM usuarios WHERE nombre_usuario = 'psicologo');

INSERT INTO instrumentos (nombre, tipo, descripcion, rango_edad, instrucciones, tiempo_estimado_min, escala, permite_puntaje, estado, creado_por, creado_en, actualizado_en) VALUES
('Cuestionario de Hábitos de Estudio (Demo)', 'CUESTIONARIO_EDUCATIVO',
 'Cuestionario educativo de práctica creado para probar la aplicación.', '9 a 14 años',
 'Lee cada afirmación y elige la alternativa que mejor te describa. No hay respuestas correctas ni incorrectas.',
 10, 'Nunca|A veces|Casi siempre|Siempre', 1, 'DISPONIBLE', @psico, UTC_TIMESTAMP(), UTC_TIMESTAMP());
SET @habitos = LAST_INSERT_ID();

INSERT INTO preguntas (instrumento_id, orden, texto) VALUES
(@habitos, 1, 'Reviso mis cuadernos después de clases.'),
(@habitos, 2, 'Hago mis tareas antes de jugar o ver televisión.'),
(@habitos, 3, 'Me preparo con anticipación para las pruebas.'),
(@habitos, 4, 'Pido ayuda cuando no entiendo un contenido.'),
(@habitos, 5, 'Tengo un lugar tranquilo para estudiar en casa.');

INSERT INTO instrumentos (nombre, tipo, descripcion, rango_edad, instrucciones, tiempo_estimado_min, escala, permite_puntaje, estado, creado_por, creado_en, actualizado_en) VALUES
('Escala Simulada de Clima Escolar (Demo)', 'PRUEBA_SIMULADA',
 'Instrumento simulado con ítems ficticios, solo para demostrar el funcionamiento de una prueba con puntaje.', '10 a 14 años',
 'Indica qué tan de acuerdo estás con cada frase. Responde con sinceridad.',
 8, 'Nada de acuerdo|Poco de acuerdo|Bastante de acuerdo|Totalmente de acuerdo', 1, 'DISPONIBLE', @psico, UTC_TIMESTAMP(), UTC_TIMESTAMP());
SET @clima = LAST_INSERT_ID();

INSERT INTO preguntas (instrumento_id, orden, texto) VALUES
(@clima, 1, 'Me siento a gusto en mi sala de clases.'),
(@clima, 2, 'Mis compañeros me tratan con respeto.'),
(@clima, 3, 'Me gusta participar en las actividades del curso.'),
(@clima, 4, 'Siento que mis profesores me escuchan.'),
(@clima, 5, 'Vengo contento(a) al colegio.');

INSERT INTO instrumentos (nombre, tipo, descripcion, rango_edad, instrucciones, tiempo_estimado_min, escala, permite_puntaje, estado, creado_por, creado_en, actualizado_en) VALUES
('Prueba Estandarizada (Pendiente de autorización)', 'PRUEBA_SIMULADA',
 'Marcador de posición: solo podría incorporarse con autorización institucional y licencia.', 'No definido',
 'No disponible.', 0, '', 0, 'PENDIENTE_AUTORIZACION', @psico, UTC_TIMESTAMP(), UTC_TIMESTAMP());
