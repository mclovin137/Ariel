#!/bin/sh
# Primeira subida do PostgreSQL: cria o papel da aplicação, que não é dono do esquema.
set -eu
psql -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d "$POSTGRES_DB" -v senha="$ARIEL_BANCO_SENHA" <<'SQL'
create role ariel_app login password :'senha';
SQL
