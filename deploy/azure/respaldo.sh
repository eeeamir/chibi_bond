#!/usr/bin/env bash
set -euo pipefail
[[ $EUID -eq 0 ]] || { echo 'Ejecutar como root en el servidor remoto dedicado.' >&2; exit 1; }
destino=$(python3 "$(dirname "$0")/destino_pg.py")
read -r puerto base <<< "$destino"
[[ $# -eq 0 || "$1" == "$destino" ]] || { echo 'Cambio de destino durante la actualizacion.' >&2; exit 1; }
umask 077
install -d -m 700 /var/backups/chibibond
archivo=$(mktemp /var/backups/chibibond/"$(date -u +%Y%m%dT%H%M%SZ)".XXXXXX.partial)
# Acceso local por peer; no imprime ni necesita contraseñas en argumentos.
if ! runuser -u postgres -- pg_dump -Fc -h /var/run/postgresql -p "$puerto" -d "$base" > "$archivo"; then
    echo 'Respaldo incompleto: no usar para recuperación.' >&2; exit 1
fi
pg_restore --list "$archivo" >/dev/null
pg_restore --file=/dev/null "$archivo"
mv -- "$archivo" "${archivo%.partial}.dump"
archivo="${archivo%.partial}.dump"
sha256sum "$archivo"
# Configuración opcional sin claves; acceso Blob mediante identidad administrada de Azure.
if [[ -f /etc/chibibond/respaldo.env ]]; then
    set -a
    source /etc/chibibond/respaldo.env
    set +a
    /usr/local/lib/chibibond/subir-respaldo.py "$archivo"
fi
