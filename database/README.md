# Base de datos – Sistema de Prácticas Profesionales

Se usan dos motores de base de datos:

| Motor | Uso | Por qué |
|---|---|---|
| **MySQL 8.4** (relacional) | Datos principales: personas, empresas, prácticas, usuarios | Los datos tienen relaciones fijas y necesitan integridad (FK, UNIQUE, CHECK) y transacciones ACID. Integra de forma nativa con Spring Data JPA / Hibernate. |
| **MongoDB 8** (no relacional) | Bitácora de cambios (`bitacora_cambios`) | Registro de solo inserción, mucho volumen y estructura variable (guarda el "antes" y el "después" de cualquier entidad). |

## Diagrama entidad-relación (MySQL)

```mermaid
erDiagram
    PERSONA ||--o| ESTUDIANTE : "es un"
    PERSONA ||--o| PROFESOR : "es un"
    PERSONA ||--o| JEFE_DIRECTO : "es un"
    PERSONA ||--o| USUARIO : "accede con"
    CARRERA ||--o{ ESTUDIANTE : "cursa"
    EMPRESA ||--o{ JEFE_DIRECTO : "emplea"
    ESTUDIANTE ||--o{ PRACTICA : "realiza"
    EMPRESA ||--o{ PRACTICA : "recibe"
    JEFE_DIRECTO ||--o{ PRACTICA : "supervisa en la empresa"
    PROFESOR ||--o{ PRACTICA : "supervisa"
    PRACTICA ||--o{ PRACTICA_AUD : "historial"
    REVISION_AUDITORIA ||--o{ PRACTICA_AUD : "agrupa"

    PERSONA {
        bigint id PK
        varchar tipo_persona "ESTUDIANTE | PROFESOR | JEFE_DIRECTO"
        varchar rut UK
        varchar nombres
        varchar apellido_paterno
        varchar apellido_materno
        varchar email UK
        varchar telefono
    }
    ESTUDIANTE {
        bigint id PK,FK
        varchar tipo_persona FK "fijo ESTUDIANTE"
        bigint carrera_id FK
        date fecha_nacimiento
        varchar direccion
        int anio_egreso
    }
    PROFESOR {
        bigint id PK,FK
        varchar tipo_persona FK "fijo PROFESOR"
        varchar especialidad
        varchar departamento
    }
    JEFE_DIRECTO {
        bigint id PK,FK
        varchar tipo_persona FK "fijo JEFE_DIRECTO"
        bigint empresa_id FK
        varchar cargo
    }
    USUARIO {
        bigint id PK
        varchar username UK
        varchar password_hash "BCrypt"
        varchar rol "ESTUDIANTE | PROFESOR"
        boolean activo
        bigint persona_id FK,UK
    }
    CARRERA {
        bigint id PK
        varchar codigo UK
        varchar nombre UK
        boolean activa
    }
    EMPRESA {
        bigint id PK
        varchar rut UK
        varchar razon_social
        varchar rubro
        varchar direccion
        varchar comuna
        varchar telefono
        varchar email
    }
    PRACTICA {
        bigint id PK
        bigint estudiante_id FK
        bigint empresa_id FK
        bigint jefe_directo_id FK
        bigint profesor_id FK
        date fecha_inicio
        date fecha_termino
        varchar descripcion_actividades
        varchar estado "PLANIFICADA | EN_CURSO | FINALIZADA | CANCELADA"
        varchar observaciones
        bigint version "bloqueo optimista"
    }
    REVISION_AUDITORIA {
        int id PK
        datetime fecha
        varchar usuario
    }
    PRACTICA_AUD {
        bigint id PK
        int rev PK,FK
        tinyint revtype "0 crea, 1 modifica, 2 borra"
    }
```

Todas las tablas principales tienen además las columnas de auditoría
`creado_en`, `creado_por`, `modificado_en`, `modificado_por` y `version`
(se omiten en el diagrama para que se lea mejor).

## Decisiones de diseño

- **Herencia JOINED** (`@Inheritance(strategy = JOINED)`): `persona` guarda los datos comunes y cada subclase sus datos propios. No hay columnas vacías (como pasaría con SINGLE_TABLE). Cada subtabla se une a `persona` por `(id, tipo_persona)`, así que una fila de `profesor` solo puede ser una persona de tipo PROFESOR, y una FK a `profesor` solo admite profesores.
- **Integridad en la base**, no solo en Java:
  - `CHECK` de formato de RUT, correo, teléfono, estado y fechas (`fecha_termino > fecha_inicio`).
  - FK compuesta `practica (jefe_directo_id, empresa_id) → jefe_directo (id, empresa_id)`: el jefe directo tiene que trabajar en la empresa de la práctica.
  - FK compuesta `usuario (persona_id, rol) → persona (id, tipo_persona)`: un usuario con rol PROFESOR solo puede ser un profesor.
  - `tipo_persona`, `rol` y `estado` usan intercalación `utf8mb4_bin` (distingue mayúsculas): `'en_curso'` no pasa el CHECK.
