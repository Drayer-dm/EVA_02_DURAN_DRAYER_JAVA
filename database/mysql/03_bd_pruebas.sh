#!/bin/bash
# =====================================================================
#  Base de datos de PRUEBAS: <MYSQL_DATABASE>_test (p. ej. practicas_db_test)
# ---------------------------------------------------------------------
#  Copia exacta del esquema y de los datos de prueba de la base principal.
#  Las pruebas automáticas (mvn test) trabajan aquí, así pueden confirmar
#  transacciones (Envers, bitácora) sin ensuciar la base de desarrollo.
#  Los permisos del usuario de la app se dan en 04_permisos.sh.
#
#  El contenedor carga este archivo con "source" (no debe ser ejecutable)
#  y solo la primera vez, cuando el volumen de datos está vacío.
# =====================================================================

db_pruebas="${MYSQL_DATABASE}_test"

docker_process_sql --database=mysql <<<"CREATE DATABASE IF NOT EXISTS \`${db_pruebas}\` CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;"
docker_process_sql --database="${db_pruebas}" < /docker-entrypoint-initdb.d/01_esquema.sql
docker_process_sql --database="${db_pruebas}" < /docker-entrypoint-initdb.d/02_datos_prueba.sql
