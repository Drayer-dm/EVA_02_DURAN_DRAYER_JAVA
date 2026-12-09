#!/bin/bash
# =====================================================================
#  Paso 2 de permisos: mínimo privilegio, tabla por tabla.
# ---------------------------------------------------------------------
#  00_revocar.sh ya dejó al usuario de la aplicación sin permisos. Aquí
#  se le da solo lo que necesita, en la base principal y en la de pruebas:
#    - Tablas de negocio: SELECT, INSERT, UPDATE, DELETE.
#    - Tablas de auditoría (Envers): solo SELECT e INSERT, para que nadie
#      pueda alterar ni borrar el historial desde la aplicación.
#  Ningún permiso de DDL (CREATE, ALTER, DROP): el esquema lo crean estos
#  scripts, así que una inyección SQL no podría borrar tablas.
#
#  IMPORTANTE: si se agrega una tabla nueva hay que agregarla aquí.
#  (En GRANT a nivel de tabla el nombre de la base no lleva comodines,
#  por eso aquí va sin escapar.)
#
#  El contenedor carga este archivo con "source" (no debe ser ejecutable)
#  y solo la primera vez, cuando el volumen de datos está vacío.
# =====================================================================

usuario_app="'${MYSQL_USER}'@'%'"
tablas_crud="carrera empresa persona estudiante profesor jefe_directo usuario practica"
tablas_auditoria="revision_auditoria practica_aud"

sql=""
for base in "${MYSQL_DATABASE}" "${MYSQL_DATABASE}_test"; do
	for t in $tablas_crud; do
		sql+="GRANT SELECT, INSERT, UPDATE, DELETE ON \`${base}\`.\`${t}\` TO ${usuario_app};"$'\n'
	done
	for t in $tablas_auditoria; do
		sql+="GRANT SELECT, INSERT ON \`${base}\`.\`${t}\` TO ${usuario_app};"$'\n'
	done
done
sql+="FLUSH PRIVILEGES;"

docker_process_sql --database=mysql <<<"$sql"
