# Requisitos

Legenda de estado: **[DECIDIDO]** definido pelo dono · **[PROPOSTO]** sugerido, aguarda confirmação · **[SPIKE]** depende de validação em `spikes.md`.

## Escopo por versão
- **v1**: wake/boot → app inicial escolhido pelo adulto (hoje o Wholphin); menu com os apps liberados pelo adulto (lista dinâmica, ADR-028); PIN; janela de horário; limite diário geral; limites por app; prorrogação manual (a automática foi adiada, ADR-025).
- **v2**: melhorias visuais (mais infantil e amigável, animações, layout mais simples), principalmente na tela de bloqueio; som.
- **Futuro**: música (ex.: Spotify) fora das restrições; outras ideias em `pendencias.md`.

Ordem interna de construção da v1 em `pendencias.md` (marcos M0–M4).

## Requisitos funcionais

**RF-01 Abertura [DECIDIDO]** Quando o stick é ligado ou acordado (a criança aperta o botão de ligar do controle depois da logo da Amazon, inclusive após repouso), o app abre o app marcado como "abrir ao ligar" na configuração (ADR-028; no stick de casa, o Wholphin). Sem app marcado, abre o menu do app. Detecção: `SCREEN_ON` recebido pelo serviço; ao acordar o Fire OS volta ao último app, não à Home da Amazon (Spike 1). Pelo botão de ligar do controle real: NÃO VERIFICADO.

**RF-02 Home/Voltar [DECIDIDO]** Home em qualquer app, ou Voltar na tela inicial do Wholphin, leva ao menu do app (nunca à tela da Amazon). Viável pelo Spike 1 (Home e Voltar levam à Home da Amazon, que é redirecionada). Voltar no Moonfin: NÃO VERIFICADO.

**RF-03 Menu [DECIDIDO]** Cards grandes com a imagem de cada app liberado pelo adulto, com o app inicial primeiro e os outros em ordem alfabética (ADR-028). App sem tempo aparece apagado e com 🔒. Navegação por D-pad com foco bem visível. Sem texto obrigatório. Primeira instalação: nenhum app liberado e uma instrução para o adulto.

**RF-04 Sem anúncios da Amazon [DECIDIDO]** A criança não vê o launcher da Amazon em uso normal. Um piscar breve durante o redirecionamento é tolerado (ADR-002). Medido no Spike 1: de 0,1 a 4,8 s (pendência).

**RF-05 Apps fora da lista [PROPOSTO]** Apps não liberados (Settings, Appstore etc.) são redirecionados ao menu. Implementação da v1 (ADR-027): todo app com ícone na tela inicial e fora da lista liberada leva ao menu.

**RF-06 Configurações com PIN [DECIDIDO]** Acesso por gesto oculto de adulto (v1: botão Menu ≡ 3 vezes em 2 s, ADR-027) + PIN. Permite: trocar PIN; escolher apps liberados numa grade com todos os apps instalados, liberados primeiro e os outros com 🚫, e a tela de cada app com "aparece no menu", "abrir ao ligar" e a regra dele (ADR-028); configurar regras de tempo (geral e por app); configurar prorrogação; ver uso do dia [PROPOSTO]; exportar/importar configuração [PROPOSTO].

**RF-07 Regra de tempo geral [DECIDIDO]** Composta por:
- **Janela** opcional: início e/ou fim, cada um opcional. Valores entre 00:01 e 23:59; quando ambos existem, fim > início. A janela nunca atravessa a meia-noite.
- **Limite diário** opcional (duração).
- Pode haver só janela, só limite, só um dos lados da janela (ex.: "2 h por dia a partir das 08:00", "3 h até as 19:00") ou nada.
- O uso é zerado à **meia-noite** (00:00).

**RF-08 Regra por app [DECIDIDO]** Cada app tem a mesma estrutura de RF-07 (janela e limite opcionais). O tempo usado em um app também consome o limite geral. O tempo no menu **não** conta.

**RF-09 Precedência [DECIDIDO]** A regra mais restritiva sempre vence: o app só é liberado se estiver dentro da janela geral **e** da janela do app, e o tempo restante efetivo é `min(restante geral, restante do app)`.

**RF-10 Contagem [DECIDIDO]** O tempo só conta enquanto um vídeo está **tocando** num app controlado (ADR-025). Menu, navegação dentro do app e pausa não contam. App sem leitura verificada (Moonfin e qualquer app liberado fora de Wholphin, Disney+ e YouTube, ADR-028) ou leitor de reprodução desligado: conta por primeiro plano fora do menu. Carregando ou buffering não conta. "Tocando" com velocidade 0 conta como pausado (ADR-027).

**RF-11 Aviso prévio [PROPOSTO]** Aviso visual (sem texto) antes de acabar o tempo; antecedência configurável (padrão 5 min).

