#!/usr/bin/env bash
# Cria um banco descartável no PostgreSQL indicado pelas variáveis PG*, aplica as migrações e testa as regras.
set -euo pipefail
cd "$(dirname "$0")/../.."
banco="ariel_teste_$$"
trap 'dropdb --if-exists "$banco"' EXIT
createdb "$banco"
while IFS= read -r migracao; do
  psql -X -q -1 -v ON_ERROR_STOP=1 -d "$banco" -f "$migracao"
done < <(find src/main/resources/db/migration -name 'V*.sql' | sort -V)
psql -X -q -t -d "$banco" -f scripts/teste/banco.sql
