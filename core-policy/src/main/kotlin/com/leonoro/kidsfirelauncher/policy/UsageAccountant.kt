package com.leonoro.kidsfirelauncher.policy

import java.time.Duration
import java.time.LocalDate

/**
 * Soma o tempo de uso (RF-08, RF-10) e controla o crédito da prorrogação manual (RF-14).
 * Funções puras: recebem um `Usage` e devolvem outro, como um reducer do Redux.
 */
object UsageAccountant {

    /** Maior trecho somado de uma vez; protege contra saltos (aparelho dormiu, serviço travou). */
    val MAX_TICK: Duration = Duration.ofSeconds(5)

    fun record(
        usage: Usage,
        packageName: String,
        elapsed: Duration,
        today: LocalDate,
        usingCredit: Boolean,
    ): Usage {
        val current = usage.forDate(today)
        // Negativo vira zero; salto grande vira MAX_TICK.
        val tick = elapsed.coerceIn(Duration.ZERO, MAX_TICK)
        if (tick.isZero) return current
        val credit = if (usingCredit) current.credit.minus(tick).coerceAtLeast(Duration.ZERO) else current.credit
        return current.copy(
            generalUsed = current.generalUsed.plus(tick),
            perAppUsed = current.perAppUsed + (packageName to current.appUsed(packageName).plus(tick)),
            credit = credit,
        )
    }

    /** Soma `amount` ao crédito do dia (RF-14). Crédito de outro dia já expirou. */
    fun grantCredit(usage: Usage, amount: Duration, today: LocalDate): Usage {
        val current = usage.forDate(today)
        return current.copy(credit = current.credit.plus(amount.coerceAtLeast(Duration.ZERO)))
    }
}
