package com.leonoro.kidsfirelauncher.enforcement

import com.leonoro.kidsfirelauncher.data.AppSettings
import com.leonoro.kidsfirelauncher.data.KnownApps
import com.leonoro.kidsfirelauncher.policy.AppRule
import com.leonoro.kidsfirelauncher.policy.BlockReason
import com.leonoro.kidsfirelauncher.policy.Clock
import com.leonoro.kidsfirelauncher.policy.CountingPolicy
import com.leonoro.kidsfirelauncher.policy.PolicyConfig
import com.leonoro.kidsfirelauncher.policy.TimeRule
import com.leonoro.kidsfirelauncher.policy.Usage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Testes do núcleo do fiscal: o que acontece ao trocar de janela, acordar e a cada segundo
 * (RF-01, RF-02, RF-05, RF-10, RF-11, RF-12).
 */
class GuardCoreTest {

    private val own = "com.leonoro.kidsfirelauncher"
    private val today: LocalDate = LocalDate.of(2026, 12, 21)
    private var now: LocalDateTime = LocalDateTime.of(today, LocalTime.of(10, 0))

    /** Armazenamento em memória, no lugar do SharedPreferences. */
    private inner class FakeStore : GuardStore {
        var settings = fixtureSettings()
        var usage = Usage(today)
        var flushes = 0
        var mark: LocalDateTime? = null
        var paused: LocalDateTime? = null
        override fun settings() = settings
        override fun usage() = usage
        override fun saveUsage(usage: Usage) { this.usage = usage }
        override fun flushUsage() { flushes++ }
        override fun highWaterMark() = mark
        override fun saveHighWaterMark(mark: LocalDateTime) { this.mark = mark }
        override fun pausedUntil() = paused
    }

    private class FakePlayback : PlaybackSource {
        var available = true
        val states = mutableMapOf<String, Int>()
        override fun isAvailable() = available
        override fun stateOf(packageName: String) = states[packageName]
    }

    /** Os 4 apps do stick de teste liberados e o Wholphin como app inicial. */
    private fun fixtureSettings() = AppSettings(
        PolicyConfig(
            apps = listOf(KnownApps.WHOLPHIN, KnownApps.DISNEY_PLUS, KnownApps.YOUTUBE, KnownApps.MOONFIN).map { AppRule(it) },
        ),
        mainApp = KnownApps.WHOLPHIN,
    )

    private val store = FakeStore()
    private val playback = FakePlayback()
    private val core = GuardCore(
        ForegroundClassifier(own, ForegroundClassifier.AMAZON_LAUNCHERS, ForegroundClassifier.AMAZON_FORBIDDEN) { false },
        Clock { now },
        store,
        playback,
    )

    private fun limitGeneral(limit: Duration) {
        store.settings = store.settings.copy(
            policy = store.settings.policy.copy(general = TimeRule(dailyLimit = limit)),
        )
    }

    // RF-02. O quê: a Home da Amazon leva ao menu, uma vez só dentro da espera.
    // Por quê: a criança não pode ver a Home da Amazon; eventos repetidos não podem causar loop (Spike 1).
    @Test
    fun launcherRedirectsToMenuOnceWithinCooldown() {
        assertEquals(listOf(GuardAction.OpenMenu), core.onWindow("com.amazon.tv.launcher", 10_000))
        assertEquals(emptyList<GuardAction>(), core.onWindow("com.amazon.tv.launcher", 10_500))
        assertEquals(listOf(GuardAction.OpenMenu), core.onWindow("com.amazon.tv.launcher", 12_000))
    }

    // RF-05. O quê: Settings da Amazon leva ao menu.
    // Por quê: a criança não pode mexer nas configurações do aparelho.
    @Test
    fun settingsRedirectsToMenu() {
        assertEquals(listOf(GuardAction.OpenMenu), core.onWindow("com.amazon.tv.settings.v2", 10_000))
    }

