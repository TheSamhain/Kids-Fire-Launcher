#!/usr/bin/env bash
# Testes do hook bloquear-commit.sh. Mesmos casos do antigo teste em JS (migrado porque o projeto não usa Node).
# O quê: garante que só o subagente revisor-commit aprova e commita, e que comandos inofensivos passam.
# Por quê: o fluxo implementador + revisor (AGENTS.md, "Fluxo de commit") depende desse bloqueio no Claude Code.
# Uso: bash .claude/hooks/__tests__/bloquear-commit.test.sh  (sai com 1 se algum caso falhar)
set -u
HOOK="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)/bloquear-commit.sh"
falhas=0
total=0

# Monta o evento PreToolUse como o Claude Code envia. $2 é JSON extra (agente, Cursor).
evento() {
  jq -cn --arg c "$1" --argjson extra "${2:-{\}}" '{tool_name: "Bash", tool_input: {command: $c}} + $extra'
}

# Devolve "deny" ou "allow" e falha o caso se o hook não sair com 0.
decisao() {
  local saida status
  saida=$(evento "$1" "${2:-}" | bash "$HOOK")
  status=$?
  if [[ $status -ne 0 ]]; then
    echo "exit-$status"
  elif [[ -n "$saida" && "$(jq -r '.hookSpecificOutput.permissionDecision' <<<"$saida")" == "deny" ]]; then
    echo "deny"
  else
    echo "allow"
  fi
}

espera() {
  local esperado="$1" comando="$2" extra="${3:-}" obtido
  total=$((total + 1))
  obtido=$(decisao "$comando" "$extra")
  if [[ "$obtido" != "$esperado" ]]; then
    falhas=$((falhas + 1))
    printf 'FALHOU: esperado %s, obtido %s: %q %s\n' "$esperado" "$obtido" "$comando" "$extra"
  fi
}

revisor='{"agent_type":"revisor-commit","agent_id":"agent-1"}'

# Agente principal: commit direto e scripts de aprovação são bloqueados, mesmo disfarçados.
for c in \
  'git commit -m "x"' \
  'git add a.kt && git commit -F msg' \
  'git -C /repo -c user.name=x commit' \
  'git -C "/meu repo" commit' \
  'HUSKY=0 git commit' \
  $'cat > msg <<\'MSG\' && git commit -F msg\ntexto\nMSG' \
  $'cat > msg <<\'MSG\'\ntexto\nMSG\ngit commit -F msg' \
  'scripts/ia/aprovar.sh "titulo"' \
  'bash ./scripts/ia/commit.sh msg'; do
  espera deny "$c"
done

# Outros subagentes também não commitam: só o revisor.
espera deny 'git commit' '{"agent_type":"general-purpose"}'

# Agente principal: leitura, add e texto que só menciona "git commit" passam.
for c in \
  'git status --short' \
  'git add app/build.gradle.kts' \
  'git log --grep commit' \
  'grep -rn "git commit" doc' \
  'echo "passo 1; git commit"' \
  $'cat > guia.md <<\'FIM\'\ngit commit -m x\nFIM' \
  'cat scripts/ia/commit.sh'; do
  espera allow "$c"
done

# Revisor: pode ler o stage e usar os scripts; não pode mexer no stage nem commitar direto.
espera allow 'git diff --cached' "$revisor"
espera allow 'scripts/ia/aprovar.sh "título"' "$revisor"
espera allow 'scripts/ia/commit.sh .git/ia-mensagem' "$revisor"
for c in 'git commit -m x' 'git add .' 'git push' 'git stash'; do
  espera deny "$c" "$revisor"
done

# Cursor carrega .claude/settings.json, mas nele vale o gate de .githooks.
espera allow 'git commit' '{"cursor_version":"1.7.2"}'

# Entrada inválida bloqueia a ferramenta (exit 2), em vez de liberar em silêncio.
total=$((total + 1))
printf '{' | bash "$HOOK" 2>/dev/null
status=$?
if [[ $status -ne 2 ]]; then
  falhas=$((falhas + 1))
  echo "FALHOU: entrada inválida devia sair com 2, saiu com $status"
fi

echo "bloquear-commit: $((total - falhas))/$total casos passaram"
[[ $falhas -eq 0 ]]
