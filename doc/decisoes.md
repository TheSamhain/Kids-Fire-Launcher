# Decisões (ADRs)

Formato: **Contexto → Decisão → Consequências**. Estados: *aceita*, *proposta* (aguarda validação) ou *substituída*. Nunca edite uma ADR aceita em silêncio: crie uma nova que a substitua.

## ADR-001 — Kotlin nativo com Compose for TV · *aceita*
**Contexto:** o dono vem de React Native, mas o núcleo do projeto usa serviços de sistema Android (acessibilidade, mídia, boot).
**Decisão:** app nativo em Kotlin, UI em Compose for TV.
**Consequências:** acesso direto às APIs necessárias; curva de aprendizado do dono mitigada por `guia-kotlin-para-dev-js.md` e testes legíveis.

## ADR-002 — Fiscal por serviço de acessibilidade, sem trocar o launcher da Amazon · *proposta (Spike 1)*
**Contexto:** launchers customizados foram bloqueados em versões do Fire OS 7 e existe um método de privilégios de sistema que é exploit e pode não valer para a 7.7.1.8.
**Decisão:** não substituir o launcher. Um `AccessibilityService` observa o primeiro plano e redireciona ao menu do app. Exploits ficam fora do projeto.
**Consequências:** pode haver piscar da tela da Amazon; depende de o serviço funcionar no aparelho; atualizações do Fire OS podem quebrar o comportamento.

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

## ADR-008 — Critério de contagem de tempo · *proposta (Spike 2)*
**Decisão provisória:** primeiro plano fora do menu. Migrar para "reprodução ativa" só se o Spike 2 mostrar leitura confiável nos 3 apps.

## ADR-009 — Prorrogação · *aceita (detalhes dependem do Spike 2)*
**Decisão:** automática (espera o fim do conteúdo se faltar ≤ X min) e manual por PIN. Configurável: vale para a janela? quais apps? Fallback se o Spike 2 falhar: tolerância fixa.

## ADR-010 — Repositório público, segurança sem obscuridade · *aceita*
**Decisão:** nenhuma proteção depende de o código ser secreto. PIN com hash e limitador; sem segredos no repositório.

## ADR-011 — UI infantil sem texto · *aceita*
**Decisão:** telas da criança usam ícones e cards grandes. Texto só na área do adulto. Refinos visuais, animações e som na v2.

## ADR-012 — Idioma · *substituída por ADR-015*
**Decisão:** documentação, commits e respostas em PT-BR; identificadores de código em inglês.

## ADR-013 — Sem exploits, root ou Device Owner · *aceita*
**Decisão:** apenas permissões concedíveis por ADB comum. Qualquer exceção exige nova ADR e aprovação explícita.

## ADR-014 — Nome e pacote · *pendente*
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

## Modelo para novas ADRs
```
## ADR-0XX — Título · *proposta|aceita|substituída por ADR-0YY*
**Contexto:**
**Decisão:**
**Consequências:**
```
