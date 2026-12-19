# Desenvolvedores

Quem trabalha com IA neste projeto e se usa testes de tela. Este arquivo não contém e-mail: a identificação fica em `desenvolvedores.local.md`, que não vai para o git.

Neste projeto, "teste de tela" é o teste de UI do Compose rodado no emulador Android TV API 28 (`./gradlew connectedDebugAndroidTest`). Ver `doc/testes.md`.

## Regras

- Padrão: não usa. Quem não está na tabela, ou está com "não", trabalha sem testes de tela: a IA não roda teste instrumentado, não sobe emulador e não sugere instalar nada.
- Para passar a usar, o próprio desenvolvedor pede à IA. A IA atualiza a linha com data e registra a decisão em `decisoes.md`, no commit da tarefa.
- Mesmo para quem usa, teste de tela automático só roda se o `AGENTS.md` estiver com "Testes de tela automáticos: habilitado". Hoje está desabilitado: roda só a pedido.
- Arquivos de teste de tela são mantidos por todos.
- O apelido fica no repositório público. Exceção à regra 5 do `AGENTS.md` aceita pelo dono (ADR-016).

## Cadastro

| Apelido  | Usa testes de tela | Desde      | Origem        |
| -------- | ------------------ | ---------- | ------------- |
| leonardo | sim                | 2026-12-18 | Desenvolvedor |
