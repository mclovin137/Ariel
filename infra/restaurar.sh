#!/usr/bin/env bash
# Restaura um backup num banco NOVO e confere a contagem de linhas. Uso: restaurar.sh <arquivo.dump> <banco>
set -euo pipefail
arquivo=${1:?informe o arquivo}
banco=${2:?informe o nome do banco novo}
createdb "$banco"
pg_restore --exit-on-error --dbname="$banco" "$arquivo"
psql -X -At -d "$banco" -c "
  select 'cotacoes=' || (select count(*) from contratacao.cotacao) || ' embarques=' || (select count(*) from contratacao.embarque)
      || ' ocorrencias=' || (select count(*) from rastreamento.ocorrencia) || ' envios=' || (select count(*) from notificacao.envio)"
