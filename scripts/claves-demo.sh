#!/usr/bin/env bash
# =====================================================================
#  Muestra la clave de cada usuario de demostración.
# ---------------------------------------------------------------------
#  La app NO guarda claves: cada una se deriva del secreto APP_DEMO_SECRETO
#  con HMAC-SHA256(secreto, usuario), en hexadecimal, primeros 20 caracteres
#  (lo mismo que hace UsuariosDemoInicializador). Así cada usuario tiene su
#  propia clave y conocer una no sirve para entrar con otra cuenta.
#
#  Uso:
#    scripts/claves-demo.sh                       # usa APP_DEMO_SECRETO del .env
#    APP_DEMO_SECRETO=... scripts/claves-demo.sh  # p. ej. el secreto de Render
#    scripts/claves-demo.sh usuario1 usuario2     # solo esos usuarios
#
#  Las claves se muestran en TU terminal: no las pegues en chats ni en git.
# =====================================================================
set -euo pipefail

raiz="$(cd "$(dirname "$0")/.." && pwd)"
secreto="${APP_DEMO_SECRETO:-}"
if [[ -z "$secreto" && -f "$raiz/.env" ]]; then
	secreto="$(grep -m1 '^APP_DEMO_SECRETO=' "$raiz/.env" | cut -d= -f2- || true)"
fi
if [[ ${#secreto} -lt 32 ]]; then
	echo "Falta APP_DEMO_SECRETO (mínimo 32 caracteres) en el entorno o en .env" >&2
	exit 1
fi

if [[ $# -gt 0 ]]; then
	usuarios=("$@")
else
	usuarios=(valentina.soto matias.fuentes camila.reyes patricia.morales rodrigo.contreras)
fi

for usuario in "${usuarios[@]}"; do
	clave="$(printf '%s' "$usuario" | openssl dgst -sha256 -hmac "$secreto" -r | cut -c1-20)"
	printf '%-20s %s\n' "$usuario" "$clave"
done
