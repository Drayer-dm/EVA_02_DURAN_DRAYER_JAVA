#!/bin/bash
# =====================================================================
#  Base de datos de PRUEBAS: <POSTGRES_DB>_test (p. ej. practicas_db_test)
# ---------------------------------------------------------------------
#  Copia exacta del esquema y de los datos de prueba de la base principal.
#  Las pruebas automáticas (mvn test) trabajan aquí, así pueden confirmar
#  transacciones (Envers, bitácora) sin ensuciar la base de desarrollo.
#  Los permisos del usuario de la app se dan en 04_permisos.sh.
#
#  El contenedor carga este archivo con "source" (no debe ser ejecutable)
#  y solo la primera vez, cuando el volumen de datos está vacío.
# =====================================================================

db_pruebas="${POSTGRES_DB}_test"
psql_admin=(psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --no-password --no-psqlrc)

"${psql_admin[@]}" --dbname "$POSTGRES_DB" --set=base="$db_pruebas" <<'EOSQL'
CREATE DATABASE :"base" ENCODING 'UTF8' TEMPLATE template0;
EOSQL

"${psql_admin[@]}" --dbname "$db_pruebas" -f /docker-entrypoint-initdb.d/01_esquema.sql
"${psql_admin[@]}" --dbname "$db_pruebas" -f /docker-entrypoint-initdb.d/02_datos_prueba.sql
