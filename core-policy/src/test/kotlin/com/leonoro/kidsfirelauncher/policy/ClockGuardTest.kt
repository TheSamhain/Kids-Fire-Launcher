package com.leonoro.kidsfirelauncher.policy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

/**
 * Testes da detecção de relógio inválido (ADR-007, cenário 16).
 */
class ClockGuardTest {

    private val noon = LocalDateTime.of(2026, 12, 21, 12, 0)

    // O quê: hora anterior à data mínima do app é inválida.
    // Por quê: sem rede, o stick pode acordar com a hora zerada (restricoes.md §1).
    @Test
    fun timeBeforeMinimumIsInvalid() {
        assertFalse(ClockGuard.isValid(LocalDateTime.of(2020, 1, 1, 0, 0), null))
    }

    // O quê: sem marca anterior, uma hora normal é válida.
    // Por quê: primeira execução do app.
    @Test
    fun normalTimeWithoutMarkIsValid() {
        assertTrue(ClockGuard.isValid(noon, null))
    }

    // Cenário 16. O quê: hora que volta mais que a tolerância é inválida.
    // Por quê: voltar o relógio para ontem zeraria a contagem e daria tempo extra.
    @Test
    fun timeGoingBackBeyondToleranceIsInvalid() {
        assertFalse(ClockGuard.isValid(noon.minusMinutes(6), noon))
    }

    // O quê: pequeno ajuste para trás (dentro da tolerância) continua válido.
    // Por quê: a sincronização pela rede corrige alguns segundos; isso não pode bloquear a TV.
    @Test
    fun smallBackwardAdjustmentIsValid() {
        assertTrue(ClockGuard.isValid(noon.minusMinutes(4), noon))
    }

    // O quê: a marca só avança com hora válida e nunca recua.
    // Por quê: a marca é a maior hora vista; recuar apagaria a proteção.
    @Test
    fun highWaterMarkOnlyMovesForward() {
        assertEquals(noon.plusMinutes(1), ClockGuard.nextHighWaterMark(noon.plusMinutes(1), noon))
        assertEquals(noon, ClockGuard.nextHighWaterMark(noon.minusMinutes(2), noon))
        assertEquals(noon, ClockGuard.nextHighWaterMark(noon.minusHours(3), noon))
        assertEquals(null, ClockGuard.nextHighWaterMark(LocalDateTime.of(2020, 1, 1, 0, 0), null))
    }
}
