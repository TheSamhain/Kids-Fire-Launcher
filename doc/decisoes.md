# Decisões (ADRs)

Formato: **Contexto → Decisão → Consequências**. Estados: *aceita*, *proposta* (aguarda validação) ou *substituída*. Nunca edite uma ADR aceita em silêncio: crie uma nova que a substitua.

## ADR-001 — Kotlin nativo com Compose for TV · *aceita*
**Contexto:** o dono vem de React Native, mas o núcleo do projeto usa serviços de sistema Android (acessibilidade, mídia, boot).
**Decisão:** app nativo em Kotlin, UI em Compose for TV.
**Consequências:** acesso direto às APIs necessárias; curva de aprendizado do dono mitigada por `guia-kotlin-para-dev-js.md` e testes legíveis.

## ADR-002 — Fiscal por serviço de acessibilidade, sem trocar o launcher da Amazon · *aceita (Spike 1, 2026-12-19)*
**Contexto:** launchers customizados foram bloqueados em versões do Fire OS 7 e existe um método de privilégios de sistema que é exploit e pode não valer para a 7.7.1.8.
**Decisão:** não substituir o launcher. Um `AccessibilityService` observa o primeiro plano e redireciona ao menu do app. Exploits ficam fora do projeto.
**Consequências:** pode haver piscar da tela da Amazon; depende de o serviço funcionar no aparelho; atualizações do Fire OS podem quebrar o comportamento.
**Resultado do Spike 1 (aceita pelo dono em 2026-12-19, com ressalvas):** o serviço vê o primeiro plano, reconhece o launcher, recebe `SCREEN_ON/OFF`, redireciona sem loop e sobrevive ao reboot. Ressalvas: redirecionamento de 0,1 a 4,8 s (Home da Amazon visível nesse tempo); force-stop remove o serviço da lista até nova ativação; ao acordar o Fire OS volta ao último app, então o RF-01 reage a `SCREEN_ON`; causa dos 2 reboots da 1ª ativação não verificada. Detalhes em `spikes.md`.

## ADR-003 — Sem permissão INTERNET · *aceita*
**Decisão:** o app não pede rede. Repositório público permite a qualquer pessoa verificar isso no manifest.
**Consequências:** sem controle remoto nem telemetria; hora vem do sistema.

## ADR-004 — Motor de política puro com relógio injetado · *aceita*
**Decisão:** toda regra de tempo vive em `:core-policy`, sem `android.*`, com `Clock` injetado.
**Consequências:** testes rápidos e determinísticos; o dono valida o comportamento lendo testes.

## ADR-005 — Modelo de regras de tempo · *aceita*
**Decisão:** janela opcional (início e fim independentes, 00:01–23:59, fim > início, sem atravessar a meia-noite) + limite diário opcional; virada do dia à 00:00; regras gerais e por app com a mesma estrutura.
**Consequências:** não há janelas noturnas (ex.: 22:00–06:00); simples de explicar e testar.

## ADR-006 — Regra mais restritiva vence; tempo de app consome o geral; menu não conta · *aceita*

## ADR-007 — Modo de falha · *aceita*
**Decisão:** erro interno (crash, serviço morto) → **falha aberta** (aparece a Home da Amazon: incômoda, mas inofensiva). Relógio inválido ou configuração ambígua → **falha fechada** (bloqueia).
**Consequências:** o pior caso de bug é a criança ver anúncios, não ficar trancada sem saída nem ganhar tempo ilimitado por relógio adulterado.

## ADR-008 — Critério de contagem de tempo · *substituída por ADR-025*
**Decisão provisória:** primeiro plano fora do menu. Migrar para "reprodução ativa" só se o Spike 2 mostrar leitura confiável nos 3 apps.

## ADR-009 — Prorrogação · *aceita; parte automática adiada pela ADR-025*
**Decisão:** automática (espera o fim do conteúdo se faltar ≤ X min) e manual por PIN. Configurável: vale para a janela? quais apps? Fallback se o Spike 2 falhar: tolerância fixa.

## ADR-010 — Repositório público, segurança sem obscuridade · *aceita*
**Decisão:** nenhuma proteção depende de o código ser secreto. PIN com hash e limitador; sem segredos no repositório.

