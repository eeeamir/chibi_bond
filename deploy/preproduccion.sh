#!/usr/bin/env bash
# Exclusivo del servicio postgres efímero del job pruebas.
set -euo pipefail
[[ ${GITHUB_ACTIONS:-} == true && ${CHIBIBOND_PRUEBAS_AISLADAS:-} == SI &&
   ${PGDATABASE:-} == hu19_ci && ${PGHOST:-} == 127.0.0.1 &&
   ${PG_CONTAINER:-} =~ ^[0-9a-f]{64}$ ]] || exit 2
umask 077
tmp=$(mktemp -d)
pid=''
limpiar() {
  if [[ -n $pid ]]; then kill "$pid" 2>/dev/null || true; wait "$pid" || true; fi
  rm -f "$tmp/db.dump" "$tmp/app.log" "$tmp/headers" "$tmp/inicio"
  rmdir "$tmp"
}
trap limpiar EXIT
pg() { docker exec -i "$PG_CONTAINER" "$@"; }
pg pg_dump -U postgres -Fc -d hu19_ci > "$tmp/db.dump"
pg createdb -U postgres -O hu19_test hu19_restore
pg pg_restore -U postgres -d hu19_restore --exit-on-error --single-transaction < "$tmp/db.dump"
resumen() {
  pg psql -XAtq -U postgres -d "$1" -v ON_ERROR_STOP=1 <<'SQL'
SELECT format('SELECT %L, count(*) FROM public.%I', tablename, tablename)
FROM pg_tables WHERE schemaname='public' ORDER BY tablename
\gexec
SQL
}
antes=$(resumen hu19_ci)
despues=$(resumen hu19_restore)
[[ -n "$antes" && "$antes" == "$despues" ]] || { echo 'Diferencia tras restaurar las tablas'; exit 1; }
echo 'Restauración verificada por tabla.'
export CHIBIBOND_DB_URL=jdbc:postgresql://127.0.0.1:5432/hu19_restore
export CHIBIBOND_DB_USERNAME=chibibond_app CHIBIBOND_DB_PASSWORD="$HU19_TEST_DB_PASSWORD"
export CHIBIBOND_CODIGO_DEMO=false CHIBIBOND_DEMO_HABILITADO=false
export CHIBIBOND_SMTP_ENABLED=false CHIBIBOND_REGISTRO_PUBLICO=false
export CHIBIBOND_PUBLIC_ORIGIN=https://preproduccion.example.org
unset PGPASSWORD CHIBIBOND_DEMO_PASSWORD HU19_TEST_DB_PASSWORD
java -jar target/chibibond-0.1.0.jar --spring.profiles.active=remoto > "$tmp/app.log" 2>&1 &
pid=$!
base=http://127.0.0.1:8080
for ((i=0;i<90;i++)); do
  kill -0 "$pid" 2>/dev/null || { echo 'Falló el arranque remoto'; grep -oE '[A-Za-z]+Exception' "$tmp/app.log" | sort -u; exit 1; }
  if curl -fs --max-time 3 -D "$tmp/headers" "$base/index.html" -o "$tmp/inicio"; then break; fi
  sleep 1
done
grep -qi 'chibibond' "$tmp/inicio"
grep -qi '^Content-Security-Policy:' "$tmp/headers"
grep -qi '^X-Frame-Options: DENY' "$tmp/headers"
[[ $(curl -sS --max-time 5 -o /dev/null -w '%{http_code}' "$base/api/ninos") == 401 ]]
echo 'JAR remoto operativo solo en loopback. Cabeceras y acceso sin sesión verificados.'
