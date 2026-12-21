package com.leonoro.kidsfirelauncher.policy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.LocalTime

/**
 * Testes de validação e de janela da regra de tempo (RF-07, ADR-005, cenário 18).
 */
class TimeRuleTest {

    // O quê: janela só com início, só com fim, com os dois ou sem nenhum é válida.
    // Por quê: todas as combinações são permitidas pelo RF-07.
    @Test
    fun allWindowShapesAreValid() {
        assertTrue(TimeRule(windowStart = LocalTime.of(8, 0)).isValid)
        assertTrue(TimeRule(windowEnd = LocalTime.of(19, 0)).isValid)
        assertTrue(TimeRule(LocalTime.of(8, 0), LocalTime.of(19, 0)).isValid)
        assertTrue(TimeRule.UNRESTRICTED.isValid)
    }

    // O quê: fim igual ou antes do início é inválido.
    // Por quê: a janela nunca atravessa a meia-noite (ADR-005).
    @Test
    fun endNotAfterStartIsInvalid() {
        assertEquals(listOf(RuleError.EndNotAfterStart), TimeRule(LocalTime.of(10, 0), LocalTime.of(10, 0)).validate())
        assertEquals(listOf(RuleError.EndNotAfterStart), TimeRule(LocalTime.of(19, 0), LocalTime.of(8, 0)).validate())
    }

    // O quê: 00:00 está fora do intervalo 00:01–23:59.
    // Por quê: meia-noite é a virada do dia, não um horário de janela (ADR-005).
    @Test
    fun midnightIsOutOfRange() {
        assertEquals(listOf(RuleError.StartOutOfRange), TimeRule(windowStart = LocalTime.MIDNIGHT).validate())
        assertEquals(listOf(RuleError.EndOutOfRange), TimeRule(windowEnd = LocalTime.MIDNIGHT).validate())
    }

    // O quê: limite zero ou negativo é inválido.
    // Por quê: cenário 18; para "não liberar nada", o adulto desliga o app.
    @Test
    fun zeroOrNegativeLimitIsInvalid() {
        assertEquals(listOf(RuleError.InvalidLimit), TimeRule(dailyLimit = Duration.ZERO).validate())
        assertEquals(listOf(RuleError.InvalidLimit), TimeRule(dailyLimit = Duration.ofMinutes(-1)).validate())
    }

    // O quê: início inclusivo e fim exclusivo.
    // Por quê: às 10:00 de uma janela 10:00–19:00 libera, e às 19:00 já bloqueia (cenários 2 e 7).
    @Test
    fun windowStartIsInclusiveAndEndExclusive() {
        val rule = TimeRule(LocalTime.of(10, 0), LocalTime.of(19, 0))
        assertTrue(rule.isInsideWindow(LocalTime.of(10, 0)))
        assertTrue(rule.isInsideWindow(LocalTime.of(18, 59, 59)))
        assertFalse(rule.isInsideWindow(LocalTime.of(19, 0)))
        assertFalse(rule.isInsideWindow(LocalTime.of(9, 59, 59)))
    }
}