## ADR-011 — UI infantil sem texto · *aceita*
**Decisão:** telas da criança usam ícones e cards grandes. Texto só na área do adulto. Refinos visuais, animações e som na v2.

## ADR-012 — Idioma · *substituída por ADR-015*
**Decisão:** documentação, commits e respostas em PT-BR; identificadores de código em inglês.

## ADR-013 — Sem exploits, root ou Device Owner · *aceita*
**Decisão:** apenas permissões concedíveis por ADB comum. Qualquer exceção exige nova ADR e aprovação explícita.

## ADR-014 — Nome e pacote · *pendente (pacote resolvido na ADR-017)*
Nome provisório "Kid Launcher". Definir nome e ID do pacote ao criar o projeto e atualizar `AGENTS.md`.

## ADR-015 — Idioma do código e dos comentários · *aceita*
**Contexto:** a ADR-012 definia o idioma de forma ampla. O dono quer uma regra simples e verificável, e precisa entender a intenção do código sem dominar Kotlin.
**Decisão:**
- Código 100% em inglês: identificadores, nomes de arquivos, nomes de testes, mensagens de log e de exceção, nomes de recursos.
- Português apenas no que é exibido ao usuário (UI, alertas, toasts, mensagens ao adulto), sempre em recursos `strings.xml` pt-BR.
- Todo comentário em português, incluindo KDoc, `TODO` e comentários de testes.
- Todo teste explica, em comentários, o que verifica e por quê.
- Documentação, commits, issues e PRs seguem em português.
**Consequências:** segue a convenção do ecossistema Kotlin/Android; os comentários em português servem de ponte para o dono ler o código; textos de UI ficam separados da lógica, o que facilita revisão e eventual tradução.

## ADR-016 — Configuração de agentes de IA (modelo geral adaptado) · *aceita (regra de ticket substituída pela ADR-018; branch por tarefa substituída pela ADR-022)*
**Contexto:** o dono adotou o modelo de configuração de IA (geral + mobile Expo) usado em outros projetos. Ele foi escrito para projetos com Jira, `docs/`, Node, Jest e Maestro, e este é um app Kotlin/Android TV pessoal, sem remoto ainda. Entrevista feita em 2026-12-18.
**Decisão:**
- `AGENTS.md` continua a fonte única. Ponteiros: `CLAUDE.md` (Claude Code, a única ferramenta usada) e `.cursor/rules/agents.mdc`, mantido para uso futuro.
- **Sem ticket**: mensagem `tipo(Escopo): descrição no particípio`, sem linha `Jira:`. `aprovar.sh` recebe só o título.
- **Pasta `doc/`** mantida (não renomeada para `docs/`). Formato de ADRs mantido em vez da lista datada do modelo; regras de processo datadas ficam em `restricoes.md` §7.
- **Fluxo de commit**: uma branch por tarefa; o implementador faz `git add` e chama `/revisar`; o subagente `revisor-commit` aprova e commita via `scripts/ia/`. Gate do git (`core.hooksPath .githooks`, `ia.gate true`) neste clone. Push e PR só a pedido do dono.
- **Revisor único**: `doc/ia/revisor.md` junta o checklist do modelo com a revisão de segurança (PIN, manifest, permissões, motor puro, idioma).
- **Hook do Claude Code em bash + jq** (`.claude/hooks/bloquear-commit.sh`), no lugar da versão em Node, para não exigir Node num projeto Kotlin. Sem jq, o hook avisa e libera; o gate do git continua.
- **Testes de tela** = Compose UI test no emulador Android TV API 28 (`connectedDebugAndroidTest`). Chave do projeto: **desabilitado**. O Maestro do modelo mobile não é usado (suporte a Android TV NÃO VERIFICADO).
- **Modelos por papel (Claude Code)**: desenvolvimento, revisão e planejamento com Opus; buscas simples com Haiku. Revisor: `model: opus` em `.claude/agents/revisor-commit.md`.
- **Exceção à regra 5**: o apelido `leonardo` em `doc/desenvolvedores.md` é versionado, por escolha do dono. E-mail nunca: fica em `doc/desenvolvedores.local.md`, ignorado pelo git.
**Consequências:** o processo funciona sem Jira, Node ou remoto. A conformidade de Conventional Commits muda de `feat:` para `feat(escopo):`. Testes do hook rodam por script bash, fora do `./gradlew test` (pendência).

