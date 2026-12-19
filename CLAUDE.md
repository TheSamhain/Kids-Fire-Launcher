@AGENTS.md

# Instruções específicas do Claude Code

- Use **plan mode** em mudanças no `core-policy`, em PIN/segurança e nos serviços de enforcement. Apresente o plano em português e espere aprovação.
- Explique em linguagem de dev JS/TS (o dono não conhece Kotlin). Ao introduzir um conceito novo de Kotlin/Android, acrescente 1–2 linhas e, se for recorrente, proponha entrada em `doc/guia-kotlin-para-dev-js.md`.
- Antes de afirmar algo sobre o Fire OS, consulte `doc/restricoes.md` e `doc/spikes.md`. Se não estiver lá, trate como **NÃO VERIFICADO**.
- Não rode `adb`, `git push` nem comandos que alterem o aparelho ou o remoto sem pedido explícito.
- Teste primeiro: escreva ou ajuste o teste, veja falhar, implemente, veja passar.
- Ao tocar PIN, serviço de acessibilidade, manifest ou permissões, finalize listando o impacto em `doc/seguranca.md`.
- Mantenha este arquivo curto. Regras permanentes novas vão para `AGENTS.md` ou `doc/`.
- CLAUDE.md é orientação, não bloqueio. Exemplos de `permissions`/hooks para impor regras estão em `doc/fluxo-de-trabalho.md`.