    // RF-01. O quê: ao acordar, abre o Wholphin se liberado.
    // Por quê: o Fire OS volta ao último app; o pedido é abrir o app principal.
    @Test
    fun screenOnOpensMainApp() {
        assertEquals(listOf(GuardAction.OpenApp(KnownApps.WHOLPHIN)), core.onScreenOn(1_000))
    }

    // RF-01. O quê: sem app inicial escolhido, acordar abre o nosso menu.
    // Por quê: na primeira instalação nada está escolhido; a Home da Amazon não pode aparecer.
    @Test
    fun screenOnWithoutMainAppOpensMenu() {
        store.settings = store.settings.copy(mainApp = null)
        assertEquals(listOf(GuardAction.OpenMenu), core.onScreenOn(1_000))
    }

    // RF-01. O quê: app inicial desligado pelo adulto também leva ao menu.
    // Por quê: desligar um app tira ele de verdade, inclusive do "abrir ao ligar".
    @Test
    fun screenOnWithDisabledMainAppOpensMenu() {
        store.settings = store.settings.copy(
            policy = store.settings.policy.copy(apps = listOf(AppRule(KnownApps.WHOLPHIN, enabled = false))),
        )
        assertEquals(listOf(GuardAction.OpenMenu), core.onScreenOn(1_000))
    }

    // O quê: um app qualquer liberado pelo adulto é controlado e conta o tempo inteiro aberto.
    // Por quê: lista dinâmica (ADR-028); sem leitura verificada, conta o primeiro plano (ADR-025).
    @Test
    fun anyEnabledAppIsControlledAndCountsForeground() {
        store.settings = store.settings.copy(
            policy = store.settings.policy.copy(apps = store.settings.policy.apps + AppRule("com.example.cartoons")),
        )
        playback.states["com.example.cartoons"] = 2
        core.onWindow("com.example.cartoons", 0)
        core.onTick(1_000)
        core.onTick(2_000)
        assertEquals(Duration.ofSeconds(1), store.usage.appUsed("com.example.cartoons"))
    }

    // RF-01 + RF-12. O quê: ao acordar fora da regra, mostra o bloqueio.
    // Por quê: acordar não pode furar a janela de horário.
    @Test
    fun screenOnOutsideRuleShowsBlock() {
        limitGeneral(Duration.ofMinutes(30))
        store.usage = Usage(today, Duration.ofMinutes(30))
        assertEquals(listOf(GuardAction.ShowBlock(BlockReason.DailyLimit)), core.onScreenOn(1_000))
    }

    // RF-12. O quê: abrir um app sem tempo pausa a reprodução e mostra o bloqueio.
    // Por quê: bloqueio de verdade, sem o áudio continuando atrás da tela.
    @Test
    fun blockedAppPausesAndShowsBlock() {
        limitGeneral(Duration.ofMinutes(30))
        store.usage = Usage(today, Duration.ofMinutes(30))
        assertEquals(
            listOf(GuardAction.PausePlayback(KnownApps.YOUTUBE), GuardAction.ShowBlock(BlockReason.DailyLimit)),
            core.onWindow(KnownApps.YOUTUBE, 10_000),
        )
    }

    // RF-10. O quê: tocando, cada segundo soma no app e no geral.
    // Por quê: só o vídeo tocando consome o limite (ADR-025).
    @Test
    fun playingCountsTime() {
        playback.states[KnownApps.YOUTUBE] = CountingPolicy.STATE_PLAYING
        core.onWindow(KnownApps.YOUTUBE, 0)
        core.onTick(1_000)
        core.onTick(2_000)
        assertEquals(Duration.ofSeconds(1), store.usage.generalUsed)
        assertEquals(Duration.ofSeconds(1), store.usage.appUsed(KnownApps.YOUTUBE))
    }

