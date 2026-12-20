# Pendências

## Marcos
- [ ] **M0 — Spikes**: ambiente, Spike 1 (fiscal), Spike 2 (reprodução); ADRs atualizadas. Ambiente (Spike 0) aprovado e Spike 1 aceito (ADR-002) em 2026-12-19; Spike 2 feito em 2026-12-19 em Wholphin, YouTube e Disney+ (Moonfin pendente); falta decidir ADR-008/009.
- [ ] **M1 — Motor**: `:core-policy` com regras de janela, limite, por app, precedência e testes dos cenários de `requisitos.md`.
- [ ] **M2 — Fiscal + menu + PIN**: wake/boot → Wholphin, Home/Voltar → menu, bloqueio básico, PIN e tela de configurações.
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
- [ ] Confirmar na documentação da Atlassian se a integração Jira–GitHub exige a chave do ticket em maiúsculas no nome da branch (ADR-020, hoje NÃO VERIFICADO). Dono: leonardo
- [ ] O manifest tem `android:allowBackup="true"` (padrão do template). Antes de o PIN existir, decidir entre desligar o backup ou excluir os dados do PIN (`doc/seguranca.md`, regra 4). Dono: leonardo
- [ ] Rodar no emulador os testes de tela da tela inicial provisória (`HomeScreenTest`, `connectedDebugAndroidTest`). Dono: leonardo
- [ ] Definir a assinatura de release: onde fica o keystore (fora do repositório) e de onde vem a senha. Dono: leonardo
- [ ] Criar o módulo `:core-policy` em `settings.gradle.kts` (hoje só existe `:app`). Dono: leonardo
- [x] Executar o Spike 2 no stick em Wholphin, YouTube e Disney+. Dono: leonardo — leitura aprovada nos 3 apps, registrada em `spikes.md` (2026-12-19)
- [ ] Spike 2: testar o Moonfin (pulado em 2026-12-19). Dono: leonardo
- [ ] Decidir ADR-008 (contar reprodução ou primeiro plano) e ADR-009 (prorrogação automática) com os dados do Spike 2: autoplay do Disney+ emenda episódios na mesma sessão e o avanço pausa no YouTube/Disney+. Dono: leonardo
- [ ] Spike 2: o logd do Fire OS descarta linhas do nosso app (marcas e snapshots faltando). Investigar antes de depender do log para diagnóstico. Dono: leonardo
- [ ] Conferir com o controle real o Voltar na raiz do Moonfin e o botão de ligar/acordar (Spike 1 usou `input keyevent`). Dono: leonardo
- [ ] Spike 1: o force-stop do app remove o serviço de acessibilidade da lista e ele não volta sozinho. Decidir como o adulto percebe e reativa (ex.: aviso na tela de configurações) antes do M2. Dono: leonardo
- [ ] Spike 1: redirecionamento levou ~4,8 s em 3 de 8 casos medidos (Home da Amazon visível). Investigar antes do M2 (RF-04). Dono: leonardo
- [ ] Investigar os 2 reboots da 1ª ativação do serviço por adb no Spike 1 (RescueParty do Fire OS ativo, com escalada até reset de fábrica). Até lá, evitar ativar e desativar o serviço repetidas vezes. Dono: leonardo
- [ ] O manifest mesclado já traz, por dependências transitivas, `ACCESS_NETWORK_STATE` (de `androidx.media3`, puxada pelo `tv-material`) e `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` (do `androidx.core`, interna ao app). Não é `INTERNET`, mas não está documentado: decidir se remove com `tools:node="remove"` ou registra em `restricoes.md`. Visto em 2026-12-19. Dono: leonardo
- [ ] Commit inicial (7a74111) foi feito fora do fluxo do revisor e pegou um estado intermediário da configuração de IA; a branch `chore/KAN-1-configuracao-ia` completa a adaptação. Dono: leonardo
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
