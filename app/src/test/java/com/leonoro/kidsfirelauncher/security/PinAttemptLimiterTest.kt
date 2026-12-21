package com.leonoro.kidsfirelauncher.security

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Testes do bloqueio progressivo de tentativas do PIN (doc/seguranca.md).
 */
class PinAttemptLimiterTest {

    private val wall = 1_000_000_000L
    private val elapsed = 50_000L

    private fun fail(times: Int, start: PinAttemptState = PinAttemptState()): PinAttemptState {
        var state = start
        repeat(times) { state = PinAttemptLimiter.onFailure(state, wall, elapsed) }
        return state
    }

    // O quê: até 4 erros não há espera.
    // Por quê: o adulto pode errar algumas vezes sem ser punido.
    @Test
    fun fourFailuresDoNotLock() {
        assertEquals(0L, PinAttemptLimiter.remainingLockMillis(fail(4), wall, elapsed))
    }

    // O quê: no 5º erro, espera de 30 s.
    // Por quê: adivinhar 1 milhão de PINs pelo controle fica inviável (seguranca.md).
    @Test
    fun fifthFailureLocksThirtySeconds() {
        assertEquals(30_000L, PinAttemptLimiter.remainingLockMillis(fail(5), wall, elapsed))
    }

    // O quê: a cada nova rodada de 5 erros a espera dobra.
    // Por quê: bloqueio progressivo (seguranca.md).
    @Test
    fun lockDoublesEachRound() {
        assertEquals(60_000L, PinAttemptLimiter.remainingLockMillis(fail(10), wall, elapsed))
        assertEquals(120_000L, PinAttemptLimiter.remainingLockMillis(fail(15), wall, elapsed))
    }

    // O quê: a espera nunca passa de 1 h.
    // Por quê: o adulto não pode ficar trancado fora da configuração por dias.
    @Test
    fun lockIsCappedAtOneHour() {
        assertEquals(PinAttemptLimiter.MAX_LOCK_MILLIS, PinAttemptLimiter.remainingLockMillis(fail(100), wall, elapsed))
    }

    // O quê: a espera acaba depois do tempo, pelo relógio monotônico.
    // Por quê: o bloqueio é temporário.
    @Test
    fun lockExpires() {
        val state = fail(5)
        assertEquals(0L, PinAttemptLimiter.remainingLockMillis(state, wall + 30_000L, elapsed + 30_000L))
    }

    // O quê: depois de um reboot (monotônico recomeça), o relógio de parede mantém o bloqueio.
    // Por quê: reiniciar o stick não pode zerar o bloqueio (contador persistente).
    @Test
    fun rebootDoesNotClearLock() {
        val state = fail(5)
        assertEquals(20_000L, PinAttemptLimiter.remainingLockMillis(state, wall + 10_000L, 1_000L))
    }

    // O quê: relógio de parede voltando para trás não alonga a espera além da duração.
    // Por quê: mexer no relógio não pode trancar o adulto por mais tempo.
    @Test
    fun wallClockGoingBackIsCapped() {
        val state = fail(5)
        assertEquals(30_000L, PinAttemptLimiter.remainingLockMillis(state, wall - 999_999L, elapsed))
    }

    // O quê: acertar o PIN zera o contador.
    // Por quê: erros antigos não devem somar com os de outro dia.
    @Test
    fun successResets() {
        assertEquals(PinAttemptState(), PinAttemptLimiter.onSuccess())
    }
}
