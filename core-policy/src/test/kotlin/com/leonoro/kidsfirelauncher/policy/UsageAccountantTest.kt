package com.leonoro.kidsfirelauncher.policy

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration
import java.time.LocalDate

/**
 * Testes da soma do uso e do crédito da prorrogação manual (RF-08, RF-10, RF-14).
 */
class UsageAccountantTest {

    private val youtube = "com.amazon.firetv.youtube"
    private val today: LocalDate = LocalDate.of(2026, 12, 21)

    // Cenário 4. O quê: o tempo de um app soma no app e no geral.
    // Por quê: o tempo usado em um app também consome o limite geral (RF-08).
    @Test
    fun appTimeAlsoConsumesGeneral() {
        val usage = UsageAccountant.record(Usage(today), youtube, Duration.ofSeconds(2), today, usingCredit = false)
        assertEquals(Duration.ofSeconds(2), usage.generalUsed)
        assertEquals(Duration.ofSeconds(2), usage.appUsed(youtube))
    }

    // Cenário 10. O quê: o primeiro registro depois da meia-noite começa um dia novo.
    // Por quê: o uso é zerado à 00:00 (RF-07).
    @Test
    fun recordOnNewDayStartsFromZero() {
        val yesterday = Usage(today.minusDays(1), Duration.ofHours(2), mapOf(youtube to Duration.ofHours(1)))
        val usage = UsageAccountant.record(yesterday, youtube, Duration.ofSeconds(1), today, usingCredit = false)
        assertEquals(Usage(today, Duration.ofSeconds(1), mapOf(youtube to Duration.ofSeconds(1))), usage)
    }

    // O quê: um salto grande é limitado a MAX_TICK.
    // Por quê: se o aparelho dormir ou o serviço travar, não pode cobrar minutos que ninguém assistiu.
    @Test
    fun largeElapsedIsCapped() {
        val usage = UsageAccountant.record(Usage(today), youtube, Duration.ofMinutes(10), today, usingCredit = false)
        assertEquals(UsageAccountant.MAX_TICK, usage.generalUsed)
    }

    // O quê: tempo negativo não soma nada.
    // Por quê: relógio monotônico com problema não pode "devolver" tempo à criança.
    @Test
    fun negativeElapsedIsIgnored() {
        val usage = UsageAccountant.record(Usage(today), youtube, Duration.ofSeconds(-3), today, usingCredit = false)
        assertEquals(Duration.ZERO, usage.generalUsed)
    }

    // Cenário 15. O quê: usando crédito, o tempo sai do crédito.
    // Por quê: o crédito expira ao esgotar os N minutos de uso (RF-14).
    @Test
    fun usingCreditConsumesCredit() {
        val start = Usage(today, credit = Duration.ofMinutes(15))
        val usage = UsageAccountant.record(start, youtube, Duration.ofSeconds(5), today, usingCredit = true)
        assertEquals(Duration.ofMinutes(15).minusSeconds(5), usage.credit)
    }

    // O quê: o crédito nunca fica negativo.
    // Por quê: saldo negativo viraria dívida no próximo crédito.
    @Test
    fun creditNeverGoesNegative() {
        val start = Usage(today, credit = Duration.ofSeconds(2))
        val usage = UsageAccountant.record(start, youtube, Duration.ofSeconds(5), today, usingCredit = true)
        assertEquals(Duration.ZERO, usage.credit)
    }

    // O quê: conceder crédito soma ao saldo do dia.
    // Por quê: o adulto pode prorrogar mais de uma vez (RF-14).
    @Test
    fun grantCreditAddsToBalance() {
        val start = Usage(today, credit = Duration.ofMinutes(5))
        val usage = UsageAccountant.grantCredit(start, Duration.ofMinutes(15), today)
        assertEquals(Duration.ofMinutes(20), usage.credit)
    }

    // O quê: crédito concedido num dia novo não herda o saldo de ontem.
    // Por quê: o crédito expira à meia-noite (RF-14).
    @Test
    fun grantCreditOnNewDayDropsOldBalance() {
        val start = Usage(today.minusDays(1), credit = Duration.ofMinutes(5))
        val usage = UsageAccountant.grantCredit(start, Duration.ofMinutes(15), today)
        assertEquals(Usage(today, credit = Duration.ofMinutes(15)), usage)
    }
}