- **Auditoría en tres niveles**:
  1. Columnas `creado_*` / `modificado_*` (Spring Data JPA Auditing).
  2. Historial completo de cada práctica con **Hibernate Envers** (`practica_aud`).
  3. Bitácora de operaciones en **MongoDB**, con validación `$jsonSchema`.
- **Mínimo privilegio**:
  - MySQL: `00_revocar.sh` quita todo al usuario de la app antes de crear el esquema (si algo falla después, queda sin permisos). `04_permisos.sh` le da CRUD tabla por tabla y solo `SELECT, INSERT` en las tablas de auditoría. Ningún permiso de DDL. **Al crear una tabla nueva hay que agregarla a `04_permisos.sh`.**
  - MySQL: `root` solo entra desde dentro del contenedor (`MYSQL_ROOT_HOST=localhost`).
  - MongoDB: rol propio `bitacoraSoloInsertar` (`find` + `insert` sobre `bitacora_cambios`); la app no puede editar ni borrar la bitácora.
  - Puertos publicados solo en `127.0.0.1`.
- **Fechas en UTC** en MySQL y MongoDB; la app las convierte a hora de Chile al mostrarlas.
- **Bases de pruebas separadas**: `03_bd_pruebas.sh` crea `practicas_db_test` con el mismo esquema y datos, y `01_init.js` crea `practicas_auditoria_test`. `mvn test` usa el perfil `test` y trabaja ahí, así las pruebas pueden confirmar transacciones (Envers, bitácora) sin ensuciar los datos de desarrollo. El usuario de la app tiene los mismos permisos mínimos en ambas.

## Requisitos para el mapeo JPA (fase Spring Boot)

La app usará `spring.jpa.hibernate.ddl-auto=validate`, así que las entidades deben calzar con este esquema:

- **Herencia**: en `Persona`, `@Inheritance(strategy = JOINED)` y `@DiscriminatorColumn(name = "tipo_persona", length = 20)`; en cada subclase `@DiscriminatorValue("ESTUDIANTE" | "PROFESOR" | "JEFE_DIRECTO")`. La columna `tipo_persona` de las subtablas **no** se mapea (la llena el DEFAULT).
- **Enums** (`estado`, `rol`) con `@Enumerated(EnumType.STRING)` y nombres en mayúscula. Si `validate` se queja del tipo, usar `@JdbcTypeCode(SqlTypes.VARCHAR)`.
- **Valores por defecto**: Hibernate manda todas las columnas en el INSERT, así que los DEFAULT de la base no se aplican. Inicializar en Java `estado = PLANIFICADA`, `activo = true`, etc.
- **Envers**:
  - Entidad de revisión propia: `@RevisionEntity(listener) @Table(name = "revision_auditoria")` con `@Id @GeneratedValue(strategy = IDENTITY) @RevisionNumber int id`, `@RevisionTimestamp LocalDateTime fecha` y `String usuario` (lo llena el listener con el usuario conectado).
  - En `Practica`, las relaciones con entidades no auditadas llevan `@Audited(targetAuditMode = RelationTargetAuditMode.NOT_AUDITED)`.
  - Propiedades: `org.hibernate.envers.audit_table_suffix=_aud`, `revision_field_name=rev`, `revision_type_field_name=revtype`.
- **Zona horaria**: `spring.jpa.properties.hibernate.jdbc.time_zone=UTC`.
- **MongoDB**: `spring.data.mongodb.auto-index-creation=false` (el usuario no puede crear índices; ya los crea `01_init.js`). No copiar campos sensibles (`password_hash`) en `datosAnteriores` / `datosNuevos`.

## Cómo levantar las bases

Requiere Docker. Las claves están en `.env` (copia de `.env.example` con las claves completadas).

```bash
docker compose up -d
docker compose ps
```

Los scripts de `mysql/` y `mongodb/` se ejecutan solos **la primera vez**
(con el volumen vacío) y en orden alfabético. Si `docker compose logs`
muestra un `ERROR` durante esa primera carga, la base quedó a medias
(aunque el contenedor diga *healthy*): corrige el script y empieza de cero:

```bash
docker compose down -v && docker compose up -d
```

Entrar a las consolas:

```bash
docker exec -it practicas-mysql mysql -u root -p --default-character-set=utf8mb4 practicas_db
docker exec -it practicas-mongo mongosh -u admin -p --authenticationDatabase admin
```
