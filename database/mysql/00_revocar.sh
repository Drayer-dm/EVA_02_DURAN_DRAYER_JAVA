#!/bin/bash
# =====================================================================
#  Paso 1 de permisos: quitar TODO al usuario de la aplicación.
# ---------------------------------------------------------------------
#  La imagen oficial de MySQL le da ALL PRIVILEGES sobre la base a
#  MYSQL_USER. Se le quitan antes de crear el esquema para que, si algún
#  script posterior falla, el usuario quede SIN permisos (falla segura) y
#  no con permisos de más. Los permisos justos se dan en 03_permisos.sh.
#
#  En un GRANT a nivel de base el "_" es un comodín (como en LIKE). La
#  imagen lo escapa (practicas\_db), así que el REVOKE usa el mismo nombre.
#
#  El contenedor carga este archivo con "source" (no debe ser ejecutable)
#  y solo la primera vez, cuando el volumen de datos está vacío.
# =====================================================================

db_escapado="${MYSQL_DATABASE//_/\\_}"

docker_process_sql --database=mysql <<-EOSQL
	REVOKE ALL PRIVILEGES ON \`${db_escapado}\`.* FROM '${MYSQL_USER}'@'%';
	FLUSH PRIVILEGES;
EOSQL