    // Cenário 6a. O quê: pausado ou navegando (sem sessão) não soma nada.
    // Por quê: ADR-025; navegar no app não gasta tempo.
    @Test
    fun pausedOrBrowsingDoesNotCount() {
        playback.states[KnownApps.YOUTUBE] = 2
        core.onWindow(KnownApps.YOUTUBE, 0)
        core.onTick(1_000)
        core.onTick(2_000)
        playback.states.remove(KnownApps.YOUTUBE)
        core.onTick(3_000)
        assertEquals(Duration.ZERO, store.usage.generalUsed)
    }

    // ADR-025. O quê: com o leitor desligado, conta o primeiro plano mesmo sem reprodução.
    // Por quê: desligar o leitor não pode dar tempo ilimitado.
    @Test
    fun listenerOffCountsForeground() {
        playback.available = false
        core.onWindow(KnownApps.YOUTUBE, 0)
        core.onTick(1_000)
        core.onTick(3_000)
        assertEquals(Duration.ofSeconds(2), store.usage.generalUsed)
    }

    // ADR-025. O quê: o Moonfin (sem leitura verificada) conta o primeiro plano.
    // Por quê: o Spike 2 não testou o Moonfin.
    @Test
    fun moonfinCountsForeground() {
        core.onWindow(KnownApps.MOONFIN, 0)
        core.onTick(1_000)
        core.onTick(2_000)
        assertEquals(Duration.ofSeconds(1), store.usage.generalUsed)
    }

    // Cenário 6. O quê: no menu (nosso app) nada conta.
    // Por quê: o tempo no menu não consome nada (RF-08).
    @Test
    fun menuDoesNotCount() {
        playback.states[KnownApps.YOUTUBE] = CountingPolicy.STATE_PLAYING
        core.onWindow(own, 0)
        core.onTick(1_000)
        core.onTick(2_000)
        assertEquals(Duration.ZERO, store.usage.generalUsed)
    }

    // O quê: janela de sistema (ignorada) não tira o app controlado da contagem.
    // Por quê: um aviso do sistema por cima do vídeo não pode parar o relógio.
    @Test
    fun ignoredWindowKeepsCounting() {
        playback.states[KnownApps.YOUTUBE] = CountingPolicy.STATE_PLAYING
        core.onWindow(KnownApps.YOUTUBE, 0)
        core.onTick(1_000)
        core.onWindow("com.amazon.tv.ime", 1_500)
        core.onTick(2_000)
        assertEquals(Duration.ofSeconds(1), store.usage.generalUsed)
    }

    // O quê: tela desligada não conta e grava o uso.
    // Por quê: o tempo dormindo não é uso, e o uso precisa sobreviver a um reboot (RNF-03).
    @Test
    fun screenOffStopsCountingAndFlushes() {
        playback.states[KnownApps.YOUTUBE] = CountingPolicy.STATE_PLAYING
        core.onWindow(KnownApps.YOUTUBE, 0)
        core.onTick(1_000)
        core.onScreenOff(1_500)
        core.onTick(2_000)
        assertEquals(Duration.ZERO, store.usage.generalUsed)
        assertTrue(store.flushes > 0)
    }

    // RF-11. O quê: ao entrar na antecedência do aviso, avisa uma vez só.
    // Por quê: aviso visual antes do bloqueio, sem piscar a cada segundo.
    @Test
    fun warnsOnceWhenEnteringWarnPeriod() {
        limitGeneral(Duration.ofMinutes(30))
        store.usage = Usage(today, Duration.ofMinutes(26))
        playback.states[KnownApps.YOUTUBE] = 2
        core.onWindow(KnownApps.YOUTUBE, 0)
        assertEquals(listOf(GuardAction.ShowWarning(Duration.ofMinutes(4))), core.onTick(1_000))
        assertEquals(emptyList<GuardAction>(), core.onTick(2_000))
    }

