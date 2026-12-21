# Segurança

## Modelo de ameaças
**O que protegemos:** o controle de tempo e de apps definido pelo adulto; a configuração; o PIN.

**Quem pode tentar burlar:**
- A criança (hoje não lê; no futuro pode aprender, ou ver um tutorial).
- Outra criança/visita com acesso ao controle.
- Quem lê o código público (não é atacante da criança, mas não pode ganhar vantagem pelo código).

**Ameaças e mitigações**

| Ameaça | Mitigação | Risco residual |
|--------|-----------|----------------|
| Adivinhar o PIN pelo controle | Hash + bloqueio progressivo persistente (sobrevive a reboot); PIN de 6 dígitos (proposta) | Baixo |
| Acessar Settings/Appstore/outro app | O fiscal redireciona apps fora da lista; Settings, Appstore e Home nunca entram na grade de apps liberáveis (ADR-028) | Piscar de 0,1 a 4,8 s (Spike 1); app liberado pelo adulto que abre outros (ex.: navegador) |
| Mudar a hora do aparelho | Detectar mudança de hora, data anterior ao build, salto negativo → bloquear | Médio, depende de a hora vir da rede |
| Matar o serviço de acessibilidade | Falha aberta (Home Amazon) é inofensiva; ativação reforçada por ADB do adulto | Aceito |
| Desinstalar o app / reset de fábrica | Não é possível impedir sem Device Owner | Aceito, documentado |
| ADB de rede aberto na LAN | ADB desligado após a configuração | Baixo |
| Segredos no repositório público | Sem segredos; secret scanning ativo; keystore fora do repo | Baixo |
| Dependência maliciosa | Poucas dependências, versões fixas, revisão humana | Baixo |
| IA introduz brecha | Plano + revisão humana + segundo agente revisor + CI | Médio, requer disciplina |

**Disponibilidade também é segurança:** o pior bug é trancar a TV por engano ou deixá-la livre. Daí os testes de motor e a falha segura (ADR-007).

## Especificação do PIN
- 6 dígitos (4 permitido só por decisão do dono) [DECIDIDO, ADR-027].
- Hash com `PBKDF2WithHmacSHA256`, salt aleatório de 16 bytes; v1 com 60 000 iterações, ainda **sem calibração** no stick (alvo < 500 ms por verificação, pendência).
- Opcional: vincular o hash a uma chave do Android Keystore.
- Bloqueio progressivo: após 5 erros, 30 s, dobrando a cada nova rodada; contador **persistente**, medido com relógio monotônico e relógio de parede.
- Nunca em log, nunca em backup exportado, nunca em mensagem de erro.
- Troca de PIN exige o PIN atual.

## Repositório público: checklist
- [ ] Sem keystore, senhas, tokens, IPs, nomes, dados da família.
- [ ] `.gitignore` cobre `*.jks`, `*.keystore`, `local.properties`, `.env`.
- [ ] Secret scanning e push protection ativos no GitHub.
- [ ] Dependabot e revisão de dependências.
- [ ] Branch protection: `main` exige CI verde e PR.
- [ ] Manifest sem `INTERNET` (verificado em CI, ver `testes.md`).
- [ ] `SECURITY.md` explicando como reportar vulnerabilidade.
- [ ] APK de release assinado localmente; chave nunca no repositório.

## Revisão de segurança (quando tocar PIN, manifest, serviços)
Perguntas obrigatórias: o PIN aparece em algum log ou estado? Alguma permissão nova? Existe caminho para a criança chegar a Settings/Appstore? O que acontece se o serviço morrer, o relógio mudar ou o armazenamento corromper?

