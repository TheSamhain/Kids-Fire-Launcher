# Arquitetura

> Estado: **proposta**. Depende dos Spikes 1 e 2 (`spikes.md`). Mudanças viram ADR.

## Ideia central
O app **não substitui** o launcher da Amazon (ADR-002). Ele é um **fiscal**: um serviço de acessibilidade observa qual app está em primeiro plano, um **motor de política puro** decide o que é permitido, e o fiscal executa a decisão (deixar, avisar, redirecionar ao menu, bloquear).

## Visão geral

```
 Controle remoto ─► Fire OS ─► apps: Wholphin | Moonfin | Disney+ | YouTube | Launcher Amazon | Settings
                                      │ eventos de janela
                                      ▼
                        ┌────────────────────────────┐
                        │ GuardAccessibilityService  │   (:app / enforcement)
                        └─────────────┬──────────────┘
              pacote em 1º plano      │      estado de reprodução (opcional, Spike 2)
                        ▼             ▼
                 ForegroundTracker   MediaObserver
                        │             │
                        ▼             ▼
                 UsageAccountant ──► PolicyEngine   (:core-policy, Kotlin puro)
                        │                 │ Decision
                        ▼                 ▼
                 UsageRepository     Enforcer
                                        │
                    ┌───────────────────┼────────────────────┐
                    ▼                   ▼                    ▼
               MenuActivity        BlockActivity      (nada: deixa o app)
```

## Módulos
**`:core-policy`** (Kotlin JVM, sem `android.*`)
- Modelos: `TimeRule`, `AppRule`, `Config`, `Usage`, `Context`, `Decision`.
- `Clock` (interface) e `PolicyEngine`.
- Testes rápidos em JVM, sem emulador.

**`:app`** (Android)
- `enforcement/`: `GuardAccessibilityService`, `ForegroundTracker`, `UsageAccountant`, `MediaObserver` (NotificationListener + MediaSession, se o Spike 2 aprovar), `Enforcer`, `BootReceiver`.
- `data/`: `ConfigRepository` (DataStore), `UsageRepository`, `PinStore`, `UsageLog`.
- `ui/`: `MenuActivity`, `BlockActivity`, `SettingsActivity`, `PinScreen` (Compose for TV).
- `security/`: hash do PIN, limitador de tentativas.

## Contrato do motor (pseudo-código)
```kotlin
interface Clock { fun now(): ZonedDateTime; fun elapsedRealtime(): Duration }

data class TimeRule(val windowStart: LocalTime?, val windowEnd: LocalTime?, val dailyLimit: Duration?)
data class AppRule(val pkg: String, val enabled: Boolean, val rule: TimeRule, val allowExtension: Boolean)
data class Config(val general: TimeRule, val apps: List<AppRule>, val extension: ExtensionConfig, val warnBefore: Duration)

data class Usage(val date: LocalDate, val general: Duration, val perApp: Map<String, Duration>, val manualCredit: Duration)
data class Playback(val isPlaying: Boolean, val remaining: Duration?)   // null = desconhecido
data class Context(val foregroundPkg: String?, val playback: Playback?)

sealed interface Decision {
    data class Allow(val remaining: Duration?) : Decision
    data class Warn(val remaining: Duration) : Decision
    data class AllowUntilContentEnds(val contentRemaining: Duration) : Decision
    data class Block(val reason: BlockReason) : Decision
}

fun evaluate(config: Config, usage: Usage, ctx: Context, clock: Clock): Decision
```
`BlockReason`: `OutsideWindow`, `DailyLimit`, `AppWindow`, `AppLimit`, `InvalidClock`, `InvalidConfig`.

## Contagem de tempo
- Durações medidas com relógio **monotônico** (`elapsedRealtime`); janelas de horário usam o relógio de parede.
- Só conta quando: tela ativa, app controlado em primeiro plano e com vídeo tocando (`STATE_PLAYING`), lido pelo `NotificationListenerService` (RF-08/RF-10, ADR-025).
- Persistir o uso a cada poucos segundos e a cada transição, para sobreviver a reboot ou morte do serviço.
- Virada do dia: comparar `Usage.date` com a data atual (fuso do dispositivo) a cada avaliação.
- Mudança de hora (`ACTION_TIME_CHANGED`), data anterior à data do build ou salto negativo → `InvalidClock` → bloqueia.
- Parâmetros do motor (M1): `ClockGuard` considera inválida a hora anterior a 2026-12-01 ou mais de 5 min antes da maior hora já vista (marca d'água); relógio inválido bloqueia mesmo com crédito manual (ADR-007), e a saída do adulto é reconhecer a hora atual na configuração. `UsageAccountant` soma no máximo 5 s por vez (`MAX_TICK`), para um salto (aparelho dormiu, serviço travou) não cobrar tempo não assistido.

## Fluxos principais
1. **Acordar**: o serviço recebe `SCREEN_ON` (o Fire OS volta ao último app, sem passar pela Home da Amazon) → o motor decide → abre Wholphin (se permitido) ou bloqueio. *(Spike 1)*
2. **Home**: Amazon aparece → redireciona ao `MenuActivity`.
3. **Voltar no Wholphin**: sai do app → Amazon aparece → redireciona ao `MenuActivity`.
4. **Troca para app controlado**: tracker informa o pacote; o motor avalia; `Allow`/`Warn`/`Block`.
5. **Tempo acabou**: `Block` → `BlockActivity` por cima, ou `AllowUntilContentEnds` se aplicável.
6. **Adulto**: gesto oculto → `PinScreen` → `SettingsActivity` ou prorrogação.

## Sobreposição de bloqueio
Preferir `BlockActivity` trazida ao primeiro plano; se for preciso cobrir um app sem sair dele, avaliar `TYPE_ACCESSIBILITY_OVERLAY` (não exige a permissão de sobreposição). *[NÃO VERIFICADO no Fire OS 7.7.1.8]*

## Estrutura de pastas (alvo)
```
/
├─ AGENTS.md  CLAUDE.md  README.md  SECURITY.md
├─ doc/
├─ core-policy/   (src/main, src/test)
├─ app/           (src/main, src/test, src/androidTest)
├─ gradle/libs.versions.toml
└─ .github/       (workflows, templates de issue e PR)
```

## O que ainda é incerto
Evento de wake; flicker do redirecionamento; leitura de reprodução nos 4 apps do menu; comportamento de Home/Voltar em cada app. Tudo em `spikes.md`.
