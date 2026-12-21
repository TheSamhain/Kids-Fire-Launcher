# Fluxo de trabalho com IA

## Papéis
- **Dono**: define requisitos, aprova planos, revisa testes e decisões, executa e verifica no stick.
- **Agente implementador** (ex.: Claude Code): planeja, escreve testes e código, atualiza docs.
- **Agente revisor** (subagente `revisor-commit`, via `/revisar`): revisa **todo** commit com o checklist único de `doc/ia/revisor.md` (commit + segurança) e, se aprovar, commita pelos scripts de `scripts/ia/`. O implementador nunca commita (ADR-016).

## Ciclo de cada tarefa
1. **Issue** com requisito/cenário de aceite (ID do `requisitos.md`).
2. **Plano** em português, com alternativas e riscos. O dono aprova.
3. **Teste primeiro** (vermelho) → implementação (verde) → refatoração.
4. **Resposta final da IA** no formato de `AGENTS.md` (o que mudou, por quê, como verificar, riscos, docs).
5. **`git add` dos arquivos da tarefa → `/revisar`**: o revisor aprova e commita, ou reprova com lista numerada. Depois, **PR pequeno** (só quando o dono pedir push); CI verde; revisão do dono (testes com rigor, código por amostragem; motor, PIN e fiscal ele só aprova quando entender).
6. **Verificação no aparelho** quando tocar enforcement, boot ou Home.
7. Atualizar `pendencias.md`, `decisoes.md`, `erros.md`.

## Como o dono confere a IA sem saber Kotlin
- Ler os **testes do motor**: são a especificação executável.
- Pedir à IA: "explique este trecho como se eu fosse dev JS/React".
- Pedir sempre o plano antes do código.
- Rodar o app e ler o Logcat para confirmar o comportamento.
- Estudar `guia-kotlin-para-dev-js.md` e ler o motor com calma.

## Convenções
- Branch nova só quando a IA estiver na `main`; com uma branch de tarefa ativa, continua nela (ADR-022).
- Branches: `feat/…`, `fix/…`, `docs/…`, `chore/…`, `spike/…`. Com ticket do Jira: `tipo/KAN-<número>/descricao-curta`, chave em maiúsculas (ex.: `docs/KAN-1/formato-branch`). Sem ticket: `tipo/descricao-curta` (ADR-021).
- Commits: `tipo(Escopo): descrição no particípio`, em português. Ticket do Jira opcional: quando houver, linha `Jira: <TICKET>` logo abaixo do título (ADR-018). Ex.: `test(core-policy): adicionados cenários de janela geral`.
- PR: título claro, link do issue, checklist (testes, docs, ADR, permissões, PIN em log?).
- Labels: `spike`, `feature`, `bug`, `security`, `docs`, `v1`, `v2`.

## Impondo regras (CLAUDE.md é orientação, não bloqueio)
Já ativos: o hook `.claude/hooks/bloquear-commit.sh` (só o revisor commita) e o gate `.githooks/pre-commit` (commit só com aprovação amarrada ao stage). Para barrar outras ações, use **permissões/hooks** do Claude Code e o **CI**. Exemplo de `.claude/settings.json` (confirme a sintaxe atual na documentação do Claude Code antes de usar):
```json
{
  "permissions": {
    "deny": [
      "Read(./**/*.jks)",
      "Read(./**/*.keystore)",
      "Read(./local.properties)",
      "Bash(git push:*)",
      "Bash(adb:*)"
    ]
  }
}
```
Com `adb` e `git push` negados, o dono libera pontualmente quando quiser executar.

Barreiras que não dependem da IA: branch protection exigindo CI verde, secret scanning, verificação de manifest sem `INTERNET`, revisão do dono.

## Revisão de segurança
Incorporada ao checklist único `doc/ia/revisor.md` (seção "Verificações de segurança"), que o revisor aplica em todo commit. Para uma auditoria avulsa fora do fluxo de commit, peça: "revise como auditor de segurança seguindo `doc/ia/revisor.md`, liste achados por gravidade com arquivo e linha, e diga o que NÃO conseguiu verificar".

## Armadilhas conhecidas com IA
- Inventar APIs ou comportamentos do Fire OS: exigir evidência ou "NÃO VERIFICADO".
- Adicionar dependências ou permissões "por conveniência".
- Colocar lógica de tempo fora do motor.
- Testes que só confirmam o que o código já faz (revise se o teste vem do requisito).
- Docs desatualizadas depois de uma mudança de decisão.