## ADR-017 — ID do pacote mantido · *aceita*
**Contexto:** o projeto foi criado com o ID `com.leonoro.kidsfirelauncher`, que contém o handle público do dono.
**Decisão:** manter o ID. O dono aceita o handle no repositório público como exceção à regra 5 do `AGENTS.md`. O nome do app continua provisório (ADR-014).

## ADR-018 — Ticket do Jira opcional e revisão automática · *aceita*
**Contexto:** a ADR-016 definiu "sem ticket". Em 2026-12-19 o dono decidiu criar um quadro no Jira para o projeto. O prefixo ainda não existe.
**Decisão:**
- O ticket é **opcional**. Quando o dono passa um ticket na tarefa, a mensagem de commit leva `Jira: <TICKET>` na linha logo abaixo do título, sem linha em branco (formato do modelo geral, seção 5.3).
- Tarefa com ticket: ao terminar, a IA **chama o revisor automaticamente** (subagente `revisor-commit`, com a delegação do `/revisar`). O ticket informado conta como pedido de revisão e commit.
- Tarefa sem ticket: segue a ADR-016 (revisão só com `/revisar` ou pedido explícito; mensagem sem linha `Jira:`).
- `aprovar.sh` continua recebendo só o título; o ticket vai na mensagem.
**Consequências:** a IA nunca inventa ticket. O revisor reprova se a delegação tiver ticket e a mensagem não tiver a linha `Jira:` correspondente, ou o contrário. Quando o prefixo existir, registrá-lo no `AGENTS.md`.

## ADR-019 — Pendências concluídas saem no commit seguinte · *aceita*
**Contexto:** o modelo geral (seção 6) diz que `pendencias.md` "nunca diminui nem é apagada": item resolvido fica `[x]` para sempre. O dono prefere a lista enxuta; o histórico já fica no git. Decidido em 2026-12-19 (KAN-1).
**Decisão:** sobrepõe a regra do modelo geral, seção 6, para `doc/pendencias.md` (sobreposição permitida pela seção 4.5 do modelo).
- Item concluído é marcado `[x]` com o que foi feito e a data, no commit da tarefa que o resolveu.
- No **próximo commit** (de qualquer tarefa), todo item que já estava `[x]` no `HEAD` é removido.
- Item aberto (`[ ]`) continua não podendo ser apagado: só sai depois de passar por `[x]`.
**Consequências:** o histórico de cada pendência fica no git (`git log -p doc/pendencias.md`). O revisor reprova a remoção de item que não estava `[x]` no `HEAD`, e reprova commit que deixa no arquivo um `[x]` herdado do `HEAD`.

## ADR-020 — Ticket do Jira no nome da branch · *aceita (formato substituído pela ADR-021)*
**Contexto:** o dono quer integrar o Jira (quadro KAN) ao GitHub no futuro. A integração liga branches, commits e PRs ao ticket pela chave no nome. Decidido em 2026-12-19.
**Decisão:**
- Sempre que houver ticket, a branch se chama `tipo/KAN-<número>-descricao-curta`, com a chave **em maiúsculas** logo após o tipo (ex.: `feat/KAN-12-janela-geral`). Sem ticket: `tipo/descricao-curta`.
- Branch local criada sem a chave é renomeada (`git branch -m`) antes do primeiro push. Branch já publicada não é renomeada sem perguntar ao dono.
- A linha `Jira: KAN-<número>` da mensagem de commit (ADR-018) continua obrigatória quando houver ticket; branch e commit levam a mesma chave.
**Consequências:** o revisor reprova tarefa com ticket em branch sem a chave, salvo branch anterior ao ticket explicada na delegação. A exigência de maiúsculas pela integração é **NÃO VERIFICADO** (pendência). A branch desta tarefa foi renomeada de `docs/kan-1-desenvolvimento` para `docs/KAN-1-desenvolvimento`; `chore/configuracao-ia` é anterior ao quadro e fica como está.
**Atualização (2026-12-19):** a pedido do dono, `chore/configuracao-ia` também foi renomeada, para `chore/KAN-1-configuracao-ia` (nunca publicada). O commit 618e73b continua sem a linha `Jira:`, porque foi feito antes de o quadro existir.

