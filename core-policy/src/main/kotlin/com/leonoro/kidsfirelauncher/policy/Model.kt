package com.leonoro.kidsfirelauncher.policy

import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Relógio injetado (ADR-004). O motor nunca chama `LocalDateTime.now()` direto: quem chama
 * passa um `Clock`, como uma função `now` injetada em JS. Nos testes usamos um relógio fixo.
 */
fun interface Clock {
    /** Data e hora de parede no fuso do aparelho. */
    fun now(): LocalDateTime
}

/**
 * Regra de tempo (RF-07, ADR-005): janela opcional (início e/ou fim) e limite diário opcional.
 * A mesma estrutura serve para a regra geral e para a de cada app (RF-08).
 *
 * `data class` é como um objeto imutável de JS com igualdade por valor e `copy(...)` (spread).
 */
data class TimeRule(
    val windowStart: LocalTime? = null,
    val windowEnd: LocalTime? = null,
    val dailyLimit: Duration? = null,
) {
    /** Lista de problemas da regra; vazia = regra válida. */
    fun validate(): List<RuleError> {
        val errors = mutableListOf<RuleError>()
        windowStart?.let { if (!isInAllowedRange(it)) errors += RuleError.StartOutOfRange }
        windowEnd?.let { if (!isInAllowedRange(it)) errors += RuleError.EndOutOfRange }
        if (windowStart != null && windowEnd != null && !windowEnd.isAfter(windowStart)) {
            errors += RuleError.EndNotAfterStart
        }
        dailyLimit?.let {
            if (it.isNegative || it.isZero || it > Duration.ofHours(24)) errors += RuleError.InvalidLimit
        }
        return errors
    }

    val isValid: Boolean get() = validate().isEmpty()

    /** Verdadeiro se `time` está dentro da janela (início inclusivo, fim exclusivo). */
    fun isInsideWindow(time: LocalTime): Boolean {
        if (windowStart != null && time.isBefore(windowStart)) return false
        if (windowEnd != null && !time.isBefore(windowEnd)) return false
        return true
    }

    private fun isInAllowedRange(time: LocalTime): Boolean =
        !time.isBefore(MIN_TIME) && !time.isAfter(MAX_TIME)

    companion object {
        // ADR-005: horários entre 00:01 e 23:59; a janela nunca atravessa a meia-noite.
        val MIN_TIME: LocalTime = LocalTime.of(0, 1)
        val MAX_TIME: LocalTime = LocalTime.of(23, 59)

        /** Sem janela e sem limite: tudo liberado (cenário 17). */
        val UNRESTRICTED = TimeRule()
    }
}

/** Motivos de uma regra inválida, mostrados ao adulto na tela de configuração (cenário 18). */
enum class RuleError { StartOutOfRange, EndOutOfRange, EndNotAfterStart, InvalidLimit }

/** Regra de um app do menu (RF-08). `enabled = false` tira o app do menu e o bloqueia. */
data class AppRule(
    val packageName: String,
    val enabled: Boolean = true,
    val rule: TimeRule = TimeRule.UNRESTRICTED,
)

/** Configuração completa definida pelo adulto. */
data class PolicyConfig(
    val general: TimeRule = TimeRule.UNRESTRICTED,
    val apps: List<AppRule> = emptyList(),
    /** Antecedência do aviso prévio (RF-11); zero desliga o aviso. */
    val warnBefore: Duration = Duration.ofMinutes(5),
) {
    fun appRule(packageName: String): AppRule? = apps.firstOrNull { it.packageName == packageName }

    val isValid: Boolean get() = general.isValid && apps.all { it.rule.isValid } && !warnBefore.isNegative
}

/**
 * Uso acumulado de um dia. O uso é zerado à meia-noite (RF-07): um `Usage` de outra data
 * vale como vazio. `credit` é o saldo da prorrogação manual (RF-14), que também expira à
 * meia-noite.
 */
data class Usage(
    val date: LocalDate,
    val generalUsed: Duration = Duration.ZERO,
    val perAppUsed: Map<String, Duration> = emptyMap(),
    val credit: Duration = Duration.ZERO,
) {
    fun appUsed(packageName: String): Duration = perAppUsed[packageName] ?: Duration.ZERO

    /** O uso que vale para `today`: o mesmo, se for do dia, ou um uso vazio (virada do dia). */
    fun forDate(today: LocalDate): Usage = if (date == today) this else Usage(today)
}

/** Resultado da avaliação de um app num instante. */
sealed interface Decision {
    /**
     * Pode usar. `remaining` = tempo até a regra mais restritiva bloquear; null = sem limite.
     * `warn` = está dentro da antecedência do aviso prévio (RF-11).
     * `usingCredit` = só está liberado por causa da prorrogação manual (RF-14).
     */
    data class Allow(
        val remaining: Duration?,
        val warn: Boolean = false,
        val usingCredit: Boolean = false,
    ) : Decision

    data class Block(val reason: BlockReason) : Decision
}

enum class BlockReason {
    OutsideWindow,
    DailyLimit,
    AppWindow,
    AppLimit,
    AppNotAllowed,
    InvalidClock,
    InvalidConfig,
}
