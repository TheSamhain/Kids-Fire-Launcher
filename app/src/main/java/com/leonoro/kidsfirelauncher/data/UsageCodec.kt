package com.leonoro.kidsfirelauncher.data

import com.leonoro.kidsfirelauncher.policy.Usage
import java.time.Duration
import java.time.LocalDate

/**
 * Converte o uso do dia para texto e de volta (persistência, RNF-03).
 * Formato: `data|geral_ms|crédito_ms|pacote=ms;pacote=ms`.
 */
object UsageCodec {

    fun encode(usage: Usage): String = listOf(
        usage.date.toString(),
        usage.generalUsed.toMillis().toString(),
        usage.credit.toMillis().toString(),
        usage.perAppUsed.entries.joinToString(";") { "${it.key}=${it.value.toMillis()}" },
    ).joinToString("|")

    /**
     * null = texto corrompido. Quem chama trata como uso cheio do dia (falha fechada,
     * ADR-007): perder o uso salvo não pode dar o dia inteiro de novo.
     */
    fun decode(text: String): Usage? = try {
        val parts = text.split('|')
        require(parts.size == 4)
        val perApp = if (parts[3].isEmpty()) emptyMap() else parts[3].split(';').associate {
            val (pkg, millis) = it.split('=')
            pkg to nonNegativeMillis(millis)
        }
        Usage(
            date = LocalDate.parse(parts[0]),
            generalUsed = nonNegativeMillis(parts[1]),
            perAppUsed = perApp,
            credit = nonNegativeMillis(parts[2]),
        )
    } catch (e: RuntimeException) {
        null
    }

    private fun nonNegativeMillis(text: String): Duration {
        val millis = text.toLong()
        require(millis >= 0)
        return Duration.ofMillis(millis)
    }
}
