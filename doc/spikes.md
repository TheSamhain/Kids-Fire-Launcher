# Spikes (Fase 0)

Objetivo: validar as hipóteses de maior risco **antes** de construir. Protótipos descartáveis; o resultado é o que importa. Cada spike termina registrando o resultado aqui e atualizando ADRs/requisitos.

## Spike 0 — Ambiente
Android Studio instalado; emulador Android TV API 28; "Hello World" rodando no emulador e no stick (ADB conectado). Critério: app instala e abre no stick real.

## Spike 1 — Fiscal por acessibilidade (ADR-002)
**Hipótese:** um `AccessibilityService` consegue (a) ver o pacote em primeiro plano em tempo real, (b) detectar o launcher da Amazon (`com.amazon.tv.launcher`), (c) detectar o "acordar", e (d) abrir uma Activity própria sem loops.

**App mínimo:** um serviço que registra no Logcat cada `TYPE_WINDOW_STATE_CHANGED` (pacote e classe) e, quando vê o launcher da Amazon, abre uma `MenuActivity` dummy.

**Implementado (KAN-2):** `ForegroundWatcherService` em `app/src/debug/` (só existe no APK de debug) e a lógica pura `RedirectDecider` (`app/src/main/.../spike/`, testada na JVM). A `MainActivity` faz o papel do menu dummy. O serviço loga com a tag `KidLauncher`:
- `window pkg=… cls=… t=…` a cada troca de janela;
- `screen action=…SCREEN_ON|SCREEN_OFF t=…` para o acordar;
- `redirect to menu t=…` ao abrir o menu;
- `service connected|interrupted|destroyed`.

`t` é o relógio monotônico em ms: a diferença entre `window pkg=com.amazon.tv.launcher` e o `window` seguinte do nosso pacote mede o tempo até o menu. O intervalo de espera entre redirecionamentos é 1500 ms (proposta, a medir).

**Ativação (confirmar no aparelho, NÃO VERIFICADO no Fire OS 7.7.1.8):**
```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell settings get secure enabled_accessibility_services   # anote: o comando abaixo substitui a lista
adb shell settings put secure enabled_accessibility_services com.leonoro.kidsfirelauncher/com.leonoro.kidsfirelauncher.spike.ForegroundWatcherService
adb shell settings put secure accessibility_enabled 1
adb logcat -s KidLauncher
```
Para desativar ao fim do spike: `adb shell settings delete secure enabled_accessibility_services` (ou restaurar o valor anotado).

**Testes:**
1. Home dentro de cada app (Wholphin, Moonfin, Disney+, YouTube).
2. Voltar na raiz de cada app.
3. Stick em repouso → botão de ligar depois da logo da Amazon: quais eventos aparecem?
4. Abrir Settings e Appstore (se alcançáveis).
5. Redirecionamento: tempo até o menu, existência e duração do piscar, loops.
6. Reiniciar o stick: o serviço volta sozinho?
7. Matar o app: o que o usuário vê?

**Aprova se:** (a)–(d) funcionam, sem loop, redirecionamento em tempo aceitável. **Se falhar:** registrar o que falhou e reavaliar (ADR-002 substituída; alternativas a estudar com aprovação do dono).

## Spike 2 — Reprodução (RF-10, RF-13)
**Hipótese:** é possível ler estado, posição e duração da reprodução via `MediaSessionManager` + `NotificationListenerService` nos 4 apps do menu (Wholphin, Moonfin, Disney+, YouTube).

**App mínimo:** listener que registra, a cada mudança, app, estado (`PlaybackState`), posição e duração (`MediaMetadata`) por sessão ativa.

**Implementado (KAN-2):** `PlaybackWatcherService` (`NotificationListenerService`) em `app/src/debug/` e as contas puras em `PlaybackMath` (`app/src/main/.../spike/`, testadas na JVM). O serviço não lê notificações; usa o acesso de ouvinte só para `MediaSessionManager.getActiveSessions`. Log com a tag `KidLauncher`, só números e estado:
- `media session added|removed|destroyed pkg=…`;
- `media <motivo> pkg=… state=… pos=… upd=… speed=… dur=… est=… remaining=… t=…`, onde motivo é `initial`, `state`, `metadata` ou `snapshot` (a cada 5 s enquanto toca);
- `state` segue os códigos do `PlaybackState`: 2 = pausado, 3 = tocando; `est` é a posição estimada e `dur=0` significa sem duração.

