package com.leonoro.kidsfirelauncher.ui

import com.leonoro.kidsfirelauncher.data.AppSettings
import com.leonoro.kidsfirelauncher.policy.AppRule
import com.leonoro.kidsfirelauncher.policy.TimeRule
import java.time.Duration
import java.time.LocalTime

/**
 * Contas dos controles da tela do adulto (D-pad esquerda/direita mudam o valor; centro liga
 * ou desliga). Kotlin puro, testado na JVM (SettingsEditorTest).
 */
object SettingsEditor {

    const val TIME_STEP_MINUTES = 15L
    const val LIMIT_STEP_MINUTES = 15L
    const val MAX_LIMIT_MINUTES = 12 * 60L

    // Dentro de 00:01–23:59 (ADR-005), em passos de 15 min.
    val FIRST_TIME: LocalTime = LocalTime.of(0, 15)
    val LAST_TIME: LocalTime = LocalTime.of(23, 45)
    val DEFAULT_START: LocalTime = LocalTime.of(8, 0)
    val DEFAULT_END: LocalTime = LocalTime.of(20, 0)
    val DEFAULT_LIMIT: Duration = Duration.ofHours(1)

    /** Avança ou recua um horário, sem passar dos extremos. */
    fun stepTime(time: LocalTime, forward: Boolean): LocalTime {
        val minutes = time.toSecondOfDay() / 60L + if (forward) TIME_STEP_MINUTES else -TIME_STEP_MINUTES
        val clamped = minutes.coerceIn(FIRST_TIME.toSecondOfDay() / 60L, LAST_TIME.toSecondOfDay() / 60L)
        return LocalTime.of((clamped / 60).toInt(), (clamped % 60).toInt())
    }

    /** Avança ou recua um limite diário, entre 15 min e 12 h. */
    fun stepLimit(limit: Duration, forward: Boolean): Duration {
        val minutes = limit.toMinutes() + if (forward) LIMIT_STEP_MINUTES else -LIMIT_STEP_MINUTES
        return Duration.ofMinutes(minutes.coerceIn(LIMIT_STEP_MINUTES, MAX_LIMIT_MINUTES))
    }

    /** Opções da prorrogação manual: de 10 em 10 min, de 10 a 60 (KAN-12, ADR-029). */
    const val EXTENSION_STEP = 10
    val EXTENSION_OPTIONS: List<Int> = (10..60 step EXTENSION_STEP).toList()

    /** Valor salvo fora das opções (ex.: 15, de antes da KAN-12) vira a opção mais próxima. */
    fun normalizeExtension(minutes: Int): Int =
        ((minutes + EXTENSION_STEP / 2) / EXTENSION_STEP * EXTENSION_STEP)
            .coerceIn(EXTENSION_OPTIONS.first(), EXTENSION_OPTIONS.last())

    /** Avança ou recua o padrão da prorrogação entre as opções. */
    fun stepExtension(minutes: Int, forward: Boolean): Int {
        val current = normalizeExtension(minutes)
        // Valor antigo fora das opções: o primeiro passo só o encaixa na opção mais próxima.
        if (current != minutes) return current
        return stepMinutes(current, forward, EXTENSION_STEP, EXTENSION_OPTIONS.first(), EXTENSION_OPTIONS.last())
    }

    /** Minutos simples (aviso, prorrogação), entre min e max. */
    fun stepMinutes(value: Int, forward: Boolean, step: Int, min: Int, max: Int): Int =
        (value + if (forward) step else -step).coerceIn(min, max)

    /**
     * Liga ou desliga um app. App sem regra ganha uma, sem limite; desligar guarda a regra
     * (religar não perde os horários) e tira o "abrir ao ligar" se for o app inicial.
     */
    fun setEnabled(settings: AppSettings, packageName: String, enabled: Boolean): AppSettings {
        val updated = updateApp(settings, packageName) { it.copy(enabled = enabled) }
        return if (!enabled && settings.mainApp == packageName) updated.copy(mainApp = null) else updated
    }

    /** Marca ou desmarca o app que abre ao ligar. Só um por vez; marcar também libera o app. */
    fun toggleMain(settings: AppSettings, packageName: String): AppSettings =
        if (settings.mainApp == packageName) {
            settings.copy(mainApp = null)
        } else {
            setEnabled(settings, packageName, enabled = true).copy(mainApp = packageName)
        }

    fun setRule(settings: AppSettings, packageName: String, rule: TimeRule): AppSettings =
        updateApp(settings, packageName) { it.copy(rule = rule) }

    private fun updateApp(settings: AppSettings, packageName: String, change: (AppRule) -> AppRule): AppSettings {
        val apps = settings.policy.apps
        val newApps = if (apps.any { it.packageName == packageName }) {
            apps.map { if (it.packageName == packageName) change(it) else it }
        } else {
            apps + change(AppRule(packageName))
        }
        return settings.copy(policy = settings.policy.copy(apps = newApps))
    }

    fun toggleStart(rule: TimeRule) = rule.copy(windowStart = if (rule.windowStart == null) DEFAULT_START else null)
    fun toggleEnd(rule: TimeRule) = rule.copy(windowEnd = if (rule.windowEnd == null) DEFAULT_END else null)
    fun toggleLimit(rule: TimeRule) = rule.copy(dailyLimit = if (rule.dailyLimit == null) DEFAULT_LIMIT else null)
}