## ADR-021 — Formato de branch `tipo/ticket/descricao` · *aceita*
**Contexto:** a ADR-020 definiu `tipo/KAN-<número>-descricao`. Em 2026-12-19 o dono preferiu separar o ticket da descrição por barra.
**Decisão:** com ticket, a branch se chama `tipo/KAN-<número>/descricao-curta`, com a chave em maiúsculas (ex.: `feat/KAN-12/janela-geral`). Sem ticket, continua `tipo/descricao-curta`. O restante da ADR-020 vale: renomear branch local antes do primeiro push, não renomear branch publicada sem perguntar, e a mesma chave na linha `Jira:` do commit.
**Consequências:** o revisor passa a exigir esse formato em tarefas com ticket. Branches já integradas no formato antigo (`docs/KAN-1-desenvolvimento`, `chore/KAN-1-configuracao-ia`) foram apagadas depois do merge e não precisam de ajuste. Atenção do git: não pode existir ao mesmo tempo uma branch `feat/KAN-12` e outra `feat/KAN-12/algo`; por isso o formato sempre leva a descrição. Reconhecimento da chave pela integração Jira–GitHub nesse formato: **NÃO VERIFICADO** (mesma pendência da ADR-020).

## ADR-022 — Não criar branch nova com uma branch de tarefa ativa · *aceita*
**Contexto:** o modelo geral pede uma branch por tarefa. O dono prefere agrupar tarefas pequenas na branch que já está aberta e integrar de uma vez. Decidido em 2026-12-19 (KAN-1).
**Decisão:** sobrepõe a parte "uma branch por tarefa" da ADR-016 (Fluxo de commit) e a regra equivalente do modelo geral (seção 5.1, passo 1).
- A IA só cria branch nova quando estiver na `main`, sempre a partir da `main` atualizada e no formato da ADR-021.
- Se já estiver numa branch de tarefa, continua nela, mesmo que a tarefa nova seja diferente ou tenha outro tipo (ex.: `feat` numa branch `docs/…`). O revisor não reprova por isso.
- Cada tarefa continua tendo o próprio commit, com a própria mensagem e ticket.
**Consequências:** uma branch pode juntar commits de tipos diferentes; o nome da branch deixa de descrever todo o conteúdo. Para tarefas com tickets diferentes, o dono decide quando voltar à `main`.

## ADR-023 — JUnit 4 nos testes de JVM do `:app` · *aceita*
**Contexto:** o `:app` não tinha biblioteca de teste de JVM e a regra é teste primeiro. O Spike 1 (KAN-2) precisa testar a lógica de redirecionamento sem emulador. Aprovado pelo dono em 2026-12-19.
**Decisão:** `junit:junit:4.13.2` (versão fixada no catalog) como `testImplementation`. É o padrão dos templates Android e funciona com o runner já usado nos testes de tela.
**Consequências:** não entra no APK nem muda permissões. O futuro `:core-policy` deve usar a mesma biblioteca, salvo nova ADR.

## ADR-024 — Wholphin como app principal; Moonfin vira secundário · *aceita (lista fixa de 4 apps substituída pela ADR-028)*
**Contexto:** o RF-01 abria o Moonfin ao ligar/acordar. Em 2026-12-19 o dono decidiu trocar o app principal pelo Wholphin (pacote `com.github.damontecres.wholphin`, visto no `pm list packages` do stick).
**Decisão:** ao ligar/acordar abre o **Wholphin**; Voltar na tela inicial dele leva ao menu. O **Moonfin** continua instalado e no menu, como app secundário, com as mesmas regras de horário e tempo de Disney+ e YouTube. Menu da v1 com 4 apps.
**Consequências:** RF-01, RF-02, RF-03, cenários de aceite e roteiro manual passam a citar o Wholphin. O comportamento de Voltar na raiz e os dados de reprodução (Spike 2) precisam ser verificados também no Wholphin: **NÃO VERIFICADO**. Onde a ADR-008 fala em "3 apps", leia-se os 4 apps do menu.

