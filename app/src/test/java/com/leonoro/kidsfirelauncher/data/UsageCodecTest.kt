package com.leonoro.kidsfirelauncher.data

import com.leonoro.kidsfirelauncher.policy.Usage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Duration
import java.time.LocalDate

/**
 * Testes da gravação do uso do dia (RNF-03: o uso do dia sobrevive a reboot).
 */
class UsageCodecTest {

    // O quê: uso com vários apps e crédito ida e volta igual.
    // Por quê: reiniciar o stick no meio do dia não pode zerar o tempo usado (roteiro manual).
    @Test
    fun roundTripKeepsEverything() {
        val usage = Usage(
            date = LocalDate.of(2026, 12, 21),
            generalUsed = Duration.ofMillis(123_456),
            perAppUsed = mapOf(KnownApps.YOUTUBE to Duration.ofMillis(100_000), KnownApps.WHOLPHIN to Duration.ofMillis(23_456)),
            credit = Duration.ofMinutes(15),
        )
        assertEquals(usage, UsageCodec.decode(UsageCodec.encode(usage)))
    }

    // O quê: uso vazio (dia novo) ida e volta.
    // Por quê: é o estado mais comum depois da meia-noite.
    @Test
    fun emptyUsageRoundTrip() {
        val usage = Usage(LocalDate.of(2026, 12, 21))
        assertEquals(usage, UsageCodec.decode(UsageCodec.encode(usage)))
    }

    // O quê: texto corrompido ou com valor negativo vira null.
    // Por quê: quem chama trata como uso esgotado (falha fechada), não como dia zerado.
    @Test
    fun corruptedTextIsRejected() {
        assertNull(UsageCodec.decode(""))
        assertNull(UsageCodec.decode("2026-12-21|10|0"))
        assertNull(UsageCodec.decode("2026-13-40|10|0|"))
        assertNull(UsageCodec.decode("2026-12-21|-5|0|"))
        assertNull(UsageCodec.decode("2026-12-21|10|0|a=b"))
    }
}
