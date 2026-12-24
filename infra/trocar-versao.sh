#!/usr/bin/env bash
# Roda na VM: faz backup, sobe a imagem nova e volta para a anterior se ela não ficar saudável.
# A volta troca só a aplicação. Migração já aplicada não é desfeita: restaure o backup se ela for incompatível.
set -euo pipefail
umask 077   # os backups têm hashes de senha
cd "$(dirname "$0")/.."
nova=${1:?informe a imagem}
dc() { docker compose --env-file infra/.env -f infra/compose.producao.yaml "$@"; }
atual=$(docker inspect --format '{{.Config.Image}}' ariel-ariel-1 2>/dev/null || true)
mkdir -p backups
if [ -n "$atual" ]; then
  dc exec -T postgres pg_dump -U postgres -Fc ariel > "backups/ariel-$(date -u +%Y%m%dT%H%M%SZ).dump"
fi
if ARIEL_IMAGEM="$nova" dc up -d --wait --wait-timeout 240; then
  echo "no ar: $nova"
  exit 0
fi
dc logs --tail 60 ariel
if [ -n "$atual" ]; then
  echo "voltando para $atual" >&2
  ARIEL_IMAGEM="$atual" dc up -d --wait --wait-timeout 240
fi
exit 1
