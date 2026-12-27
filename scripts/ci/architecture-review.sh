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
if git grep --untracked -nE 'JdbcClient|JdbcTemplate|\bjdbc\.sql\(|DataSource|java\.sql\.' -- 'src/main/*.java' | grep -vE '/dao/|/ErrosHttp\.java:[0-9]+:import java\.sql\.SQLException;'; then
  echo "SQL só em dao" >&2; falhas=1
fi
if java dominio | grep -v package-info | xargs grep -nE '^import (static )?(org\.|java\.sql|jakarta|tools\.jackson|com\.)'; then
  echo "domínio não conhece framework, JDBC nem serialização" >&2; falhas=1
fi
if java service | xargs grep -nE '^import (static )?(jakarta\.servlet|java\.sql|java\.net|org\.springframework\.(jdbc|web|http|amqp))'; then
  echo "service não conhece HTTP, banco nem fila" >&2; falhas=1
fi
if git ls-files -co --exclude-standard 'src/main/java/br/ariel/*.java' \
  | grep -vE '^src/main/java/br/ariel/(ArielApplication|comum/(ErrosHttp|OpenApiConfig))\.java$|^src/main/java/br/ariel/[a-z]+/(package-info|(rest|rotina|actor|service|builder|dao|dto|dominio|integracao)/[A-Za-z-]+)\.java$'; then
  echo "classe fora das camadas do ADR 007" >&2; falhas=1
fi
if git grep --untracked -nE '\bbr\.ariel\.[a-z]+\.' -- 'src/main/java/*.java' | grep -vE ':(import|package) '; then
  echo "use import: nome completo escapa das regras" >&2; falhas=1
fi
if git grep --untracked -nE 'import (static )?br\.ariel\..*\*;' -- 'src/main/java/*.java'; then
  echo "import com curinga escapa das regras" >&2; falhas=1
fi
if git grep --untracked -nE 'import .*\.(LocalizarEmbarque|AcharEmbarque|AcharCotacao|BuscarCliente|BuscarConta|BuscarTransportadora|BuscarTabela|BuscarVigentes)Actor;' -- 'src/main/java/br/ariel/*/rest/*.java'; then
  echo "actor que devolve domínio é só para outros actors" >&2; falhas=1
fi
if git grep --untracked -nE 'import br\.ariel\.[a-z]+\.dominio\.' -- 'src/main/java/br/ariel/*/rest/*.java' 'src/main/java/br/ariel/*/dto/*.java' \
  | grep -vE '\.(Papel|Resultado|Criterio|Algoritmo|Canal|CodigoOcorrencia|EstadoEmbarque);'; then
  echo "rest e dto só conhecem enums do domínio" >&2; falhas=1
fi
exit "$falhas"
