-- =====================================================================
--  Sistema de Registro de Prácticas Profesionales
--  Esquema relacional (MySQL 8.4) - Base de datos principal
-- ---------------------------------------------------------------------
--  Este script NO crea la base de datos: se ejecuta sobre la base ya
--  seleccionada. En Docker la crea el contenedor (variable MYSQL_DATABASE).
--  Uso manual:  mysql -u root -p practicas_db < 01_esquema.sql
--
--  ATENCIÓN: borra y vuelve a crear las tablas. Solo para desarrollo.
--
--  Decisiones de diseño:
--   * Herencia JOINED: PERSONA es la tabla base y ESTUDIANTE, PROFESOR y
--     JEFE_DIRECTO guardan solo sus datos propios (misma PK que persona).
--     Cada subtabla se une a persona por (id, tipo_persona), así una fila
--     de "profesor" solo puede ser una persona de tipo PROFESOR, y una FK
--     a "profesor" solo puede apuntar a un profesor real.
--   * Columnas de valores fijos (tipo_persona, rol, estado) con
--     intercalación utf8mb4_bin: distinguen mayúsculas, así 'en_curso'
--     no pasa el CHECK y no rompe el @Enumerated(STRING) de JPA.
--   * Columnas de auditoría (creado_en/por, modificado_en/por) en todas
--     las tablas principales, alimentadas por Spring Data JPA Auditing.
--   * Columna "version" para bloqueo optimista (@Version): evita que dos
--     profesores se pisen los cambios sobre la misma práctica.
--   * Historial de cambios de PRÁCTICA con Hibernate Envers
--     (tablas revision_auditoria y practica_aud).
--   * Integridad en la propia BD: UNIQUE, CHECK y FK compuestas, además
--     de las validaciones que hará la aplicación (Bean Validation).
-- =====================================================================

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS practica_aud;
DROP TABLE IF EXISTS revision_auditoria;
DROP TABLE IF EXISTS practica;
DROP TABLE IF EXISTS usuario;
DROP TABLE IF EXISTS jefe_directo;
DROP TABLE IF EXISTS profesor;
DROP TABLE IF EXISTS estudiante;
DROP TABLE IF EXISTS persona;
DROP TABLE IF EXISTS empresa;
DROP TABLE IF EXISTS carrera;

SET FOREIGN_KEY_CHECKS = 1;

