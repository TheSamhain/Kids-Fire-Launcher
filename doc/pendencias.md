# Pendências

## Marcos
- [ ] **M0 — Spikes**: ambiente, Spike 1 (fiscal), Spike 2 (reprodução); ADRs atualizadas.
- [ ] **M1 — Motor**: `:core-policy` com regras de janela, limite, por app, precedência e testes dos cenários de `requisitos.md`.
- [ ] **M2 — Fiscal + menu + PIN**: wake/boot → Moonfin, Home/Voltar → menu, bloqueio básico, PIN e tela de configurações.
- [ ] **M3 — Limites por app** na configuração e no enforcement.
- [ ] **M4 — Prorrogação** (automática conforme Spike 2; manual por PIN) e aviso prévio.
- [ ] **Release v1**: só quando M0–M4 estiverem prontos; entre marcos, o stick deve continuar utilizável.
- [ ] **v2**: visual infantil, animações, som, refino do bloqueio.

## Decisões em aberto
- [ ] Nome do projeto e ID do pacote (ADR-014).
- [ ] Gesto oculto para abrir a configuração do adulto.
- [ ] PIN de 6 dígitos (proposta) ou 4.
- [ ] Antecedência padrão do aviso prévio (proposta: 5 min).
- [ ] Prorrogação manual: valor padrão de N e expiração do crédito.
- [ ] Contar reprodução ativa ou primeiro plano (depende do Spike 2).
- [ ] Retenção do log de uso e conteúdo do backup (sem PIN).
- [ ] Fuso horário: usar o do dispositivo (proposta).

## Configuração de IA (ADR-016)
- [ ] Incluir o teste do hook (`.claude/hooks/__tests__/bloquear-commit.test.sh`) numa verificação automática (CI ou Gradle task leve), sem disparar emulador. Dono: leonardo
- [x] O hook depende de `jq` na máquina; documentar no setup. Resolvido em 2026-12-19 (KAN-1): `jq` listado no setup de `doc/desenvolvimento.md`.
- [x] Registrar no `AGENTS.md` o prefixo do quadro do Jira quando ele for criado (ADR-018). Dono: leonardo. Resolvido em 2026-12-19: prefixo KAN registrado no `AGENTS.md`, no checklist do revisor, no subagente e na skill.
- [x] Criar `doc/desenvolvimento.md` (setup, comandos, gate do git) previsto no modelo geral. Resolvido em 2026-12-19 (KAN-1): criado com setup, clone, comandos, emulador, deploy no stick e variáveis de ambiente.
- [ ] Definir a assinatura de release: onde fica o keystore (fora do repositório) e de onde vem a senha. Dono: leonardo
- [ ] Conferir no stick os passos de menu para ativar a depuração ADB no Fire OS 7.7.1.8 e atualizar `doc/desenvolvimento.md` (hoje NÃO VERIFICADO). Dono: leonardo
- [ ] Criar o módulo `:core-policy` em `settings.gradle.kts` (hoje só existe `:app`). Dono: leonardo
- [ ] Commit inicial (7a74111) foi feito fora do fluxo do revisor e pegou um estado intermediário da configuração de IA; a branch `chore/configuracao-ia` completa a adaptação. Dono: leonardo
- [ ] Diferenças em relação ao modelo geral, registradas por não reorganizar: pasta `doc/` (não `docs/`), ADRs em vez de lista datada em `decisoes.md`, `CLAUDE.md` com instruções extras além de `@AGENTS.md`. Dono: leonardo

## Riscos monitorados
- Atualização do Fire OS quebrar o fiscal.
- Piscar do launcher da Amazon incomodar a criança.
- Apps (Disney+, YouTube) não exporem dados de reprodução.
- Bug de relógio ou persistência bloqueando a TV por engano.

## Ideias futuras
- Integração com Spotify (música fora das restrições).
- Refinos da tela de bloqueio (animações, som).
- Relatório de uso mais completo.

## Como usar este arquivo
A IA atualiza esta lista ao fim de cada tarefa (itens novos, concluídos, riscos). O dono decide prioridades.
Item resolvido vira `[x]` com o que foi feito e a data no fim da linha, no commit da tarefa que o resolveu. No **commit seguinte** ele é removido (o histórico fica no git). Item aberto `[ ]` nunca é apagado sem passar por `[x]` (ADR-019).
