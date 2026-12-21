# Kid Launcher — instruções para agentes de IA

> Nome provisório. Este arquivo é a fonte única de instruções para qualquer agente (Claude Code, Codex, Cursor etc.). Mantenha abaixo de 200 linhas; detalhes ficam em `doc/`.

## O que é este projeto
App Android TV (Kotlin) para um **Fire TV Stick 3ª geração (Fire OS 7.7.1.8, base Android 9 / API 28)** instalado na TV do quarto de uma criança que ainda não sabe ler. Ele:
- abre o Wholphin (app principal) ao ligar/acordar o stick;
- mostra um menu simples com os apps liberados (hoje: Wholphin, Moonfin, Disney+, YouTube), sem anúncios da Amazon;
- aplica restrições de horário e de tempo de uso (geral e por app), com prorrogação;
- tem tela de configurações protegida por PIN para o adulto.

O repositório é **público**. A segurança não pode depender de segredo.

Testes de tela automáticos: desabilitado
(Chave do projeto. Valores: habilitado | desabilitado. "Teste de tela" aqui = Compose UI test no emulador, `connectedDebugAndroidTest`. ADR-016.)

## Início de sessão
1. Rodar `scripts/ia/status.sh` e usar a linha de saída (desenvolvedor e testes de tela). Ela nunca traz e-mail.
2. Ler `doc/decisoes.md`, `doc/restricoes.md` e `doc/pendencias.md`.
3. Ler o doc da área da tarefa (lista abaixo).

## Quem é o dono (muda como você trabalha)
- Dev experiente em JS/TS/React Native/Expo. **Nunca programou em Kotlin.** O código será escrito quase todo por IA, mas o dono precisa **entender** o que foi feito.
- Responda e documente (docs, issues, PRs, commits) em **português (pt-BR)**. As regras de idioma do código estão em "Idioma e comentários".
- Ao explicar Kotlin/Android, relacione com equivalentes de JS/React (`doc/guia-kotlin-para-dev-js.md`).
- Não presuma. Sobre o Fire OS, se não há evidência, diga **"NÃO VERIFICADO"** e proponha como verificar no aparelho.

## Leia antes de agir
- `doc/visao-geral.md`: objetivo, usuária, não-objetivos
- `doc/requisitos.md`: requisitos e cenários de aceite
- `doc/arquitetura.md`: módulos e fluxos
- `doc/decisoes.md`: ADRs (o que já foi decidido e por quê)
- `doc/restricoes.md`: proibições e limites do dispositivo
- `doc/seguranca.md`: modelo de ameaças e PIN
- `doc/testes.md`: estratégia e cenários de teste
- `doc/spikes.md`: protótipos de validação (Fase 0)
- `doc/pendencias.md`: backlog e perguntas em aberto
- `doc/erros.md`: erros conhecidos e como relatar
- `doc/fluxo-de-trabalho.md`: como a IA atua neste repo
- `doc/desenvolvimento.md`: setup da máquina, clone, comandos, emulador e deploy no stick
- `doc/ia/revisor.md`: checklist único do revisor (commit + segurança)
- `doc/desenvolvedores.md`: quem usa testes de tela (sem e-mail)

## Estado atual
**Fase 0 — Spikes.** Antes de construir o app, valide as duas hipóteses de maior risco (`doc/spikes.md`). Não implemente funcionalidades finais antes de o resultado dos spikes estar registrado.

## Stack
- Kotlin, Jetpack Compose for TV (`androidx.tv`), Gradle Kotlin DSL com version catalog.
- minSdk 28. Hardware modesto: evite trabalho pesado e alocações no caminho de eventos.
- Persistência: DataStore (config) e arquivo/Room (log de uso). Sem rede.
- Módulos: `:core-policy` (Kotlin puro, JVM) e `:app` (Android). Veja `doc/arquitetura.md`.
- Pacote/ID: `com.leonoro.kidsfirelauncher` (ADR-017). Nome do app ainda provisório (ADR-014).

## Comandos (confirmar e ajustar quando o projeto existir)
- Testes unitários: `./gradlew test` (rápido: `./gradlew :core-policy:test`)
- Lint/estilo: `./gradlew lint` e, quando configurados, `ktlintCheck detekt`
- Build debug: `./gradlew assembleDebug`
- Testes instrumentados: `./gradlew connectedDebugAndroidTest`
- Instalar no stick: `adb connect <IP>:5555` → `adb install -r app/build/outputs/apk/debug/app-debug.apk`
- Logs: `adb logcat -s KidLauncher`
- Status da sessão: `bash scripts/ia/status.sh`
- Teste do hook do Claude Code: `bash .claude/hooks/__tests__/bloquear-commit.test.sh` (rodar sempre que tocar `.claude/hooks/`)

## Regras invioláveis
1. **Motor de política puro**: `:core-policy` não importa `android.*` e recebe o tempo por uma interface `Clock`. Nunca chame `System.currentTimeMillis()` ou `LocalTime.now()` direto no motor.
2. **Sem permissão `INTERNET`** no manifest. Mudar permissões exige ADR + aprovação do dono.
3. **Sem dependência nova** sem justificativa, versão fixada e aprovação do dono.
4. **PIN**: nunca em texto claro, nunca em log, nunca em backup exportado (`doc/seguranca.md`).
5. **Nunca commitar**: keystores, senhas, tokens, IPs, nomes de pessoas, dados pessoais ou da família.
6. **Todo código do motor tem teste** (teste primeiro). Mudou regra de negócio → atualize `doc/requisitos.md` e os testes.
7. **Modo de falha**: erro interno → falha aberta (Home da Amazon); relógio inválido ou regra ambígua → falha fechada (bloqueia). ADR-007.
8. **Telas vistas pela criança não dependem de leitura**: ícones, cores, cards grandes, navegação por D-pad.
9. **Sem exploits, root, Device Owner ou APIs ocultas.** Só permissões que o ADB comum concede, documentadas em `doc/restricoes.md`.
10. **Não afirme comportamento do Fire OS sem evidência** (spike, logcat, aparelho). Marque "NÃO VERIFICADO".

