#!/bin/bash
# =====================================================================
#  Paso 2 de permisos: mínimo privilegio, tabla por tabla.
# ---------------------------------------------------------------------
#  00_rol_app.sh creó el rol de la app sin permisos. Aquí se le da solo lo
#  que necesita, en la base principal y en la de pruebas:
#    - Conectarse solo a esas dos bases (se quita el acceso de PUBLIC).
#    - Tablas de negocio: SELECT, INSERT, UPDATE, DELETE.
#    - Tablas de auditoría (Envers): solo SELECT e INSERT, para que nadie
#      pueda alterar ni borrar el historial desde la aplicación.
#  Ningún permiso de DDL (CREATE, ALTER, DROP): el esquema lo crean estos
#  scripts, así que una inyección SQL no podría borrar tablas.
#
#  IMPORTANTE: si se agrega una tabla nueva hay que agregarla aquí (y en
#  database/supabase/03_rol_y_permisos.sql para producción).
#
#  El contenedor carga este archivo con "source" (no debe ser ejecutable)
#  y solo la primera vez, cuando el volumen de datos está vacío.
# =====================================================================

psql_admin=(psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --no-password --no-psqlrc)

for base in "$POSTGRES_DB" "${POSTGRES_DB}_test"; do
	"${psql_admin[@]}" --dbname "$base" --set=usuario="$DB_USER" --set=base="$base" <<'EOSQL'
REVOKE ALL ON DATABASE :"base" FROM PUBLIC;
GRANT CONNECT ON DATABASE :"base" TO :"usuario";

REVOKE ALL ON SCHEMA practicas FROM PUBLIC;
GRANT USAGE ON SCHEMA practicas TO :"usuario";

GRANT SELECT, INSERT, UPDATE, DELETE ON
    practicas.carrera, practicas.empresa, practicas.persona, practicas.estudiante,
    practicas.profesor, practicas.jefe_directo, practicas.usuario, practicas.practica
    TO :"usuario";

GRANT SELECT, INSERT ON practicas.revision_auditoria, practicas.practica_aud TO :"usuario";

-- Las columnas IDENTITY usan secuencias: solo hace falta poder pedir el siguiente valor
GRANT USAGE ON ALL SEQUENCES IN SCHEMA practicas TO :"usuario";
EOSQL
done

# El rol busca las tablas en "practicas" sin tener que escribir el esquema
"${psql_admin[@]}" --dbname "$POSTGRES_DB" --set=usuario="$DB_USER" <<'EOSQL'
ALTER ROLE :"usuario" SET search_path = practicas;
EOSQL