**Ativação do listener por ADB (NÃO VERIFICADO no Fire OS 7.7.1.8):**
```bash
adb shell settings get secure enabled_notification_listeners   # anote antes
adb shell cmd notification allow_listener com.leonoro.kidsfirelauncher/com.leonoro.kidsfirelauncher.spike.PlaybackWatcherService
adb logcat -s KidLauncher
```
Para desfazer: `adb shell cmd notification disallow_listener com.leonoro.kidsfirelauncher/com.leonoro.kidsfirelauncher.spike.PlaybackWatcherService`.

**Testes (por app):** reproduzir, pausar, retomar, avançar, sair para o menu, sair do app; verificar se duração e posição são estáveis, se a sessão some ao sair, e se há conteúdo ao vivo (sem duração).

**Aprova (por app) se:** posição e duração confiáveis e o fim do conteúdo é detectável. **Decisão:** se os 4 apps aprovarem → contar só reprodução e prorrogação automática como em RF-13; se só alguns → prorrogação automática só nesses apps; se nenhum → tolerância fixa e contagem por primeiro plano (ADR-008/009).

## Registro de resultados (copiar para cada spike)
```
Spike: <n> — Data: <aaaa-mm-dd>
Aparelho/Fire OS: <modelo e versão>
Resultado: aprovado | parcial | reprovado
Evidências: <trechos de Logcat, medições>
Surpresas:
Decisões e ADRs afetadas:
Próximos passos:
```

## Resultados

```
Spike: 0 — Data: 2026-12-19
Aparelho/Fire OS: Fire TV Stick 3ª geração, Fire OS 7.7.1.8 (confirmado em Sobre)
Resultado: aprovado
Evidências: app debug (tela inicial provisória) instalado por adb e aberto no stick real;
  também abriu no emulador Android TV API 28. Na primeira conexão adb, a TV mostrou o
  aviso para permitir a depuração (aceito). Relato do dono. Testes de tela
  (HomeScreenTest) ainda não rodados: pendência em pendencias.md.
Surpresas: nenhuma. Os caminhos de menu para ativar a Depuração ADB e achar o IP
  bateram com os documentados.
Decisões e ADRs afetadas: nenhuma. doc/desenvolvimento.md §5 deixou de marcar os
  caminhos como NÃO VERIFICADO.
Próximos passos: Spike 1 (fiscal por acessibilidade), com plano aprovado antes.
```

