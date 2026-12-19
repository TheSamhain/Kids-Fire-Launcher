#!/usr/bin/env bash
# SÓ O REVISOR roda este script, depois de revisar o stage. Amarra a aprovação ao conteúdo exato do stage.
# Uso: scripts/ia/aprovar.sh <ticket> "<título do commit>"
set -e
[[ $# -ge 2 ]] || { echo "uso: aprovar.sh <ticket> \"<título>\""; exit 1; }
git diff --cached --quiet && { echo "stage vazio: nada a aprovar"; exit 1; }
dir=$(git rev-parse --git-dir)
printf '%s\n%s\n%s\n' "$(git write-tree)" "$1" "$2" > "$dir/ia-aprovacao"
echo "aprovado o stage $(sed -n 1p "$dir/ia-aprovacao")"
