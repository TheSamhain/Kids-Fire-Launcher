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

**Ativação do listener por ADB:** confirmar o comando exato no aparelho.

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
Spike: 1 — Data: 2026-12-19 (em andamento)
Aparelho/Fire OS: Fire TV Stick 3ª geração, Fire OS 7.7.1.8 (PS7718/5828)
Resultado: parcial (testes 1, 4 e 5 feitos; 2, 3, 6 e 7 pendentes)
Evidências:
  - Ativação por adb (`settings put secure enabled_accessibility_services …` +
    `accessibility_enabled 1`) funcionou: log "service connected". Antes, a lista estava vazia.
  - Pacote/Activity da Home da Amazon: com.amazon.tv.launcher/.ui.HomeActivity_vNext
    (dumpsys activity). Confirma a constante do RedirectDecider.
  - Relato do dono, com o serviço ativo: Wholphin, Moonfin, Disney+ e YouTube funcionam
    normalmente; Home leva à tela da Amazon e o nosso app abre em no máximo ~2 s.
    Abrir as configurações da Amazon também abre o nosso app.
  - Appstore, Pluto TV, navegador etc. não são redirecionados: esperado, o protótipo só
    redireciona o launcher (bloquear apps fora da lista é papel do motor, M2).
  - Relato do dono: nenhum loop percebido (não conferido no log; a IA não viu logs da
    2ª ativação).
Surpresas:
  - 1ª tentativa (IA, via adb): o serviço conectou, mas não registrou nenhuma troca de
    janela; o stick reiniciou duas vezes em ~2 min e a ativação foi desfeita (lista vazia,
    accessibility_enabled 0). Dropbox: SYSTEM_TOMBSTONE às 12:39:32 e 12:39:35 (mesmo
    segundo em que a IA abriu o Moonfin, mas o processo do tombstone não foi identificado:
    relação NÃO VERIFICADA) e SYSTEM_BOOT às 12:41 e 12:42. Log do sistema cita
    FireOsRescuePartyAccessibilityMonitor. A config do RescueParty no logcat tem
    RESCUEPARTY_ENABLED=true e RESCUE_LEVELS com FACTORY_RESET; o que dispara a escalada
    no Fire OS é NÃO VERIFICADO. Causa dos reboots NÃO VERIFICADA. Na 2ª ativação (dono) não houve reboot.
  - Configurações da Amazon redirecionam: provavelmente pertencem ao pacote do launcher.
    NÃO VERIFICADO (conferir `window pkg=` no log).
Decisões e ADRs afetadas: ADR-002 segue viável pelo relato do dono (itens a, b e d
  parecem funcionar, sem confirmação em log); continua "proposta" até os testes
  pendentes e a conferência do log.
Próximos passos: teste 3 (acordar do repouso, item c); 2 (Voltar na raiz de cada app);
  6 (reiniciar o stick: o serviço volta sozinho?); 7 (matar o app); conferir no log o
  pacote das configurações e o tempo exato até o menu; investigar os reboots antes de
  repetir ativações por adb.
```
