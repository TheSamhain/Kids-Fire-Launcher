package com.leonoro.kidsfirelauncher.policy

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Testes de "este instante consome tempo?" (RF-10, ADR-025).
 */
class CountingPolicyTest {

    private val paused = 2
    private val buffering = 6
    private val connecting = 8

    // Cenário 6. O quê: fora de um app controlado (menu, outros) nada conta.
    // Por quê: o tempo no menu não conta (RF-08).
    @Test
    fun nothingCountsOutsideControlledApps() {
        assertFalse(CountingPolicy.shouldCount(false, true, CountingPolicy.STATE_PLAYING))
        assertFalse(CountingPolicy.shouldCount(false, false, null))
    }

    // O quê: com leitura de reprodução, conta só tocando.
    // Por quê: ADR-025, só o vídeo tocando consome o limite.
    @Test
    fun readableAppCountsOnlyWhilePlaying() {
        assertTrue(CountingPolicy.shouldCount(true, true, CountingPolicy.STATE_PLAYING))
    }

    // Cenário 6a. O quê: pausa, navegação (sem sessão), buffering e conectando não contam.
    // Por quê: ADR-025 (dono, 2026-12-19): carregando ou buffering não conta.
    @Test
    fun readableAppDoesNotCountWhenNotPlaying() {
        assertFalse(CountingPolicy.shouldCount(true, true, paused))
        assertFalse(CountingPolicy.shouldCount(true, true, null))
        assertFalse(CountingPolicy.shouldCount(true, true, buffering))
        assertFalse(CountingPolicy.shouldCount(true, true, connecting))
    }

    // O quê: sem leitura (Moonfin, ou leitor desligado), conta todo o tempo em primeiro plano.
    // Por quê: ADR-025; desligar o leitor não pode dar tempo ilimitado.
    @Test
    fun unreadableAppCountsWholeForegroundTime() {
        assertTrue(CountingPolicy.shouldCount(true, false, null))
        assertTrue(CountingPolicy.shouldCount(true, false, paused))
    }
}
