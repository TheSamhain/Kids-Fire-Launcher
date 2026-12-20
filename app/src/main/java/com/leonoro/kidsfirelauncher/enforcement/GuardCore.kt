package com.leonoro.kidsfirelauncher.enforcement

import com.leonoro.kidsfirelauncher.data.AppSettings
import com.leonoro.kidsfirelauncher.data.KnownApps
import com.leonoro.kidsfirelauncher.policy.BlockReason
import com.leonoro.kidsfirelauncher.policy.Clock
import com.leonoro.kidsfirelauncher.policy.ClockGuard
import com.leonoro.kidsfirelauncher.policy.CountingPolicy
import com.leonoro.kidsfirelauncher.policy.Decision
import com.leonoro.kidsfirelauncher.policy.PolicyEngine
import com.leonoro.kidsfirelauncher.policy.Usage
import com.leonoro.kidsfirelauncher.policy.UsageAccountant
import java.time.Duration
import java.time.LocalDateTime

/** O que o serviço deve fazer no Android. A lógica decide; o serviço só executa. */
sealed interface GuardAction {
    data object OpenMenu : GuardAction
    data class OpenApp(val packageName: String) : GuardAction
    data class ShowBlock(val reason: BlockReason) : GuardAction
    data class PausePlayback(val packageName: String) : GuardAction
    data class ShowWarning(val remaining: Duration) : GuardAction
}

/**
 * Onde o fiscal lê e grava os dados (SharedPreferences no app, memória nos testes).
 * O uso fica em memória no repositório, que é único no processo: o fiscal e a tela do adulto
 * (crédito manual) veem sempre o mesmo valor. `flushUsage` grava em disco.
 */
interface GuardStore {
    fun settings(): AppSettings
    fun usage(): Usage
    fun saveUsage(usage: Usage)
    fun flushUsage()
    fun highWaterMark(): LocalDateTime?
    fun saveHighWaterMark(mark: LocalDateTime)

    /** Hora de parede até quando o adulto pausou o fiscal; null = não pausado. */
    fun pausedUntil(): LocalDateTime?
}

/** Estado de reprodução visto pelo leitor de mídia (ADR-025). */
interface PlaybackSource {
    /** O leitor de reprodução está ligado e conectado. */
    fun isAvailable(): Boolean

    /** Estado (`PlaybackState`) da sessão do app; null = sem sessão. */
    fun stateOf(packageName: String): Int?
}

/**
 * Núcleo do fiscal (ADR-002, RF-01, RF-02, RF-05, RF-10, RF-11, RF-12). Kotlin puro: recebe
 * eventos (janela, acordar, tique de 1 s) e devolve ações. Pense num reducer com efeitos: o
 * serviço Android chama estes métodos e executa as [GuardAction]s.
 *
 * Tempos em milissegundos do relógio monotônico (`elapsedRealtime`), salvo onde indicado.
 * Não é thread-safe: o serviço chama tudo na thread principal.
 */
