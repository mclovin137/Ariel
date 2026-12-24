#!/usr/bin/env bash
# Sobe o sistema como em produção, sem Docker: jar, papel de banco próprio, Caddy e Worker local.
# Precisa de PostgreSQL (variáveis PG* de um superusuário), RabbitMQ em localhost:5672, caddy, java e o build do front.
# Uso: subir.sh <pasta de trabalho> [--so-api] ; os grupos de processos ficam em <pasta>/pids;
# para encerrar: while read -r p; do kill -- -"$p"; done < <pasta>/pids
set -euo pipefail
cd "$(dirname "$0")/../.."
pasta=${1:?informe a pasta de trabalho}; mkdir -p "$pasta"; : > "$pasta/pids"
export ARIEL_SEGREDO_FRONT=segredo-local-do-front
psql -X -q -d postgres -v ON_ERROR_STOP=1 <<'SQL'
drop database if exists ariel_e2e with (force);
do $$ begin
  if not exists (select from pg_roles where rolname = 'ariel_dono') then create role ariel_dono login password 'dono'; end if;
  if not exists (select from pg_roles where rolname = 'ariel_app') then create role ariel_app login password 'app'; end if;
end $$;
create database ariel_e2e owner ariel_dono;
SQL
setsid env ARIEL_BANCO_URL="jdbc:postgresql://${PGHOST:-localhost}:${PGPORT:-5432}/ariel_e2e" \
  ARIEL_BANCO_USUARIO=ariel_app ARIEL_BANCO_SENHA=app ARIEL_MIGRACAO_USUARIO=ariel_dono ARIEL_MIGRACAO_SENHA=dono \
  ARIEL_SMTP_PORTA="${ARIEL_SMTP_PORTA:-1025}" ARIEL_CABECALHOS_PROXY=native \
  ARIEL_OPERADOR_EMAIL=operador@ariel.test ARIEL_OPERADOR_SENHA=senha-local-do-e2e \
  ARIEL_WEBHOOK_SEGREDOS_1=segredo-do-webhook-com-32-bytes-ou-mais ARIEL_WEBHOOK_SEGREDOS_2=segredo-do-webhook-com-32-bytes-ou-mais \
  ${ARIEL_JAVA:-java} -jar target/ariel-*.jar > "$pasta/ariel.log" 2>&1 & echo $! >> "$pasta/pids"
if [ "${2:-}" != --so-api ]; then
  setsid env ARIEL_DOMINIO=http://127.0.0.1:9080 ARIEL_EMAIL_TLS=local@ariel.test ARIEL_APP=127.0.0.1:8080 \
    caddy run --config infra/Caddyfile --adapter caddyfile > "$pasta/caddy.log" 2>&1 & echo $! >> "$pasta/pids"
  (cd frontend && exec setsid npx wrangler dev --port 8787 --ip 127.0.0.1 --var API_ORIGEM:http://127.0.0.1:9080 \
    --var "ARIEL_SEGREDO_FRONT:$ARIEL_SEGREDO_FRONT") > "$pasta/worker.log" 2>&1 & echo $! >> "$pasta/pids"
fi
for _ in $(seq 1 90); do
  curl -fs http://127.0.0.1:8081/actuator/health/readiness > /dev/null 2>&1 \
    && { [ "${2:-}" = --so-api ] || curl -fs http://127.0.0.1:8787/ > /dev/null 2>&1; } && { echo "no ar"; exit 0; }
  sleep 1
done
echo "não subiu; veja $pasta" >&2; for l in "$pasta"/*.log; do echo "== $l"; tail -n 20 "$l"; done >&2; exit 1
