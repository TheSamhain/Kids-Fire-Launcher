#!/usr/bin/env bash
# Identifica o desenvolvedor da sessão e informa o status dos testes de tela.
# Nunca imprime e-mail. Na dúvida, o status é "não usa". Sempre sai com 0.
dir="$(git rev-parse --show-toplevel 2>/dev/null || pwd)"

email=$(git -C "$dir" config user.email 2>/dev/null | tr '[:upper:]' '[:lower:]' | tr -d '[:space:]')

projeto=$(sed -n 's/^Testes de tela autom[aá]ticos: *\(habilitado\|desabilitado\).*/\1/p' "$dir/AGENTS.md" 2>/dev/null | head -1)
[[ -z "$projeto" ]] && projeto="desabilitado"

apelidos=""
if [[ -n "$email" && -f "$dir/doc/desenvolvedores.local.md" ]]; then
  apelidos=$(awk -F'|' -v e="$email" '
    /^\|/ {
      n = split($2, mails, ";")
      for (i = 1; i <= n; i++) {
        m = mails[i]; gsub(/^[ \t]+|[ \t]+$/, "", m); m = tolower(m)
        if (m == e) { a = $3; gsub(/^[ \t]+|[ \t]+$/, "", a); print a }
      }
    }' "$dir/doc/desenvolvedores.local.md" | sort -u)
fi

n=$(printf '%s\n' "$apelidos" | grep -c .)
if [[ "$n" -ne 1 ]]; then
  msg="Desenvolvedor não identificado nesta sessão; tratar como não usa testes de tela. Projeto: $projeto."
else
  usa=$(awk -F'|' -v a="$apelidos" '
    /^\|/ { x=$2; y=$3; gsub(/^[ \t]+|[ \t]+$/,"",x); gsub(/^[ \t]+|[ \t]+$/,"",y);
            if (x == a) { print tolower(y) } }' "$dir/doc/desenvolvedores.md" | head -1)
  [[ "$usa" == "sim" ]] || usa="não"
  msg="Desenvolvedor: $apelidos; usa testes de tela: $usa; testes de tela automáticos no projeto: $projeto."
fi

printf '%s\n' "$msg"
exit 0