```
Spike: 1 — Data: 2026-12-19
Aparelho/Fire OS: Fire TV Stick 3ª geração, Fire OS 7.7.1.8 (PS7718/5828)
Resultado: testes 1 a 7 feitos; ADR-002 aceita pelo dono em 2026-12-19, com ressalvas
Fontes: log do dono (~/spike1.log, 13:50–14:23), log da IA via adb (14:28–14:31),
  ambos com a tag KidLauncher, e, no teste 6 (14:34), logcat -b all e dumpsys lidos pela
  IA, sem arquivo salvo; comandos adb da IA a pedido do dono. Teclas da IA foram
  simuladas com `input keyevent` (não é o controle remoto real).
Evidências:
  - (a) Primeiro plano: o serviço recebe `window pkg=… cls=…` de todos os apps testados
    (Wholphin, Moonfin, Disney+, YouTube, Settings, launcher). Às vezes vem pkg=null.
  - (b) Launcher: com.amazon.tv.launcher/.ui.HomeActivity_vNext, confirmado no log e no
    dumpsys. Em 7 de 9 aparições há um 2º evento, 0,15–1,1 s depois; o intervalo de
    espera (1500 ms) descartou o 2º em todos esses casos, e não houve loop.
  - (d) Redirecionamento: 9 redirects, 8 medidos (de `redirect to menu` até a 1ª janela
    do nosso pacote): 0,12 / 0,33 / 0,89 / 0,98 / 1,52 s em 5 casos e 4,57 / 4,82 / 4,84 s
    em 3. Enquanto isso a Home da Amazon fica visível (piscar do RF-04). Num caso
    (13:50:38, log do dono) o redirect foi pedido mas o Disney+ abriu logo depois e o
    nosso app não apareceu; causa NÃO VERIFICADA (o dono pode ter escolhido o app antes).
  - Teste 1 (Home dentro dos apps) e 2 (Voltar na raiz): Disney+ (dono), Wholphin
    (2 Voltar, menu em 1,5 s) e YouTube (3 Voltar, menu em ~1 s) voltam ao nosso app.
    Moonfin não saiu com 4 Voltar via adb (NÃO VERIFICADO se pede confirmação de saída).
  - Teste 4: Settings é com.amazon.tv.settings.v2; ao abrir, a Home da Amazon aparece em
    ~1 s e o redirect acontece por ela. Appstore, Pluto TV e navegador não redirecionam:
    esperado (só o launcher é redirecionado; lista de apps é papel do motor, M2).
  - Teste 3 / (c) Acordar: SCREEN_OFF e SCREEN_ON chegam ao serviço. Com o Wholphin na
    frente, KEYCODE_SLEEP → Asleep → KEYCODE_WAKEUP: o Fire OS volta ao último app
    (Wholphin), sem passar pela Home da Amazon. Logo, o RF-01 precisa reagir ao
    SCREEN_ON (abrir o Wholphin), não ao launcher. O dono esperou vários minutos e o stick
    não entrou em repouso sozinho.
  - Teste 6 (reiniciar, `adb shell reboot` às 14:34 com o serviço ativo): boot completo
    em ~50 s; o serviço continuou na lista (enabled_accessibility_services e
    accessibility_enabled 1), o sistema iniciou o processo para o serviço logo no boot
    (am_proc_start … ForegroundWatcherService) e, quando a Home da Amazon apareceu, o
    serviço abriu a MainActivity (START … from uid do app; cold launch 2481 ms medido pelo
    próprio Fire OS, prev=HomeActivity_vNext). RescueParty: só o "Noticed 1 events" normal
    de boot, sem escalada. As linhas com tag KidLauncher desse boot não apareceram no
    logcat (causa NÃO VERIFICADA); a evidência veio dos eventos do ActivityManager.
  - Teste 7 (matar o app com force-stop): a Home da Amazon aparece (falha aberta, ADR-007)
    e o Fire OS **remove o serviço da lista** (enabled_accessibility_services vazio,
    accessibility_enabled 0): ele não volta sozinho, só com nova ativação.
Surpresas:
  - 1ª tentativa (IA, via adb): o serviço conectou, mas não registrou nenhuma troca de
    janela; o stick reiniciou duas vezes em ~2 min e a ativação foi desfeita (lista vazia,
    accessibility_enabled 0). Dropbox: SYSTEM_TOMBSTONE às 12:39:32 (mesmo segundo em
    que a IA abriu o Moonfin) e às 12:39:35 (3 s depois); processos não identificados,
    relação com o Moonfin NÃO VERIFICADA; SYSTEM_BOOT às 12:41 e 12:42. Log do sistema
    cita FireOsRescuePartyAccessibilityMonitor. A config do RescueParty no logcat tem
    RESCUEPARTY_ENABLED=true e RESCUE_LEVELS com FACTORY_RESET; o que dispara a escalada
    no Fire OS é NÃO VERIFICADO. Causa dos reboots NÃO VERIFICADA. Nas ativações
    seguintes (dono e IA, 14:28) não houve reboot.
  - Após um KEYCODE_SLEEP com o nosso app na frente, a tela religou sozinha em ~6 s
    (SCREEN_ON sem WAKEUP). Causa NÃO VERIFICADA.
  - Latência de até ~4,8 s em 3 de 8 casos medidos, maior que os ~2 s percebidos pelo dono.
Decisões e ADRs afetadas: ADR-002 segue viável: (a), (b), (c) e (d) funcionam, com
  ressalvas (latência variável, serviço removido no force-stop, Moonfin no Voltar).
  Teste 6 aprovado (serviço sobrevive ao reboot). ADR-002 aceita pelo dono em
  2026-12-19, com essas ressalvas. RF-01 deve usar SCREEN_ON.
Próximos passos: entender os 2 reboots da 1ª tentativa; Voltar no Moonfin pelo controle real; acordar pelo botão de
  ligar real; investigar a latência de ~4,8 s.
```
