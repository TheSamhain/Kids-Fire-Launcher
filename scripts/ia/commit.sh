#!/usr/bin/env bash
# Único caminho de commit para agentes de IA. Só commita o stage que o revisor aprovou.
# Uso: scripts/ia/commit.sh <arquivo com a mensagem de commit>
set -e
[[ $# -eq 1 && -f "$1" ]] || { echo "uso: commit.sh <arquivo-da-mensagem>"; exit 1; }
dir=$(git rev-parse --git-dir)
aprov="$dir/ia-aprovacao"
[[ -f "$aprov" ]] || { echo "sem aprovação do revisor para o stage atual"; exit 1; }
[[ "$(sed -n 1p "$aprov")" == "$(git write-tree)" ]] || { echo "o stage mudou depois da aprovação: revisar de novo"; exit 1; }
git commit -q -F "$1"
rm -f "$aprov"
echo "commit feito e aprovação consumida"