## Impactos registrados
- **2026-12-19, Spike 1 (KAN-2):** serviço de acessibilidade `ForegroundWatcherService` declarado **só no manifest de debug** (`app/src/debug/AndroidManifest.xml`); o manifest de release não o contém (conferido no manifest mesclado). Protegido por `BIND_ACCESSIBILITY_SERVICE` (só o sistema se liga). Recebe apenas `TYPE_WINDOW_STATE_CHANGED`, com `canRetrieveWindowContent=false`: não lê o conteúdo da tela. O log tem nome de pacote e classe de janela, sem dado pessoal nem PIN. Receiver dinâmico de `SCREEN_ON/OFF` registrado como não exportado. Nenhum `uses-permission` novo; sem `INTERNET`. Se o serviço morrer, a Home da Amazon aparece (falha aberta, ADR-007). Dependência nova só de teste (JUnit, ADR-023), fora do APK.
- **2026-12-19, Spike 2 (KAN-2):** `PlaybackWatcherService` (ouvinte de notificações) declarado **só no manifest de debug**; ausente no release (conferido no manifest mesclado). Protegido por `BIND_NOTIFICATION_LISTENER_SERVICE`. Um ouvinte habilitado *poderia* ler todas as notificações do aparelho: a mitigação é não sobrescrever `onNotificationPosted` (nada é lido) e usar o acesso só para as MediaSessions. O log tem pacote, estado e números (posição, duração), nunca título nem conteúdo do que a criança assiste. Nenhum `uses-permission` novo; sem `INTERNET`.
- **2026-12-19, ADR-025 (KAN-2, só decisão, sem código):** como o tempo passa a contar só com vídeo tocando, o ouvinte de notificações vai para o **release** junto com o fiscal (quando for implementado, no M2). Ameaça nova: se a criança, ou uma falha, desligar o ouvinte, o tempo deixa de contar. Mitigação (ADR-025, aceita): sem leitor, contar por primeiro plano. As mesmas mitigações do Spike 2 continuam valendo: não ler notificações e logar só números.
- **2026-12-19, v1 (KAN-5):**
  - **Fiscal e leitor no release.** `GuardService` (acessibilidade) e `PlaybackListener` (ouvinte de notificações) saíram do manifest de debug para o principal; os serviços do spike foram apagados. As proteções continuam: `BIND_ACCESSIBILITY_SERVICE` e `BIND_NOTIFICATION_LISTENER_SERVICE`, `canRetrieveWindowContent=false`, nada de `onNotificationPosted` e log só com pacote e ação.
  - **Sobreposição.** O selo de aviso usa `TYPE_ACCESSIBILITY_OVERLAY`, que não precisa de permissão; não é tocável e some em 15 s.
  - **PIN.** Hash PBKDF2 com salt em SharedPreferences privadas, nunca em log; tentativas gravadas com `commit` síncrono, para um reinício não zerar o contador. Os testes conferem que o hash ≠ PIN, o PIN certo e o errado, e que o bloqueio sobrevive a reinício e a relógio atrasado.
  - **Backup.** `allowBackup="false"`: PIN e uso não saem por backup.
  - **Telas.** `BlockActivity` e `AdultActivity` são `exported=false`: outro app não abre a configuração nem dá prorrogação.
  - **Visibilidade de pacotes.** `<queries>` por intent (MAIN + LAUNCHER/LEANBACK_LAUNCHER), para listar os apps instalados (ADR-028). Não é permissão. Continua sem nenhum `uses-permission` próprio e sem `INTERNET`.
  - **Manutenção.** A pausa do fiscal vai até 15 min pela configuração; acima de 30 min é ignorada. Configuração corrompida bloqueia tudo.
  - **Ameaças novas.**
    - O adulto pode liberar um app que abre outros (navegador, loja de terceiros). A responsabilidade é dele; a grade esconde Settings, Appstore e Home.
    - Depois de atualizar o app, o fiscal pode ficar sem eventos (ERR-001), e a criança veria a Home da Amazon até a reativação. É falha aberta e não dá tempo extra.
- **2026-12-20, prorrogação de 10 em 10 (KAN-12, ADR-029):** o crédito manual por PIN passa a ser de 10 a 60 min por vez (antes o padrão podia ir até 120). Não toca o PIN, o manifest nem as permissões. Valor antigo salvo é ajustado à opção mais próxima, sem falha.