**RF-12 Bloqueio [DECIDIDO]** Tela de bloqueio infantil com carinha/imagem triste e mensagem discreta (v1). Bloqueia todos os apps controlados. Contém o botão de adulto para prorrogar (RF-14). Refinos visuais e som ficam para a v2.

**RF-13 Prorrogação automática [ADIADO, ADR-025]** Por enquanto não entra: ao acabar o tempo, bloqueia. Texto original, para quando for retomado: Se o tempo acabar durante uma reprodução e faltarem **≤ X min** para o fim do conteúdo (X configurável, padrão 10), o sistema espera o fim. Se a criança sair do conteúdo, bloqueia na hora. Configurável: se vale também para o fim da janela de horário; quais apps podem usá-la. [SPIKE 2: precisa ler posição/duração da reprodução]. Fallback se o spike falhar: tolerância fixa configurável (ex.: +N min), decisão em ADR.

**RF-14 Prorrogação manual [DECIDIDO]** Na tela de bloqueio, o adulto digita o PIN e concede +N minutos, mesmo fora da janela ou do limite, com N de 10 em 10, de 10 a 60 (ADR-029). O crédito expira ao esgotar os N minutos de uso contado como no RF-10 ou à meia-noite (ADR-027).

**RF-15 Modo de falha [DECIDIDO]** ADR-007.

**RF-16 Log de uso [PROPOSTO]** Registro local por dia e por app, retenção curta (ex.: 30 dias), sem PIN e sem dados pessoais.

## Requisitos não funcionais
- **RNF-01 Segurança**: `doc/seguranca.md`. Sem `INTERNET`.
- **RNF-02 Desempenho**: reagir a Home/troca de app em tempo curto (meta: < 500 ms até o redirecionamento) em hardware modesto. Spike 1: meta atingida em 2 de 8 casos medidos (0,1 a 4,8 s); pendência.
- **RNF-03 Robustez**: sobreviver a reboot, a serviço morto e a atualização do Fire OS sem abrir brecha permanente. O uso do dia persiste.
- **RNF-04 Acessibilidade infantil**: alvos grandes, alto contraste, sem texto nas telas da criança.
- **RNF-05 Idioma**: PT-BR na tela de configuração do adulto.
- **RNF-06 Manutenção**: motor puro e testado; documentação atualizada a cada decisão.

## Cenários de aceite (base dos testes do motor)
Configuração de exemplo: **geral** janela 10:00–19:00 e limite 2 h; **YouTube** limite 30 min e janela 10:00–12:00.

| # | Situação | Resultado esperado |
|---|----------|--------------------|
| 1 | 09:59, abre Wholphin | Bloqueia (fora da janela geral) |
| 2 | 10:00, abre Wholphin | Permite; restante 2 h |
| 3 | 12:00, abre YouTube | Bloqueia YouTube; Wholphin segue permitido |
| 4 | YouTube usou 30 min | Bloqueia YouTube; geral consumiu 30 min |
| 5 | Geral restam 10 min, YouTube restam 30 min | YouTube tem 10 min (mais restritiva vence) |
| 6 | Tempo parado no menu | Não consome nada |
| 6a | No app, navegando ou com o vídeo pausado | Não consome nada (RF-10) |
| 7 | 19:00 | Bloqueia tudo |
| 8 | Só início 08:00 + limite 2 h; são 07:59 | Bloqueia; às 08:00 libera até acabar 2 h ou 23:59 |
| 9 | Só fim 19:00 + limite 3 h | Libera até 19:00 ou 3 h, o que vier primeiro |
| 10 | Virada 23:59 → 00:00 | Uso zerado |
| 11 | Limite estourou; faltam 8 min de filme; X = 10; app permitido | Espera o fim do conteúdo (adiado, ADR-025) |
| 12 | Igual ao 11, mas faltam 12 min | Bloqueia (adiado, ADR-025) |
| 13 | Igual ao 11, mas a criança sai do conteúdo | Bloqueia na hora (adiado, ADR-025) |
| 14 | Igual ao 11, mas o app não pode usar prorrogação | Bloqueia (adiado, ADR-025) |
| 15 | Bloqueada; adulto digita PIN e concede +10 min fora da janela | Libera por 10 min de uso |
| 16 | Relógio salta para trás ou fica inválido | Bloqueia (falha fechada) |
| 17 | Sem janela e sem limite configurados | Permite tudo (só o menu e a lista de apps valem) |
| 18 | Limite zero ou janela inválida na configuração | Rejeitado na tela de configuração; o motor trata como erro |
| 19 | Primeira instalação (nada configurado) | Nenhum app liberado; ligar abre o menu, que mostra a instrução para o adulto (ADR-028) |
