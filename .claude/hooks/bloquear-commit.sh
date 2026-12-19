#!/usr/bin/env bash
# Hook PreToolUse do Claude Code. Só o subagente revisor-commit aprova e commita, e apenas pelos scripts de scripts/ia.
# É uma proteção contra engano, não uma barreira de segurança. O gate de .githooks continua valendo para todas as IAs.
# Reescrito em bash + jq (antes era Node) porque o projeto é Kotlin e não exige Node na máquina (ADR-016).
# Teste: bash .claude/hooks/__tests__/bloquear-commit.test.sh

# Sem jq o hook não consegue ler o evento. Avisa e libera: travar todo comando Bash seria pior,
# e o gate do git (.githooks/pre-commit) continua bloqueando commit sem aprovação.
if ! command -v jq >/dev/null 2>&1; then
  echo "bloquear-commit: jq não encontrado; hook desativado (o gate do git continua valendo)" >&2
  exit 0
fi

entrada=$(cat)

# Toda a análise fica em jq: ele lê o JSON, remove texto (heredoc e aspas) e separa os comandos.
saida=$(printf '%s' "$entrada" | jq -r '
  def reviewer: "revisor-commit";
  def reviewer_forbidden: ["add","commit","restore","reset","stash","checkout","switch","rebase","merge","push"];
  def options_with_value: ["-C","-c","--git-dir","--work-tree","--namespace"];

  # Corpo de heredoc e texto entre aspas são dados, não comandos. Caminho entre aspas sem espaço é mantido.
  def strip_text:
    gsub("<<-?\\s*(?<q>[\u0027\"]?)(?<tag>\\w+)\\k<q>(?<rest>[^\\n]*)\\n(?:[\\s\\S]*?\\n)?\\s*\\k<tag>(?=\\n|$)"; .rest)
    | gsub("(?<t>\u0027[^\u0027]*\u0027|\"(?:\\\\.|[^\"\\\\])*\")";
        if (.t | test("[\\s;|&(){}]")) then "\"\"" else .t end);

  # Remove prefixos que não mudam o comando executado (variáveis, env, sudo, bash...).
  def drop_prefixes:
    if length > 0 and (.[0] | test("^(\\w+=.*|command|env|exec|sudo|time|bash|sh)$"))
    then .[1:] | drop_prefixes else . end;

  # Pula as opções globais do git até achar o subcomando.
  def git_subcommand($i):
    (.[$i] // "") as $t
    | if ($t | startswith("-"))
      then git_subcommand($i + (if (options_with_value | index([$t])) then 2 else 1 end))
      else .[$i] end;

  def parse_segment:
    [splits("\\s+") | select(. != "") | gsub("^[\u0027\"]|[\u0027\"]$"; "")]
    | drop_prefixes
    | (.[0] // "") as $first
    | if ($first | test("(?:^|[\\\\/])(aprovar|commit)\\.sh$")) then {script: true}
      elif ($first | test("(?:^|[\\\\/])git(?:\\.exe)?$")) then {git: git_subcommand(1)}
      else {} end;

  def deny($reason):
    {hookSpecificOutput: {hookEventName: "PreToolUse", permissionDecision: "deny", permissionDecisionReason: $reason}};

  # O Cursor também carrega .claude/settings.json. Nele vale o gate de .githooks.
  if .cursor_version then empty else
    .agent_type as $agent
    | [(.tool_input.command // "" | tostring | strip_text) | splits("&&|\\|\\||[;|&\\n(){}]") | parse_segment] as $actions
    | if $agent == reviewer then
        ([$actions[] | select(.git as $g | $g != null and (reviewer_forbidden | index([$g])))] | first) as $bad
        | if $bad then deny("O revisor não roda \"git \($bad.git)\". Para commitar, use scripts/ia/aprovar.sh e scripts/ia/commit.sh.")
          else empty end
      elif any($actions[]; .git == "commit" or .script) then
        deny("Só o subagente revisor-commit aprova e commita neste projeto. Peça ao desenvolvedor para usar /revisar.")
      else empty end
  end
' 2>/dev/null) || {
  echo "bloquear-commit: entrada do hook inválida" >&2
  exit 2
}

[[ -n "$saida" ]] && printf '%s\n' "$saida"
exit 0
