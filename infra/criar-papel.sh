#!/bin/sh
# Primeira subida do PostgreSQL: cria o dono do esquema, usado só na migração, e o papel da aplicação.
set -eu
psql -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d "$POSTGRES_DB" -v dono="$ARIEL_MIGRACAO_SENHA" -v app="$ARIEL_BANCO_SENHA" <<'SQL'
create role ariel_dono login password :'dono';
create role ariel_app login password :'app';
alter database ariel owner to ariel_dono;
SQL
