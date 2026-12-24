#!/usr/bin/env bash
# Confere os três alertas da operação. Rode pelo cron a cada 5 minutos; saída 1 lista o que está errado.
# Uso: alertas.sh <pasta dos backups> [url das métricas]
set -uo pipefail
pasta=${1:?informe a pasta dos backups}
metricas=$(curl -fsS --max-time 10 "${2:-http://127.0.0.1:8081/actuator/prometheus}") || { echo "a aplicação não responde"; exit 1; }
problemas=0
valor() { awk -v nome="$1" '$1 ~ "^" nome { print int($2); achou = 1; exit } END { if (!achou) print -1 }' <<<"$metricas"; }
verificar() {
  local n; n=$(valor "$1")
  if [ "$n" -ne 0 ]; then echo "$2: $n"; problemas=1; fi
}
verificar ariel_eventos_parados "eventos parados há mais de 5 minutos"
verificar ariel_envios_falhos "avisos que falharam em todas as tentativas"
if [ -z "$(find "$pasta" -maxdepth 1 -name 'ariel-*.dump' -mmin -1440 2>/dev/null)" ]; then
  echo "nenhum backup nas últimas 24 horas"; problemas=1
fi
exit "$problemas"
