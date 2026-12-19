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