## ADR-025 — Contar só reprodução; prorrogação automática adiada · *aceita*
**Contexto:** o Spike 2 (2026-12-19, `spikes.md`) leu estado, posição e duração de forma confiável no Wholphin, no YouTube e no Disney+; o Moonfin não foi testado. Achados: a tecla de avanço deixa YouTube e Disney+ em "pausado" (state 2); o Disney+ emenda o próximo episódio na mesma sessão, cerca de 1 min antes da duração (créditos), sem sinal de "fim".
**Decisão (dono, 2026-12-19):**
- Contagem (substitui a ADR-008): o tempo só conta enquanto um vídeo está **tocando** num app controlado (sessão de mídia em `PlaybackState.STATE_PLAYING`). Menu, navegação dentro do app e pausa não contam.
- Prorrogação automática (RF-13, parte da ADR-009): **adiada**. Por enquanto o app não espera o fim do episódio; ao acabar o tempo, bloqueia. A prorrogação manual por PIN (RF-14) continua.
**Consequências:**
- A criança pode navegar nos apps sem gastar tempo; o limite vale só para vídeo.
- Segundos de avanço (modo de arrastar a barra) não contam.
- O motor precisa receber "está tocando" do fiscal; o leitor de reprodução (`NotificationListenerService`) passa a fazer parte do enforcement.
- App sem sessão legível (Moonfin até ser testado) ou leitor desligado: conta por primeiro plano fora do menu, que é mais restritivo (dono, 2026-12-19).
- Buffering (6) e conectando (8) não contam (dono, 2026-12-19).
- Cenários 11–14 de `requisitos.md` ficam adiados junto com o RF-13.

## ADR-026 — Plugin Kotlin JVM no `:core-policy` · *aceita*
**Contexto:** a ADR-004 pede o motor em Kotlin puro, num módulo sem `android.*`. O `:app` compila Kotlin pelo suporte embutido do AGP 9, que não serve para um módulo JVM puro.
**Decisão:** o `:core-policy` usa o plugin `org.jetbrains.kotlin.jvm`, na **mesma versão do Kotlin já fixada** no catálogo (`kotlin = 2.2.10`). Não é biblioteca de runtime: só compila o módulo. Testes com JUnit 4.13.2 (ADR-023).
**Consequências:** nenhuma dependência nova no APK. Ao subir a versão do Kotlin, o plugin sobe junto. Feito em 2026-12-19 com o dono ausente, que pediu para trabalhar sozinho até a v1; por isso ficou *proposta* até ele confirmar. Aceita pelo dono em 2026-12-20.

## ADR-027 — Escolhas de implementação da v1 · *aceita; valores da prorrogação substituídos pela ADR-029*
**Contexto:** a v1 (M2–M4, KAN-5) foi implementada em 2026-12-19 com o dono ausente. Onde `requisitos.md` e `pendencias.md` tinham propostas, a v1 adotou a proposta para não travar; o dono confirma ou troca depois.
**Decisão:**
- **Persistência em SharedPreferences** com formato de texto próprio (`SettingsCodec`, `UsageCodec`), em vez de DataStore: evita dependência nova (regra 3) e o formato é testável na JVM. Configuração corrompida → regra impossível, que o motor bloqueia (falha fechada, ADR-007).
- **`android:allowBackup="false"`**: o hash do PIN e o uso não saem do aparelho por backup (regra 4).
- **Gesto oculto do adulto:** botão Menu (≡) do controle 3 vezes em até 2 s, no menu do app.
- **PIN de 6 dígitos**, PBKDF2WithHmacSHA256 com 60 000 iterações e salt de 16 bytes (a calibração no stick para < 500 ms ainda falta). Bloqueio após 5 erros: 30 s, dobrando a cada rodada, até 1 h; persistente e medido com relógio monotônico e de parede.
- **Aviso prévio padrão de 5 min**, mostrado como selo ⏳ no canto (`TYPE_ACCESSIBILITY_OVERLAY`, sem permissão de sobreposição), uma vez por app por período de aviso.
- **Prorrogação manual:** padrão de 15 min (opções 15/30/60; trocado pela ADR-029), o crédito vale para qualquer app liberado e **expira à meia-noite**. Relógio inválido bloqueia mesmo com crédito.
- **Fuso horário do aparelho.**
- **RF-05:** app com ícone na tela inicial e fora da lista liberada é tratado como proibido e leva ao menu. Settings, Appstore e configurações rápidas sempre levam ao menu.
- **Boot sem `RECEIVE_BOOT_COMPLETED`:** se o fiscal conecta com o aparelho ligado há menos de 3 min, age como se a tela tivesse acabado de ligar (RF-01).
- **Pausa de manutenção do fiscal:** 15 min pela configuração; pausa maior que 30 min é ignorada.
- **"Tocando" com velocidade 0 conta como pausado:** o YouTube informa estado 3 com velocidade 0 enquanto a criança só navega (visto no stick, 2026-12-19).
**Consequências:** nenhuma permissão nova e nenhuma dependência nova. Cada item pode virar *aceito* ou ser trocado pelo dono; trocar um valor é mudança pequena e testada. Aceita pelo dono em 2026-12-20, com a troca dos valores da prorrogação (ADR-029).