class GuardCore(
    private val classifier: ForegroundClassifier,
    private val clock: Clock,
    private val store: GuardStore,
    private val playback: PlaybackSource,
) {
    private var currentPackage: String? = null
    private var currentKind: WindowKind = WindowKind.Ignored
    private var screenOn = true
    private var lastTickAt: Long? = null
    private var lastRedirectAt: Long? = null
    private var lastPersistAt: Long = 0
    /** App que já recebeu o aviso neste período; janelas nossas (selo, menu) não zeram isto. */
    private var warnedFor: String? = null

    fun onWindow(packageName: String?, elapsedMillis: Long): List<GuardAction> {
        val enabled = enabledApps()
        val kind = classifier.classify(packageName, enabled)
        if (kind == WindowKind.Ignored) return emptyList()
        currentPackage = packageName
        currentKind = kind
        if (isPaused()) return emptyList()

        return when (kind) {
            WindowKind.Launcher, WindowKind.Forbidden -> redirect(elapsedMillis, listOf(GuardAction.OpenMenu))
            WindowKind.Controlled -> when (val decision = evaluate(packageName!!)) {
                is Decision.Block -> redirect(elapsedMillis, blockActions(packageName, decision.reason))
                is Decision.Allow -> emptyList()
            }
            WindowKind.Own, WindowKind.Ignored -> emptyList()
        }
    }

    /**
     * Tela ligou (acordar ou ligar). O Fire OS volta ao último app (Spike 1); o RF-01 pede o
     * app principal, ou o bloqueio se ele não estiver liberado.
     */
    fun onScreenOn(elapsedMillis: Long): List<GuardAction> {
        screenOn = true
        lastTickAt = elapsedMillis // o tempo dormindo não conta
        if (isPaused()) return emptyList()
        val main = store.settings().mainApp
        if (main == null || main !in enabledApps()) return listOf(GuardAction.OpenMenu)
        return when (val decision = evaluate(main)) {
            is Decision.Allow -> listOf(GuardAction.OpenApp(main))
            is Decision.Block -> listOf(GuardAction.ShowBlock(decision.reason))
        }
    }

    fun onScreenOff(elapsedMillis: Long) {
        screenOn = false
        persist(elapsedMillis, force = true)
    }

    /** Chamado a cada ~1 s: atualiza o relógio, soma o uso e decide aviso ou bloqueio. */
    fun onTick(elapsedMillis: Long): List<GuardAction> {
        val delta = lastTickAt?.let { elapsedMillis - it } ?: 0L
        lastTickAt = elapsedMillis
        updateHighWaterMark()

        val pkg = currentPackage
        if (!screenOn || isPaused() || currentKind != WindowKind.Controlled || pkg == null) {
            persist(elapsedMillis, force = false)
            return emptyList()
        }

        val decision = evaluate(pkg)
        if (decision is Decision.Block) {
            persist(elapsedMillis, force = true)
            return redirect(elapsedMillis, blockActions(pkg, decision.reason))
        }
        decision as Decision.Allow

        val readable = playback.isAvailable() && KnownApps.isPlaybackVerified(pkg)
        if (CountingPolicy.shouldCount(true, readable, playback.stateOf(pkg))) {
            store.saveUsage(
                UsageAccountant.record(
                    store.usage(), pkg, Duration.ofMillis(delta), clock.now().toLocalDate(), decision.usingCredit,
                ),
            )
        }
        persist(elapsedMillis, force = false)

        if (!decision.warn) {
            warnedFor = null
            return emptyList()
        }
        if (warnedFor == pkg) return emptyList()
        warnedFor = pkg
        return listOf(GuardAction.ShowWarning(decision.remaining ?: Duration.ZERO))
    }

    private fun evaluate(packageName: String): Decision {
        val settings = store.settings()
        val valid = ClockGuard.isValid(clock.now(), store.highWaterMark())
        return PolicyEngine.evaluate(settings.policy, store.usage(), packageName, clock, valid)
    }

    private fun blockActions(packageName: String, reason: BlockReason) =
        listOf(GuardAction.PausePlayback(packageName), GuardAction.ShowBlock(reason))

    /** Espera entre redirecionamentos: o Fire OS manda vários eventos seguidos (Spike 1). */
    private fun redirect(elapsedMillis: Long, actions: List<GuardAction>): List<GuardAction> {
        val last = lastRedirectAt
        if (last != null && elapsedMillis - last in 0 until REDIRECT_COOLDOWN_MILLIS) return emptyList()
        lastRedirectAt = elapsedMillis
        return actions
    }

    private fun enabledApps(): Set<String> =
        store.settings().policy.apps.filter { it.enabled }.map { it.packageName }.toSet()

    private fun isPaused(): Boolean {
        val until = store.pausedUntil() ?: return false
        val now = clock.now()
        // Pausa vale no máximo MAX_PAUSE: relógio adulterado não estende a pausa.
        return now.isBefore(until) && Duration.between(now, until) <= MAX_PAUSE
    }

    private fun updateHighWaterMark() {
        val current = store.highWaterMark()
        val next = ClockGuard.nextHighWaterMark(clock.now(), current) ?: return
        // Grava só quando avança pelo menos 1 min, para não escrever a cada segundo.
        if (current == null || Duration.between(current, next) >= Duration.ofMinutes(1)) {
            store.saveHighWaterMark(next)
        }
    }

    /** Grava o uso em disco a cada PERSIST_INTERVAL ou na hora (tela desligou, bloqueio). */
    private fun persist(elapsedMillis: Long, force: Boolean) {
        if (!force && elapsedMillis - lastPersistAt in 0 until PERSIST_INTERVAL_MILLIS) return
        store.flushUsage()
        lastPersistAt = elapsedMillis
    }

    companion object {
        const val REDIRECT_COOLDOWN_MILLIS = 1_500L
        const val PERSIST_INTERVAL_MILLIS = 10_000L
        val MAX_PAUSE: Duration = Duration.ofMinutes(30)
    }
}
