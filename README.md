# Sistema de Registro de Prácticas Profesionales

Aplicación web para gestionar el registro y seguimiento de prácticas profesionales de estudiantes egresados de un colegio técnico profesional, desarrollada con Spring Boot, JPA/Hibernate, MongoDB y Thymeleaf.

---

## Perfiles y funcionalidades

| Perfil | Permisos |
|---|---|
| **Estudiante** | Consultar **sus** prácticas, registrar una nueva práctica, editar su teléfono y dirección en **Mi perfil**, y consultar/registrar empresas y jefes directos. |
| **Profesor** (`Docente`) | Consultar **todas** las prácticas, registrar prácticas a nombre de cualquier estudiante, editar prácticas (con control de versión optimista), eliminar prácticas con confirmación, revisar el historial de cambios y consultar/registrar empresas y jefes directos. |

---

## Tecnologías principales

- **Backend:** Java 21, Spring Boot 4.2.0, Spring Security (BCrypt, CSRF, CSP), Spring Data JPA, Hibernate + Hibernate Envers, Spring Data MongoDB, Bean Validation.
- **Frontend:** Thymeleaf (`thymeleaf-extras-springsecurity6`) con estructura Atomic Design y CSS sin dependencias externas.
- **Bases de datos:** PostgreSQL 17 (datos relacionales e historial Envers en `practica_aud`; en producción, Supabase) y MongoDB 8.0 (bitácora de cambios en `bitacora_cambios`; en producción, MongoDB Atlas).
- **Producción:** Render (Docker) + Supabase + MongoDB Atlas. Guía en [database/README.md](database/README.md#producción-supabase--mongodb-atlas--render).
- **Infraestructura local:** Docker y Docker Compose (`compose.yaml`).

---

## Requisitos previos

- Java 21
- Maven 3.9+ (o usar `./mvnw` incluido en el proyecto)
- Docker y Docker Compose

---

## Cómo levantar el proyecto

### 1. Configurar variables de entorno

Copia la plantilla `.env.example` a `.env` y completa las claves vacías (usa solo letras y números; `.env` está en `.gitignore` y no se sube al repositorio):

```bash
cp .env.example .env
```

Si quieres que la aplicación cree los usuarios de demostración en el primer arranque, habilita en `.env`:

- `APP_USUARIOS_DEMO_HABILITADO=true`
- `APP_DEMO_SECRETO`: mínimo 32 caracteres (`openssl rand -hex 32`). De él se deriva una clave **distinta para cada usuario**.

> Las cuentas de demostración solo se crean cuando la tabla `usuario` está vacía.

### 2. Levantar las bases de datos (PostgreSQL y MongoDB)

```bash
docker compose up -d --wait
```

En el primer arranque (volumen vacío) se ejecutan automáticamente los scripts de `database/postgres/` y `database/mongodb/`, creando tanto las bases de desarrollo (`practicas_db` y `practicas_auditoria`) como las bases separadas de pruebas (`practicas_db_test` y `practicas_auditoria_test`).

Si necesitas reiniciar las bases de datos desde cero (por ejemplo, tras modificar algún script de `database/`):

```bash
docker compose down -v && docker compose up -d --wait
```

### 3. Ejecutar las pruebas automatizadas

Las pruebas utilizan las bases `*_test` configuradas en `src/test/resources/config/application.properties`, sin alterar los datos de desarrollo:

```bash
mvn -B test
```

### 4. Arrancar la aplicación

```bash
mvn spring-boot:run
```

Luego abre en tu navegador: `http://localhost:8080`

---

## Usuarios de demostración

Cuando `APP_USUARIOS_DEMO_HABILITADO=true`, el sistema crea automáticamente estas cuentas al iniciar por primera vez. Ninguna clave se guarda en el código: la de cada usuario se deriva de `APP_DEMO_SECRETO` con HMAC-SHA256, así que conocer una no sirve para entrar con otra cuenta.

| Usuario (`username`) | Rol |
|---|---|
| `valentina.soto` | Estudiante |
| `matias.fuentes` | Estudiante |
| `camila.reyes` | Estudiante |
| `patricia.morales` | Profesor (`Docente`) |
| `rodrigo.contreras` | Profesor (`Docente`) |

Para ver la clave de cada usuario en tu terminal: `scripts/claves-demo.sh` (lee el secreto del `.env`; para producción: `APP_DEMO_SECRETO=... scripts/claves-demo.sh`). El login bloquea temporalmente un usuario o una IP tras varios intentos fallidos.

> En el formulario de inicio de sesión se ingresa únicamente el `username` (la parte anterior a la `@` del correo).

---

## Estructura del proyecto

```text
.
├─ compose.yaml                     # Servicios PostgreSQL 17 y MongoDB 8.0 (solo 127.0.0.1)
├─ Dockerfile / render.yaml         # Imagen y despliegue en Render
├─ .env.example                     # Plantilla de variables de entorno
├─ database/
│  ├─ README.md                     # Diagrama ER y decisiones de diseño de BD
│  ├─ postgres/                     # Esquema, datos de prueba, BD de test y permisos mínimos
│  ├─ supabase/                     # Rol y permisos para producción
│  └─ mongodb/                      # Colección bitacora_cambios ($jsonSchema) y rol solo-insertar
└─ src/
   ├─ main/java/cl/ipss/practicas/
   │  ├─ config/                    # Seguridad, usuario autenticado, auditoría y usuarios demo
   │  ├─ exception/                 # Excepciones de negocio, no encontrado y conflicto optimista
   │  ├─ model/                     # Entidades JPA (herencia JOINED), enums y documento MongoDB
   │  ├─ repository/                # Repositorios Spring Data JPA y MongoDB
   │  ├─ service/                   # Lógica de negocio, transacciones, bitácora y DTOs de entrada
   │  ├─ validation/                # Validadores propios (@Rut, @FechasPracticaValidas)
   │  └─ web/                       # Controladores MVC, DTOs de vista y manejador de errores
   └─ main/resources/
      ├─ application.properties     # Conexiones PostgreSQL (HikariCP) y MongoDB, sesión e idioma
      ├─ messages.properties        # Textos de interfaz y errores de conversión en español
      ├─ static/css/                # Hojas de estilo por niveles (Atomic Design)
      └─ templates/                 # Plantillas Thymeleaf (átomos, moléculas, organismos, páginas, errores)
```