## Idioma e comentários (regra fixa)
- **Código 100% em inglês**: classes, funções, variáveis, constantes, pacotes, nomes de arquivos, **nomes de testes**, mensagens de log e de exceção, chaves e nomes de recursos (ex.: `block_screen_title`).
- **Português só no que o usuário vê**: textos de UI, alertas, toasts, mensagens ao adulto e `contentDescription`. Sempre em recursos (`res/values/strings.xml`, pt-BR), nunca como literal solto no código.
- **Todo comentário em português**, inclusive KDoc, `TODO` e comentários de teste. Explique o "porquê", não repita o código.
- **Todo teste leva comentários em português** dizendo **o que** verifica e **por que** importa (requisito, cenário ou risco). Formato e exemplo em `doc/testes.md`.
- Commits, issues, PRs e `doc/` seguem em português.

## Modelos por papel
- Claude Code: desenvolvimento, revisão e planejamento com **Opus**; buscas e localização de arquivos com **Haiku**.
- Revisor: `.claude/agents/revisor-commit.md` (`model: opus`). Revisar a escolha a cada troca de versão dos modelos.

## Testes (regras de processo)
- Toda alteração tem teste automatizado. Feature nova tem teste. Bug: teste que falha antes, passa depois (prova vai na delegação ao revisor).
- Nunca remover teste. Alterar teste existente só com permissão explícita do dono.
- Teste nunca é contornado para passar (`doc/restricoes.md` §7): sem `@Ignore`, `assumeTrue`, asserção removida, timeout aumentado ou valor esperado trocado sem aprovação registrada.
- Teste de tela muda só junto com a alteração da tela que o gerou.
- Sem pedido, a IA roda só testes de JVM (`./gradlew test`). Teste instrumentado/emulador só a pedido de quem está como "sim" em `doc/desenvolvedores.md`. Nenhuma automação dispara emulador ou build de teste.

## Fluxo de commit
- **Branch nova só a partir da `main`** (atualizada). Se já houver uma branch de tarefa ativa, a IA continua nela, sem criar outra (ADR-022). Tipos: `feat/…`, `fix/…`, `docs/…`, `chore/…`, `spike/…`. **Formato `tipo/ticket/descricao`**, com a chave em maiúsculas: `feat/KAN-12/janela-geral` (ADR-021, para a integração Jira–GitHub). Sem ticket: `tipo/descricao-curta`.
- **O implementador nunca commita.** Depois de `git add` só dos arquivos da tarefa, pedir revisão com `/revisar` (Claude Code) ou em sessão separada seguindo `doc/ia/revisor.md`.
- Só o revisor roda `scripts/ia/aprovar.sh` e `scripts/ia/commit.sh`. O gate `.githooks/pre-commit` bloqueia commit sem aprovação (ative no clone: `git config core.hooksPath .githooks && git config ia.gate true`).
- Mensagem: `tipo(Escopo): descrição no particípio`, em português, escopo com 4+ caracteres (ex.: `feat(core-policy): adicionada janela geral`).
- **Ticket do Jira é opcional** (ADR-018). Quando o dono passar um ticket na tarefa, a mensagem leva a linha `Jira: KAN-<número>` logo abaixo do título (prefixo do quadro: **KAN**), e **ao terminar a tarefa a IA já chama o revisor** (`revisor-commit`, mesmo fluxo do `/revisar`), sem esperar novo pedido. Sem ticket, a revisão só roda com `/revisar` ou pedido explícito.
- Push e PR só a pedido do dono.

## Como trabalhar
- **Planeje antes de codar** em mudanças no `core-policy`, segurança ou enforcement; mostre o plano e espere aprovação.
- Ao terminar uma tarefa, responda neste formato:
  1. **O que mudou** (arquivos e resumo);
  2. **Por quê** (decisão e alternativas descartadas);
  3. **Como verificar** (testes e passos no aparelho);
  4. **Riscos/pendências** (e atualize `doc/pendencias.md`; itens `[x]` herdados saem no commit seguinte, ADR-019);
  5. **Docs atualizadas** (ou "nenhuma, porque…").
- Nunca rode `adb` no aparelho real, faça push ou altere `main` sem pedido explícito do dono.
- Se uma decisão mudar, registre uma nova ADR em `doc/decisoes.md` em vez de editar em silêncio.

## Definição de pronto
- `./gradlew test` passa e o lint está limpo.
- Comportamento relevante verificado no emulador Android TV (API 28) e, se tocar enforcement/boot/Home, **no stick real**.
- Docs e ADRs atualizados; nenhum segredo, log de PIN ou permissão nova sem ADR.
- Código em inglês, comentários em português e testes comentados com **o quê** e **por quê** (regra de idioma acima).

## Quando parar e perguntar
- Requisito ambíguo ou conflitante.
- Algo exige nova permissão, nova dependência, ou contradiz uma ADR.
- Um spike falhou ou o Fire OS se comportou de forma inesperada.
