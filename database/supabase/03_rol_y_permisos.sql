-- =====================================================================
--  Producción (Supabase): rol de la aplicación y permisos mínimos
-- ---------------------------------------------------------------------
--  Orden en Supabase:
--    1) database/postgres/01_esquema.sql     (esquema "practicas")
--    2) database/postgres/02_datos_prueba.sql (datos ficticios de demo)
--    3) este archivo
--
--  El rol se crea SIN contraseña (no puede iniciar sesión todavía). La
--  contraseña la pone el dueño del proyecto en el SQL Editor del panel:
--      ALTER ROLE practicas_app WITH PASSWORD '...';
--  Así la clave nunca queda en el repositorio ni pasa por herramientas.
--
--  Seguridad propia de Supabase: los roles "anon" y "authenticated" son los
--  que usa su API REST pública. Se les quita todo acceso al esquema
--  "practicas" (que además no está entre los esquemas expuestos por la API).
-- =====================================================================

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'practicas_app') THEN
        CREATE ROLE practicas_app LOGIN
            NOSUPERUSER NOCREATEDB NOCREATEROLE NOREPLICATION NOBYPASSRLS
            CONNECTION LIMIT 10;
    END IF;
END
$$;

-- Nadie más que la app (y el administrador) entra al esquema
REVOKE ALL ON SCHEMA practicas FROM PUBLIC;
REVOKE ALL ON SCHEMA practicas FROM anon, authenticated;
REVOKE ALL ON ALL TABLES IN SCHEMA practicas FROM anon, authenticated;
GRANT USAGE ON SCHEMA practicas TO practicas_app;

-- Mínimo privilegio por operación: cada tabla solo con lo que la app usa.
-- (En local, 04_permisos.sh da CRUD completo porque las pruebas también
--  insertan estudiantes en la base _test con el mismo rol.)
GRANT SELECT                          ON practicas.carrera, practicas.profesor        TO practicas_app;
GRANT SELECT, INSERT                  ON practicas.empresa, practicas.jefe_directo    TO practicas_app;
-- estudiante: UPDATE para "Mi perfil" y para el bloqueo SELECT ... FOR UPDATE
GRANT SELECT, UPDATE                  ON practicas.estudiante                         TO practicas_app;
GRANT SELECT, INSERT, UPDATE          ON practicas.persona, practicas.usuario         TO practicas_app;
GRANT SELECT, INSERT, UPDATE, DELETE  ON practicas.practica                           TO practicas_app;

-- Historial (Envers): solo leer y agregar, nunca modificar ni borrar
GRANT SELECT, INSERT ON practicas.revision_auditoria, practicas.practica_aud TO practicas_app;

-- Columnas IDENTITY: poder pedir el siguiente valor de sus secuencias
GRANT USAGE ON ALL SEQUENCES IN SCHEMA practicas TO practicas_app;

-- Que la app encuentre sus tablas sin escribir el esquema
ALTER ROLE practicas_app SET search_path = practicas;
