# Fluxo de trabalho com IA

## Papéis
- **Dono**: define requisitos, aprova planos, revisa testes e decisões, executa e verifica no stick.
- **Agente implementador** (ex.: Claude Code): planeja, escreve testes e código, atualiza docs.
- **Agente revisor** (outro modelo/sessão): revisa mudanças sensíveis (PIN, manifest, serviços, motor) com a lista de `seguranca.md`.

## Ciclo de cada tarefa
1. **Issue** com requisito/cenário de aceite (ID do `requisitos.md`).
2. **Plano** em português, com alternativas e riscos. O dono aprova.
3. **Teste primeiro** (vermelho) → implementação (verde) → refatoração.
4. **Resposta final da IA** no formato de `AGENTS.md` (o que mudou, por quê, como verificar, riscos, docs).
5. **PR pequeno**; CI verde; revisão do dono (testes com rigor, código por amostragem; motor, PIN e fiscal ele só aprova quando entender).
6. **Verificação no aparelho** quando tocar enforcement, boot ou Home.
7. Atualizar `pendencias.md`, `decisoes.md`, `erros.md`.

## Como o dono confere a IA sem saber Kotlin
- Ler os **testes do motor**: são a especificação executável.
- Pedir à IA: "explique este trecho como se eu fosse dev JS/React".
- Pedir sempre o plano antes do código.
- Rodar o app e ler o Logcat para confirmar o comportamento.
- Estudar `guia-kotlin-para-dev-js.md` e ler o motor com calma.

## Convenções
- Branches: `feat/…`, `fix/…`, `docs/…`, `spike/…`.
- Commits: Conventional Commits em português.
- PR: título claro, link do issue, checklist (testes, docs, ADR, permissões, PIN em log?).
- Labels: `spike`, `feature`, `bug`, `security`, `docs`, `v1`, `v2`.

## Impondo regras (CLAUDE.md é orientação, não bloqueio)
Para barrar ações de verdade, use **permissões/hooks** do Claude Code e o **CI**. Exemplo de `.claude/settings.json` (confirme a sintaxe atual na documentação do Claude Code antes de usar):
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

## Prompt de revisão de segurança (modelo)
> Revise esta mudança como auditor de segurança do Kid Launcher. Verifique: PIN em log/estado/backup; permissões novas; caminhos para a criança chegar a Settings/Appstore; comportamento se o serviço morrer, o relógio mudar ou o armazenamento corromper; dependências novas. Liste achados por gravidade, com arquivo e linha, e diga o que NÃO conseguiu verificar.

## Armadilhas conhecidas com IA
- Inventar APIs ou comportamentos do Fire OS: exigir evidência ou "NÃO VERIFICADO".
- Adicionar dependências ou permissões "por conveniência".
- Colocar lógica de tempo fora do motor.
- Testes que só confirmam o que o código já faz (revise se o teste vem do requisito).
- Docs desatualizadas depois de uma mudança de decisão.
