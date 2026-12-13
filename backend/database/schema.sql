-- =====================================================================
--  MPAZ PsicoEvalúa - Esquema MySQL
--  Cómo usarlo en MySQL Workbench:
--    1) Conéctate a tu servidor MySQL (File > Open SQL Script...)
--    2) Abre este archivo y ejecútalo completo (rayo ⚡)
--    3) Luego abre y ejecuta seed.sql (datos de demostración)
-- =====================================================================

CREATE DATABASE IF NOT EXISTS mpaz_psicoevalua
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE mpaz_psicoevalua;

-- Todas las fechas se guardan en UTC.

CREATE TABLE IF NOT EXISTS usuarios (
  id               INT AUTO_INCREMENT PRIMARY KEY,
  rol              ENUM('PSICOLOGO','ALUMNO') NOT NULL,
  nombre_usuario   VARCHAR(50)  NOT NULL,
  password_hash    VARCHAR(100) NULL,              -- solo psicólogos (los alumnos ingresan con código)
  nombre_completo  VARCHAR(120) NOT NULL,
  email            VARCHAR(120) NULL,
  telefono         VARCHAR(30)  NULL,
  especialidad     VARCHAR(120) NULL,              -- perfil psicólogo
  curso            VARCHAR(60)  NULL,              -- perfil alumno
  fecha_nacimiento DATE         NULL,              -- perfil alumno
  activo           TINYINT(1)   NOT NULL DEFAULT 1,
  creado_en        DATETIME     NOT NULL,
  UNIQUE KEY uq_usuarios_nombre_usuario (nombre_usuario),
  KEY idx_usuarios_rol (rol)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS instrumentos (
  id                  INT AUTO_INCREMENT PRIMARY KEY,
  nombre              VARCHAR(150) NOT NULL,
  tipo                ENUM('CUESTIONARIO_EDUCATIVO','PRUEBA_SIMULADA') NOT NULL,
  descripcion         TEXT         NOT NULL,
  rango_edad          VARCHAR(40)  NOT NULL,
  instrucciones       TEXT         NOT NULL,
  tiempo_estimado_min INT          NOT NULL DEFAULT 10,
  escala              VARCHAR(500) NOT NULL,        -- "Nunca|A veces|Casi siempre|Siempre"
  permite_puntaje     TINYINT(1)   NOT NULL DEFAULT 1,
  estado              ENUM('DISPONIBLE','NO_DISPONIBLE','PENDIENTE_AUTORIZACION') NOT NULL DEFAULT 'DISPONIBLE',
  creado_por          INT          NOT NULL,
  creado_en           DATETIME     NOT NULL,
  actualizado_en      DATETIME     NOT NULL,
  KEY idx_instrumentos_creado_por (creado_por),
  CONSTRAINT fk_instrumentos_usuario FOREIGN KEY (creado_por) REFERENCES usuarios(id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS preguntas (
  id             INT AUTO_INCREMENT PRIMARY KEY,
  instrumento_id INT          NOT NULL,
  orden          INT          NOT NULL,
  texto          VARCHAR(500) NOT NULL,
  UNIQUE KEY uq_preguntas_orden (instrumento_id, orden),
  CONSTRAINT fk_preguntas_instrumento FOREIGN KEY (instrumento_id)
    REFERENCES instrumentos(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS aplicaciones (
  id               INT AUTO_INCREMENT PRIMARY KEY,
  instrumento_id   INT         NOT NULL,
  alumno_id        INT         NOT NULL,
  psicologo_id     INT         NOT NULL,
  codigo_acceso    CHAR(6)     NOT NULL,
  codigo_expira_en DATETIME    NOT NULL,
  codigo_usado     TINYINT(1)  NOT NULL DEFAULT 0,
  estado           ENUM('PENDIENTE','EN_DESARROLLO','FINALIZADA','REVISADA') NOT NULL DEFAULT 'PENDIENTE',
  fecha_creacion   DATETIME    NOT NULL,
  fecha_inicio     DATETIME    NULL,
  fecha_fin        DATETIME    NULL,
  puntaje_prueba   INT         NULL,
  observacion      TEXT        NULL,
  UNIQUE KEY uq_aplicaciones_alumno_codigo (alumno_id, codigo_acceso),
  KEY idx_aplicaciones_alumno (alumno_id),
  KEY idx_aplicaciones_instrumento (instrumento_id),
  KEY idx_aplicaciones_psicologo (psicologo_id),
  CONSTRAINT fk_aplicaciones_instrumento FOREIGN KEY (instrumento_id) REFERENCES instrumentos(id),
  CONSTRAINT fk_aplicaciones_alumno      FOREIGN KEY (alumno_id)      REFERENCES usuarios(id),
  CONSTRAINT fk_aplicaciones_psicologo   FOREIGN KEY (psicologo_id)   REFERENCES usuarios(id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS respuestas (
  id            INT AUTO_INCREMENT PRIMARY KEY,
  aplicacion_id INT NOT NULL,
  pregunta_id   INT NOT NULL,
  valor         INT NOT NULL,                       -- posición elegida en la escala (1, 2, 3...)
  UNIQUE KEY uq_respuestas (aplicacion_id, pregunta_id),
  KEY idx_respuestas_pregunta (pregunta_id),
  CONSTRAINT fk_respuestas_aplicacion FOREIGN KEY (aplicacion_id) REFERENCES aplicaciones(id) ON DELETE CASCADE,
  CONSTRAINT fk_respuestas_pregunta   FOREIGN KEY (pregunta_id)   REFERENCES preguntas(id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS auditoria (
  id            INT AUTO_INCREMENT PRIMARY KEY,
  usuario_id    INT          NOT NULL,
  accion        VARCHAR(60)  NOT NULL,
  detalle       VARCHAR(300) NOT NULL,
  aplicacion_id INT          NULL,
  fecha         DATETIME     NOT NULL,
  KEY idx_auditoria_usuario (usuario_id, fecha),
  CONSTRAINT fk_auditoria_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios(id)
) ENGINE=InnoDB;
