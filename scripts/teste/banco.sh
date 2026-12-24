#!/usr/bin/env bash
# Cria um banco descartável no PostgreSQL indicado pelas variáveis PG*, aplica as migrações e testa as regras.
set -euo pipefail
cd "$(dirname "$0")/../.."
banco="ariel_teste_$$"
createdb "$banco"
trap 'dropdb --if-exists "$banco"' EXIT
while IFS= read -r migracao; do
  psql -X -q -1 -v ON_ERROR_STOP=1 -d "$banco" -f "$migracao"
done < <(find src/main/resources/db/migration -name 'V*.sql' | sort -V)
psql -X -q -t -d "$banco" -f scripts/teste/banco.sql

# Corrida: A lê as faixas, B apaga uma e confirma, A tenta publicar. A precisa falhar.
psql -X -q -v ON_ERROR_STOP=1 -d "$banco" <<'SQL'
insert into tarifacao.transportadora (cnpj, nome) values ('12345678000195', 'Corrida');
insert into tarifacao.tabela_frete (transportadora_id, uf_origem, uf_destino, versao, vigencia, frete_minimo,
    ad_valorem_bp, gris_bp, pedagio_100kg, prazo_dias_uteis)
  select id, 'GO', 'SP', 1, '[2026-01-01,)', 0, 0, 0, 0, 1 from tarifacao.transportadora;
insert into tarifacao.faixa_peso select id, '[0,)', 1 from tarifacao.tabela_frete;
SQL
export banco
saida=$(psql -X -q -d "$banco" 2>&1 <<'SQL'
begin isolation level repeatable read;
select count(*) from tarifacao.faixa_peso;
\! psql -X -q -v ON_ERROR_STOP=1 -d "$banco" -c 'delete from tarifacao.faixa_peso'
update tarifacao.tabela_frete set publicada = true;
commit;
SQL
) || true
publicadas=$(psql -X -At -d "$banco" -c 'select count(*) from tarifacao.tabela_frete where publicada')
restantes=$(psql -X -At -d "$banco" -c 'select count(*) from tarifacao.faixa_peso')
if [ "$restantes" != 0 ] || [ "$publicadas" != 0 ] || ! grep -qE 'could not serialize|não foi possível serializar' <<<"$saida"; then
  printf 'corrida na publicação não foi barrada:\n%s\n' "$saida" >&2
  exit 1
fi
echo "banco: corrida na publicação barrada"
