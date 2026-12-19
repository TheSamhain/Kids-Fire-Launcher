#!/usr/bin/env bash
# SÓ O REVISOR roda este script, depois de revisar o stage. Amarra a aprovação ao conteúdo exato do stage.
# Uso: scripts/ia/aprovar.sh "<título do commit>"
# Só o título é registrado junto com o hash do stage. O ticket do Jira, quando houver, vai na linha `Jira:` da mensagem, não aqui (ADR-018).
set -e
[[ $# -eq 1 && -n "$1" ]] || { echo "uso: aprovar.sh \"<título>\""; exit 1; }
git diff --cached --quiet && { echo "stage vazio: nada a aprovar"; exit 1; }
dir=$(git rev-parse --git-dir)
printf '%s\n%s\n' "$(git write-tree)" "$1" > "$dir/ia-aprovacao"
echo "aprovado o stage $(sed -n 1p "$dir/ia-aprovacao")"
