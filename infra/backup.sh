#!/usr/bin/env bash
# Backup do banco das variáveis PG*. Uso: backup.sh <pasta> ; guarda os 14 mais novos.
# Com ARIEL_BACKUP_DESTINO (destino do rclone), copia para fora da VM; sem isso, avisa e termina com erro.
set -euo pipefail
umask 077   # o arquivo tem hashes de senha; use um destino cifrado do rclone
pasta=${1:?informe a pasta}
mkdir -p "$pasta"
arquivo="$pasta/ariel-$(date -u +%Y%m%dT%H%M%SZ).dump"
trap 'rm -f "$arquivo.parcial"' EXIT
pg_dump --format=custom --file="$arquivo.parcial"
pg_restore --list "$arquivo.parcial" > /dev/null
mv "$arquivo.parcial" "$arquivo"
find "$pasta" -maxdepth 1 -name 'ariel-*.dump' | sort -r | tail -n +15 | xargs -r rm --
echo "$arquivo"
if [ -z "${ARIEL_BACKUP_DESTINO:-}" ]; then
  echo "backup feito, mas só na VM: defina ARIEL_BACKUP_DESTINO" >&2
  exit 3
fi
rclone copy "$arquivo" "$ARIEL_BACKUP_DESTINO"
