#!/usr/bin/env bash
# Fronteiras entre módulos e entre camadas. O --semear prova que cada regra detecta uma violação plantada.
set -euo pipefail
python3 -I scripts/ci/verificar-arquitetura.py --raiz .
if python3 -I scripts/ci/verificar-arquitetura.py --raiz . --semear; then
  echo "alguma regra não detectou a violação plantada" >&2
  exit 1
else
  test "$?" -eq 1
fi

java() { git ls-files -co --exclude-standard "src/main/java/br/ariel/*/$1/*.java"; }
[ "$(java dao | wc -l)" -ge 8 ] && [ "$(java dominio | wc -l)" -ge 30 ] && [ "$(java service | wc -l)" -ge 3 ] \
  || { echo "camadas não encontradas: verificação sem alcance" >&2; exit 2; }
falhas=0
if git grep --untracked -nE 'JdbcClient|JdbcTemplate|\bjdbc\.sql\(' -- 'src/main/*.java' | grep -v '/dao/'; then
  echo "SQL só em dao" >&2; falhas=1
fi
if java dominio | grep -v package-info | xargs grep -nE '^import (static )?(org\.|java\.sql|jakarta|tools\.jackson|com\.)'; then
  echo "domínio não conhece framework, JDBC nem serialização" >&2; falhas=1
fi
if java service | xargs grep -nE '^import (static )?(jakarta\.servlet|java\.sql|java\.net|org\.springframework\.(jdbc|web|http|amqp))'; then
  echo "service não conhece HTTP, banco nem fila" >&2; falhas=1
fi
exit "$falhas"