-- ---------------------------------------------------------------------
-- CARRERA: especialidades técnico-profesionales del colegio
-- ---------------------------------------------------------------------
CREATE TABLE carrera (
    id              BIGINT        NOT NULL AUTO_INCREMENT,
    codigo          VARCHAR(20)   NOT NULL,
    nombre          VARCHAR(120)  NOT NULL,
    activa          BOOLEAN       NOT NULL DEFAULT TRUE,
    -- auditoría
    creado_en       DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    creado_por      VARCHAR(100)  NULL,
    modificado_en   DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    modificado_por  VARCHAR(100)  NULL,
    version         BIGINT        NOT NULL DEFAULT 0,
    CONSTRAINT pk_carrera        PRIMARY KEY (id),
    CONSTRAINT uk_carrera_codigo UNIQUE (codigo),
    CONSTRAINT uk_carrera_nombre UNIQUE (nombre)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------
-- EMPRESA: lugar donde se realiza la práctica
-- ---------------------------------------------------------------------
CREATE TABLE empresa (
    id              BIGINT        NOT NULL AUTO_INCREMENT,
    rut             VARCHAR(12)   NOT NULL,           -- formato 76123456-0
    razon_social    VARCHAR(150)  NOT NULL,
    rubro           VARCHAR(100)  NULL,
    direccion       VARCHAR(200)  NOT NULL,
    comuna          VARCHAR(80)   NOT NULL,
    telefono        VARCHAR(20)   NOT NULL,
    email           VARCHAR(120)  NULL,
    sitio_web       VARCHAR(200)  NULL,
    -- auditoría
    creado_en       DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    creado_por      VARCHAR(100)  NULL,
    modificado_en   DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    modificado_por  VARCHAR(100)  NULL,
    version         BIGINT        NOT NULL DEFAULT 0,
    CONSTRAINT pk_empresa          PRIMARY KEY (id),
    CONSTRAINT uk_empresa_rut      UNIQUE (rut),
    -- 'c' = distingue mayúsculas: el dígito verificador K se guarda en mayúscula
    CONSTRAINT ck_empresa_rut      CHECK (REGEXP_LIKE(rut, '^[0-9]{7,8}-[0-9K]$', 'c')),
    -- Teléfono: de 8 a 16 dígitos, con + inicial opcional y un espacio entre dígitos
    CONSTRAINT ck_empresa_telefono CHECK (telefono REGEXP '^\\+?([0-9] ?){8,16}$'),
    CONSTRAINT ck_empresa_email    CHECK (email IS NULL OR email LIKE '%_@_%._%'),
    -- Solo http(s): impide enlaces javascript: que ejecutarían código al hacer clic (XSS)
    CONSTRAINT ck_empresa_sitio_web CHECK (sitio_web IS NULL OR sitio_web REGEXP '^https?://[^[:space:]]+$')
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

CREATE INDEX idx_empresa_razon_social ON empresa (razon_social);

-- ---------------------------------------------------------------------
-- PERSONA: tabla base de la herencia (JOINED)
--   tipo_persona es el discriminador: ESTUDIANTE | PROFESOR | JEFE_DIRECTO
-- ---------------------------------------------------------------------
CREATE TABLE persona (
    id                BIGINT        NOT NULL AUTO_INCREMENT,
    tipo_persona      VARCHAR(20)   COLLATE utf8mb4_bin NOT NULL,
    rut               VARCHAR(12)   NULL,               -- obligatorio salvo jefe directo
    nombres           VARCHAR(80)   NOT NULL,
    apellido_paterno  VARCHAR(60)   NOT NULL,
    apellido_materno  VARCHAR(60)   NULL,
    email             VARCHAR(120)  NOT NULL,
    telefono          VARCHAR(20)   NULL,
    -- auditoría
    creado_en         DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    creado_por        VARCHAR(100)  NULL,
    modificado_en     DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    modificado_por    VARCHAR(100)  NULL,
    version           BIGINT        NOT NULL DEFAULT 0,
    CONSTRAINT pk_persona            PRIMARY KEY (id),
    CONSTRAINT uk_persona_rut        UNIQUE (rut),
    CONSTRAINT uk_persona_email      UNIQUE (email),
    -- Destino de las FK compuestas de las subtablas y de USUARIO:
    -- permiten comprobar que el tipo de persona es el correcto
    CONSTRAINT uk_persona_id_tipo    UNIQUE (id, tipo_persona),
    CONSTRAINT ck_persona_tipo       CHECK (tipo_persona IN ('ESTUDIANTE', 'PROFESOR', 'JEFE_DIRECTO')),
    CONSTRAINT ck_persona_rut_oblig  CHECK (tipo_persona = 'JEFE_DIRECTO' OR rut IS NOT NULL),
    CONSTRAINT ck_persona_rut        CHECK (rut IS NULL OR REGEXP_LIKE(rut, '^[0-9]{7,8}-[0-9K]$', 'c')),
    CONSTRAINT ck_persona_email      CHECK (email LIKE '%_@_%._%'),
    CONSTRAINT ck_persona_telefono   CHECK (telefono IS NULL OR telefono REGEXP '^\\+?([0-9] ?){8,16}$')
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

CREATE INDEX idx_persona_apellidos ON persona (apellido_paterno, apellido_materno);

-- ---------------------------------------------------------------------
-- SUBCLASES DE PERSONA
--   Cada una repite tipo_persona con un valor fijo (DEFAULT + CHECK) y se
--   une a persona por la FK compuesta (id, tipo_persona). JPA no mapea esta
--   columna: Hibernate no la envía en el INSERT y se usa el DEFAULT.
--   Sin ON DELETE CASCADE: MySQL no permite acciones en FK sobre columnas
--   con CHECK, y Hibernate ya borra primero la subtabla y luego persona.
-- ---------------------------------------------------------------------

-- ESTUDIANTE
CREATE TABLE estudiante (
    id                BIGINT        NOT NULL,           -- = persona.id
    tipo_persona      VARCHAR(20)   COLLATE utf8mb4_bin NOT NULL DEFAULT 'ESTUDIANTE',
    carrera_id        BIGINT        NOT NULL,
    fecha_nacimiento  DATE          NULL,
    direccion         VARCHAR(200)  NULL,
    anio_egreso       INT           NULL,               -- egreso de enseñanza media
    CONSTRAINT pk_estudiante          PRIMARY KEY (id),
    CONSTRAINT ck_estudiante_tipo     CHECK (tipo_persona = 'ESTUDIANTE'),
    CONSTRAINT fk_estudiante_persona  FOREIGN KEY (id, tipo_persona) REFERENCES persona (id, tipo_persona),
    CONSTRAINT fk_estudiante_carrera  FOREIGN KEY (carrera_id) REFERENCES carrera (id),
    CONSTRAINT ck_estudiante_anio     CHECK (anio_egreso IS NULL OR anio_egreso BETWEEN 2000 AND 2100)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

-- PROFESOR: profesor supervisor de prácticas
CREATE TABLE profesor (
    id            BIGINT        NOT NULL,               -- = persona.id
    tipo_persona  VARCHAR(20)   COLLATE utf8mb4_bin NOT NULL DEFAULT 'PROFESOR',
    especialidad  VARCHAR(120)  NULL,
    departamento  VARCHAR(120)  NULL,
    CONSTRAINT pk_profesor          PRIMARY KEY (id),
    CONSTRAINT ck_profesor_tipo     CHECK (tipo_persona = 'PROFESOR'),
    CONSTRAINT fk_profesor_persona  FOREIGN KEY (id, tipo_persona) REFERENCES persona (id, tipo_persona)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

-- JEFE_DIRECTO: supervisor dentro de la empresa
CREATE TABLE jefe_directo (
    id            BIGINT        NOT NULL,               -- = persona.id
    tipo_persona  VARCHAR(20)   COLLATE utf8mb4_bin NOT NULL DEFAULT 'JEFE_DIRECTO',
    empresa_id    BIGINT        NOT NULL,
    cargo         VARCHAR(100)  NOT NULL,
    CONSTRAINT pk_jefe_directo          PRIMARY KEY (id),
    -- Destino de la FK compuesta de PRACTICA (jefe + empresa deben coincidir)
    CONSTRAINT uk_jefe_directo_empresa  UNIQUE (id, empresa_id),
    CONSTRAINT ck_jefe_directo_tipo     CHECK (tipo_persona = 'JEFE_DIRECTO'),
    CONSTRAINT fk_jefe_directo_persona  FOREIGN KEY (id, tipo_persona) REFERENCES persona (id, tipo_persona),
    CONSTRAINT fk_jefe_directo_empresa  FOREIGN KEY (empresa_id) REFERENCES empresa (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------
-- USUARIO: credenciales de acceso y perfil (rol) de cada persona
--   La FK compuesta (persona_id, rol) -> persona(id, tipo_persona) asegura
--   que un usuario ESTUDIANTE sea realmente un estudiante, etc.
--   Los jefes directos no tienen usuario.
-- ---------------------------------------------------------------------
CREATE TABLE usuario (
    id              BIGINT        NOT NULL AUTO_INCREMENT,
    username        VARCHAR(50)   NOT NULL,
    password_hash   VARCHAR(255)  NOT NULL,             -- hash (BCrypt/Argon2), nunca la clave en texto plano
    rol             VARCHAR(20)   COLLATE utf8mb4_bin NOT NULL,
    activo          BOOLEAN       NOT NULL DEFAULT TRUE,
    persona_id      BIGINT        NOT NULL,
    ultimo_acceso   DATETIME(6)   NULL,
    -- auditoría
    creado_en       DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    creado_por      VARCHAR(100)  NULL,
    modificado_en   DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    modificado_por  VARCHAR(100)  NULL,
    version         BIGINT        NOT NULL DEFAULT 0,
    CONSTRAINT pk_usuario           PRIMARY KEY (id),
    CONSTRAINT uk_usuario_username  UNIQUE (username),
    CONSTRAINT uk_usuario_persona   UNIQUE (persona_id),
    CONSTRAINT ck_usuario_rol       CHECK (rol IN ('ESTUDIANTE', 'PROFESOR')),
    CONSTRAINT fk_usuario_persona   FOREIGN KEY (persona_id, rol) REFERENCES persona (id, tipo_persona)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------
-- PRACTICA: registro central del sistema
-- ---------------------------------------------------------------------
CREATE TABLE practica (
    id                       BIGINT         NOT NULL AUTO_INCREMENT,
    estudiante_id            BIGINT         NOT NULL,
    empresa_id               BIGINT         NOT NULL,
    jefe_directo_id          BIGINT         NOT NULL,
    profesor_id              BIGINT         NOT NULL,   -- profesor supervisor
    fecha_inicio             DATE           NOT NULL,
    fecha_termino            DATE           NOT NULL,
    descripcion_actividades  VARCHAR(2000)  NOT NULL,
    estado                   VARCHAR(20)    COLLATE utf8mb4_bin NOT NULL DEFAULT 'PLANIFICADA',
    observaciones            VARCHAR(1000)  NULL,
    -- auditoría
    creado_en                DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    creado_por               VARCHAR(100)   NULL,
    modificado_en            DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    modificado_por           VARCHAR(100)   NULL,
    version                  BIGINT         NOT NULL DEFAULT 0,
    CONSTRAINT pk_practica               PRIMARY KEY (id),
    -- Evita registrar dos veces la misma práctica
    CONSTRAINT uk_practica_estudiante    UNIQUE (estudiante_id, empresa_id, fecha_inicio),
    CONSTRAINT ck_practica_fechas        CHECK (fecha_termino > fecha_inicio),
    CONSTRAINT ck_practica_estado        CHECK (estado IN ('PLANIFICADA', 'EN_CURSO', 'FINALIZADA', 'CANCELADA')),
    CONSTRAINT ck_practica_descripcion   CHECK (CHAR_LENGTH(TRIM(descripcion_actividades)) >= 10),
    CONSTRAINT fk_practica_estudiante    FOREIGN KEY (estudiante_id) REFERENCES estudiante (id),
    CONSTRAINT fk_practica_empresa       FOREIGN KEY (empresa_id) REFERENCES empresa (id),
    CONSTRAINT fk_practica_profesor      FOREIGN KEY (profesor_id) REFERENCES profesor (id),
    -- El jefe directo debe trabajar en la misma empresa de la práctica
    CONSTRAINT fk_practica_jefe_empresa  FOREIGN KEY (jefe_directo_id, empresa_id)
                                         REFERENCES jefe_directo (id, empresa_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

-- Búsquedas frecuentes: listado por estado y por rango de fechas
CREATE INDEX idx_practica_estado_fecha ON practica (estado, fecha_inicio);

-- ---------------------------------------------------------------------
-- AUDITORÍA CON HIBERNATE ENVERS
--   revision_auditoria: una fila por transacción que modifica datos
--                       (cuándo y qué usuario lo hizo).
--   practica_aud:       foto de la práctica en cada revisión.
--                       revtype: 0 = creación, 1 = modificación, 2 = borrado
-- ---------------------------------------------------------------------
CREATE TABLE revision_auditoria (
    id       INT           NOT NULL AUTO_INCREMENT,
    fecha    DATETIME(6)   NOT NULL,
    usuario  VARCHAR(100)  NULL,
    CONSTRAINT pk_revision_auditoria PRIMARY KEY (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE practica_aud (
    id                       BIGINT         NOT NULL,
    rev                      INT            NOT NULL,
    revtype                  TINYINT        NULL,
    estudiante_id            BIGINT         NULL,
    empresa_id               BIGINT         NULL,
    jefe_directo_id          BIGINT         NULL,
    profesor_id              BIGINT         NULL,
    fecha_inicio             DATE           NULL,
    fecha_termino            DATE           NULL,
    descripcion_actividades  VARCHAR(2000)  NULL,
    estado                   VARCHAR(20)    NULL,
    observaciones            VARCHAR(1000)  NULL,
    CONSTRAINT pk_practica_aud      PRIMARY KEY (id, rev),
    CONSTRAINT fk_practica_aud_rev  FOREIGN KEY (rev) REFERENCES revision_auditoria (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;