    // RF-11. O quê: uma janela do nosso app (o próprio selo de aviso) não faz o aviso repetir.
    // Por quê: no stick o aviso saiu duas vezes seguidas (v1, 2026-12-19); o selo é janela nossa.
    @Test
    fun ownWindowDoesNotRepeatWarning() {
        limitGeneral(Duration.ofMinutes(30))
        store.usage = Usage(today, Duration.ofMinutes(26))
        playback.states[KnownApps.YOUTUBE] = 2
        core.onWindow(KnownApps.YOUTUBE, 0)
        assertEquals(listOf(GuardAction.ShowWarning(Duration.ofMinutes(4))), core.onTick(1_000))
        core.onWindow(own, 1_500)
        core.onWindow(KnownApps.YOUTUBE, 1_600)
        assertEquals(emptyList<GuardAction>(), core.onTick(2_000))
    }

    // RF-12. O quê: quando o tempo acaba durante o uso, o tique seguinte bloqueia.
    // Por quê: ao acabar o tempo, bloqueia (a espera do fim do episódio foi adiada, ADR-025).
    @Test
    fun tickBlocksWhenTimeRunsOut() {
        limitGeneral(Duration.ofMinutes(30))
        store.usage = Usage(today, Duration.ofMinutes(30).minusSeconds(1))
        playback.states[KnownApps.YOUTUBE] = CountingPolicy.STATE_PLAYING
        core.onWindow(KnownApps.YOUTUBE, 0)
        core.onTick(1_000)
        core.onTick(2_000)
        assertEquals(
            listOf(GuardAction.PausePlayback(KnownApps.YOUTUBE), GuardAction.ShowBlock(BlockReason.DailyLimit)),
            core.onTick(3_000),
        )
    }

    // O quê: com o fiscal pausado pelo adulto, nada é redirecionado nem contado.
    // Por quê: o adulto precisa usar as configurações do Fire TV (ex.: desligar o ADB).
    @Test
    fun pausedGuardDoesNothing() {
        store.paused = now.plusMinutes(10)
        assertEquals(emptyList<GuardAction>(), core.onWindow("com.amazon.tv.settings.v2", 0))
        assertEquals(emptyList<GuardAction>(), core.onScreenOn(100))
    }

    // O quê: pausa marcada para longe demais (relógio adulterado) não vale.
    // Por quê: a pausa dura no máximo 30 min.
    @Test
    fun pauseLongerThanMaximumIsIgnored() {
        store.paused = now.plusHours(5)
        assertEquals(listOf(GuardAction.OpenMenu), core.onWindow("com.amazon.tv.settings.v2", 0))
    }

    // Cenário 16. O quê: hora voltando para trás da marca d'água bloqueia o app.
    // Por quê: voltar o relógio não pode zerar o uso (ADR-007).
    @Test
    fun clockGoingBackBlocks() {
        store.mark = now.plusHours(1)
        assertEquals(
            listOf(GuardAction.PausePlayback(KnownApps.YOUTUBE), GuardAction.ShowBlock(BlockReason.InvalidClock)),
            core.onWindow(KnownApps.YOUTUBE, 0),
        )
    }

    // O quê: app desligado pelo adulto aberto por outro caminho vai ao menu.
    // Por quê: desligar no RF-06 tira o app de verdade (RF-05).
    @Test
    fun disabledAppGoesToMenu() {
        val launchable = GuardCore(
            ForegroundClassifier(own, ForegroundClassifier.AMAZON_LAUNCHERS, ForegroundClassifier.AMAZON_FORBIDDEN) { true },
            Clock { now }, store, playback,
        )
        store.settings = AppSettings(
            PolicyConfig(apps = listOf(AppRule(KnownApps.WHOLPHIN), AppRule(KnownApps.YOUTUBE, enabled = false))),
        )
        assertEquals(listOf(GuardAction.OpenMenu), launchable.onWindow(KnownApps.YOUTUBE, 0))
    }
}
