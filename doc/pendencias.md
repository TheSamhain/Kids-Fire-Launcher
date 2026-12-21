# Pendências

## Marcos
- [ ] **M0 — Spikes**: ambiente, Spike 1 (fiscal), Spike 2 (reprodução); ADRs atualizadas. Ambiente (Spike 0) aprovado e Spike 1 aceito (ADR-002) em 2026-12-19; Spike 2 feito em 2026-12-19 em Wholphin, YouTube e Disney+ (Moonfin pendente); ADR-025 aceita.
- [ ] **Release v1**: só quando M0–M4 estiverem prontos; entre marcos, o stick deve continuar utilizável. Funcional no stick como APK de debug; falta a assinatura de release (item abaixo) e fechar o M0 (Moonfin).
- [ ] **v2**: visual infantil, animações, som, refino do bloqueio.

## Decisões em aberto
- [x] Confirmar a ADR-026 (plugin Kotlin JVM no `:core-policy`, sem dependência de runtime). — aceita pelo dono (2026-12-20)
- [x] Confirmar a ADR-027 (escolhas da v1 feitas com o dono ausente: SharedPreferences, gesto Menu ×3, PIN 6, aviso 5 min, prorrogação 15 min com expiração à meia-noite, fuso do aparelho, boot por uptime). Dono: leonardo — aceita; prorrogação passou a 10 em 10 min, de 10 a 60 (ADR-029, KAN-12) (2026-12-20)
- [ ] Nome do projeto e ID do pacote (ADR-014).
- [ ] Retenção do log de uso e conteúdo do backup (sem PIN).

## Configuração de IA (ADR-016)
- [ ] Incluir o teste do hook (`.claude/hooks/__tests__/bloquear-commit.test.sh`) numa verificação automática (CI ou Gradle task leve), sem disparar emulador. Dono: leonardo
- [ ] Confirmar na documentação da Atlassian se a integração Jira–GitHub exige a chave do ticket em maiúsculas no nome da branch (ADR-020, hoje NÃO VERIFICADO). Dono: leonardo
- [ ] Rodar no emulador os testes de tela da tela inicial provisória (`HomeScreenTest`, `connectedDebugAndroidTest`). Dono: leonardo
- [ ] Definir a assinatura de release: onde fica o keystore (fora do repositório) e de onde vem a senha. Dono: leonardo
- [ ] Spike 2: testar o Moonfin (pulado em 2026-12-19). Dono: leonardo
- [ ] Spike 2: o logd do Fire OS descarta linhas do nosso app (marcas e snapshots faltando). Investigar antes de depender do log para diagnóstico. Dono: leonardo
- [ ] Conferir com o controle real o Voltar na raiz do Moonfin e o botão de ligar/acordar (Spike 1 usou `input keyevent`). Dono: leonardo
- [ ] Spike 1: redirecionamento levou ~4,8 s em 3 de 8 casos medidos (Home da Amazon visível). Investigar antes do M2 (RF-04). Dono: leonardo
- [ ] Investigar os 2 reboots da 1ª ativação do serviço por adb no Spike 1 (RescueParty do Fire OS ativo, com escalada até reset de fábrica). Até lá, evitar ativar e desativar o serviço repetidas vezes. Dono: leonardo
- [ ] O manifest mesclado já traz, por dependências transitivas, `ACCESS_NETWORK_STATE` (de `androidx.media3`, puxada pelo `tv-material`) e `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` (do `androidx.core`, interna ao app). Não é `INTERNET`, mas não está documentado: decidir se remove com `tools:node="remove"` ou registra em `restricoes.md`. Visto em 2026-12-19. Dono: leonardo
- [ ] Commit inicial (7a74111) foi feito fora do fluxo do revisor e pegou um estado intermediário da configuração de IA; a branch `chore/KAN-1-configuracao-ia` completa a adaptação. Dono: leonardo
- [ ] Diferenças em relação ao modelo geral, registradas por não reorganizar: pasta `doc/` (não `docs/`), ADRs em vez de lista datada em `decisoes.md`, `CLAUDE.md` com instruções extras além de `@AGENTS.md`. Dono: leonardo

- [ ] ERR-001: depois de `adb install -r`, o fiscal às vezes conecta sem receber eventos até ser reativado (às vezes 2 vezes). Investigar a causa; até lá, seguir `desenvolvimento.md` §5. Dono: leonardo
- [ ] ERR-002: depois de `pm clear`, o fiscal só voltou com reinício do stick. Dono: leonardo
- [ ] Calibrar as iterações do PBKDF2 no stick (alvo < 500 ms; v1 usa 60 000 sem medir). Dono: leonardo
- [ ] Ao desligar a tela, o log mostrou um `OpenApp` logo após o `SCREEN_OFF` (além do esperado ao acordar). Inofensivo no teste, mas a causa não foi vista; conferir com o controle real. Dono: leonardo
- [ ] Conferir no stick a tela de prorrogação com 6 opções (10 a 60) e o Sair abaixo; não instalado ainda (KAN-12). Dono: leonardo
- [ ] Não testado no stick na v1: relógio inválido (mudar a hora do aparelho), reinício no meio do dia (uso preservado) e contagem durante vídeo tocando por vários minutos (coberto por teste de JVM). Dono: leonardo
- [ ] A branch `spike/KAN-2/prototipos` recebeu os commits da v1 (KAN-5), conforme a ADR-022. Antes do PR, decidir se renomeia ou separa. Dono: leonardo
- [ ] O PIN de teste usado na verificação da v1 está no stick; trocar pelo PIN definitivo em Configurações → Trocar PIN. Dono: leonardo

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
