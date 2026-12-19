# Spikes (Fase 0)

Objetivo: validar as hipóteses de maior risco **antes** de construir. Protótipos descartáveis; o resultado é o que importa. Cada spike termina registrando o resultado aqui e atualizando ADRs/requisitos.

## Spike 0 — Ambiente
Android Studio instalado; emulador Android TV API 28; "Hello World" rodando no emulador e no stick (ADB conectado). Critério: app instala e abre no stick real.

## Spike 1 — Fiscal por acessibilidade (ADR-002)
**Hipótese:** um `AccessibilityService` consegue (a) ver o pacote em primeiro plano em tempo real, (b) detectar o launcher da Amazon (`com.amazon.tv.launcher`), (c) detectar o "acordar", e (d) abrir uma Activity própria sem loops.

**App mínimo:** um serviço que registra no Logcat cada `TYPE_WINDOW_STATE_CHANGED` (pacote e classe) e, quando vê o launcher da Amazon, abre uma `MenuActivity` dummy.

**Ativação (confirmar no aparelho):** `adb shell settings put secure enabled_accessibility_services <pacote>/<classe-do-serviço>` e `adb shell settings put secure accessibility_enabled 1`.

**Testes:**
1. Home dentro de cada app (Moonfin, Disney+, YouTube).
2. Voltar na raiz de cada app.
3. Stick em repouso → botão de ligar depois da logo da Amazon: quais eventos aparecem?
4. Abrir Settings e Appstore (se alcançáveis).
5. Redirecionamento: tempo até o menu, existência e duração do piscar, loops.
6. Reiniciar o stick: o serviço volta sozinho?
7. Matar o app: o que o usuário vê?

**Aprova se:** (a)–(d) funcionam, sem loop, redirecionamento em tempo aceitável. **Se falhar:** registrar o que falhou e reavaliar (ADR-002 substituída; alternativas a estudar com aprovação do dono).

## Spike 2 — Reprodução (RF-10, RF-13)
**Hipótese:** é possível ler estado, posição e duração da reprodução via `MediaSessionManager` + `NotificationListenerService` nos três apps.

**App mínimo:** listener que registra, a cada mudança, app, estado (`PlaybackState`), posição e duração (`MediaMetadata`) por sessão ativa.

**Ativação do listener por ADB:** confirmar o comando exato no aparelho.

**Testes (por app):** reproduzir, pausar, retomar, avançar, sair para o menu, sair do app; verificar se duração e posição são estáveis, se a sessão some ao sair, e se há conteúdo ao vivo (sem duração).

**Aprova (por app) se:** posição e duração confiáveis e o fim do conteúdo é detectável. **Decisão:** se os 3 apps aprovarem → contar só reprodução e prorrogação automática como em RF-13; se só alguns → prorrogação automática só nesses apps; se nenhum → tolerância fixa e contagem por primeiro plano (ADR-008/009).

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
_Nenhum spike executado ainda._
