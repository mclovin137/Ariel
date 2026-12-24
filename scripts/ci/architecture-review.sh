#!/usr/bin/env bash
# Fronteiras entre módulos. O --semear prova que cada regra detecta uma violação plantada.
set -euo pipefail
python3 -I scripts/ci/verificar-arquitetura.py --raiz .
if python3 -I scripts/ci/verificar-arquitetura.py --raiz . --semear; then
  echo "alguma regra não detectou a violação plantada" >&2
  exit 1
else
  test "$?" -eq 1
fi
