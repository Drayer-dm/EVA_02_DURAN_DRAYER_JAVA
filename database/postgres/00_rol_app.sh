#!/bin/bash
# =====================================================================
#  Paso 1: crear el rol (usuario) de la aplicación SIN permisos.
# ---------------------------------------------------------------------
#  Se crea primero y vacío: si algún script posterior falla, el usuario
#  queda sin acceso a nada (falla segura). Los permisos justos se dan al
#  final, en 04_permisos.sh.
#
#  Nombre y clave vienen del .env (DB_USER / DB_PASSWORD). Se pasan a psql
#  como variables (:"usuario" y :'clave'), que psql escapa: una comilla en
#  la clave no rompe ni inyecta SQL.
#
#  El contenedor carga este archivo con "source" (no debe ser ejecutable)
#  y solo la primera vez, cuando el volumen de datos está vacío.
# =====================================================================

: "${DB_USER:?Falta DB_USER en el .env}"
: "${DB_PASSWORD:?Falta DB_PASSWORD en el .env}"

psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --no-password --no-psqlrc --dbname "$POSTGRES_DB" \
     --set=usuario="$DB_USER" --set=clave="$DB_PASSWORD" <<'EOSQL'
CREATE ROLE :"usuario" LOGIN PASSWORD :'clave'
    NOSUPERUSER NOCREATEDB NOCREATEROLE NOREPLICATION NOBYPASSRLS
    CONNECTION LIMIT 20;
EOSQL
