#!/usr/bin/env bash
# Baixa o extrato do Centro-Oeste (OpenStreetMap, via Geofabrik) para as rotas em estrada real.
# Depois: ARIEL_MAPA_ARQUIVO=dados/centro-oeste.osm.pbf. O trajeto Goiânia–São Paulo precisa também do Sudeste.
set -euo pipefail
cd "$(dirname "$0")/.."
regiao=${1:-centro-oeste}
base="https://download.geofabrik.de/south-america/brazil/$regiao-latest.osm.pbf"
mkdir -p dados
curl -fL --retry 3 -o "dados/$regiao.osm.pbf.parcial" "$base"
echo "$(curl -fsSL "$base.md5" | cut -d' ' -f1)  dados/$regiao.osm.pbf.parcial" | md5sum -c -
mv "dados/$regiao.osm.pbf.parcial" "dados/$regiao.osm.pbf"