## ADR-028 — Lista dinâmica de apps · *aceita*
**Contexto:** o menu da v1 tinha 4 apps fixos no código (ADR-024). Em 2026-12-19 o dono pediu que o app sirva para qualquer Fire TV: a lista vem dos apps instalados, e o adulto escolhe quais liberar.
**Decisão (dono, 2026-12-19):**
- A configuração mostra uma **grade com todos os apps instalados** que têm ícone na tela inicial (TV e celular), com os **liberados primeiro** e os outros marcados com 🚫. Ficam de fora o nosso app, a Home da Amazon, as configurações e a Appstore.
- Clicar num app abre a tela dele: **aparece no menu** (sim/não), **abrir ao ligar** e a regra de horário e limite.
- **Primeira instalação: nenhum app liberado** e nenhum app inicial. O menu mostra uma instrução para o adulto.
- **App inicial:** a opção "abrir ao ligar" na tela do app; só um por vez; marcar também libera o app. Sem app marcado (ou com ele desligado), ligar ou acordar abre o nosso menu.
- **Contagem de app novo:** tempo inteiro em primeiro plano (ADR-025). Só Wholphin, Disney+ e YouTube, com leitura verificada no Spike 2, contam apenas reprodução.
- Para enxergar os apps no Android 11+ (Fire OS 8), o manifest declara `<queries>` por intent (MAIN + LAUNCHER/LEANBACK_LAUNCHER). Não é permissão.
**Consequências:** sai do código a lista fixa de apps e do app principal. App desinstalado some da grade e do menu, mas a regra dele fica guardada. Configuração gravada antes desta ADR continua sendo lida (chave `main` ausente = sem app inicial). Um app liberado que abre outros (ex.: navegador) fica sob responsabilidade do adulto.

## Modelo para novas ADRs
```
## ADR-0XX — Título · *proposta|aceita|substituída por ADR-0YY*
**Contexto:**
**Decisão:**
**Consequências:**
```

## ADR-029 — Prorrogação manual de 10 em 10 min · *aceita*
**Contexto:** a ADR-027 propôs a prorrogação manual com padrão de 15 min e opções 15/30/60. Ao aceitar a ADR-027 (2026-12-20, KAN-12), o dono trocou esses valores.
**Decisão (dono, 2026-12-20):** a prorrogação manual vai **de 10 em 10 min, de 10 a 60** (opções 10, 20, 30, 40, 50 e 60 na tela 🔑). O "padrão" da configuração também anda de 10 em 10, nessa faixa, e só define onde o foco começa. Padrão da primeira instalação: 10 min. O resto da ADR-027 continua (crédito para qualquer app liberado, expira à meia-noite).
**Consequências:** valor salvo antes (ex.: 15) é lido sem erro e mostrado como a opção mais próxima (15 → 20); o primeiro passo na configuração só o encaixa. O formato salvo não muda. Nenhuma permissão nem dependência nova.
