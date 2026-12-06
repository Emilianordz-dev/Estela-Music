#!/usr/bin/env bash
set -euo pipefail

PART="${1:-}"
DEST="${2:-Estela-Music-part}"
REPO="${REPO:-https://github.com/Emilianordz-dev/Estela-Music.git}"
BRANCH="${BRANCH:-main}"

if [ -z "$PART" ]; then
  echo "Uso: $0 <ruta> [destino]"
  echo "Ejemplo: $0 releases/1.0.2-fix"
  exit 1
fi

if [ -e "$DEST" ]; then
  echo "Ya existe '$DEST'. Borralo o usa otro destino."
  exit 1
fi

echo "Clonando solo '$PART'..."
git clone --depth 1 --filter=blob:none --no-checkout --branch "$BRANCH" "$REPO" "$DEST"
cd "$DEST"
git sparse-checkout init --cone
git sparse-checkout set "$PART"
git checkout "$BRANCH"
echo
echo "Listo: $DEST"
echo "Contenido descargado:"
find . -path './.git' -prune -o -type f -print | sed 's#^\./##' | sort
