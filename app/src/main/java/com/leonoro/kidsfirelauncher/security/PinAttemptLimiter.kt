package com.leonoro.kidsfirelauncher.security

/**
 * Estado do limitador de tentativas do PIN. Fica salvo (persistente): reiniciar o stick
 * não zera o bloqueio (doc/seguranca.md).
 *
 * @param lockStartElapsedMillis início do bloqueio no relógio monotônico (zera no reboot).
 * @param lockUntilWallMillis fim do bloqueio no relógio de parede (sobrevive ao reboot).
 */
data class PinAttemptState(
    val failures: Int = 0,
    val lockDurationMillis: Long = 0,
    val lockStartElapsedMillis: Long = 0,
    val lockUntilWallMillis: Long = 0,
)

/**
 * Bloqueio progressivo (doc/seguranca.md): a cada 5 erros, espera de 30 s, dobrando a cada
 * nova rodada, até 1 h. Funções puras, como um reducer.
 */
object PinAttemptLimiter {

    const val FAILURES_PER_ROUND = 5
    const val BASE_LOCK_MILLIS = 30_000L
    const val MAX_LOCK_MILLIS = 3_600_000L

    /** Quanto falta para poder tentar de novo; 0 = liberado. */
    fun remainingLockMillis(state: PinAttemptState, wallNowMillis: Long, elapsedNowMillis: Long): Long {
        val duration = state.lockDurationMillis
        if (duration <= 0) return 0
        // Relógio monotônico: confiável enquanto o aparelho não reinicia.
        val byElapsed = if (elapsedNowMillis >= state.lockStartElapsedMillis) {
            state.lockStartElapsedMillis + duration - elapsedNowMillis
        } else {
            0L // reiniciou: o monotônico recomeçou, vale o relógio de parede
        }
        // Relógio de parede: sobrevive ao reboot; limitado à duração caso volte para trás.
        val byWall = state.lockUntilWallMillis - wallNowMillis
        return maxOf(byElapsed, byWall).coerceIn(0L, duration)
    }

    fun onFailure(state: PinAttemptState, wallNowMillis: Long, elapsedNowMillis: Long): PinAttemptState {
        val failures = state.failures + 1
        if (failures % FAILURES_PER_ROUND != 0) return state.copy(failures = failures)
        val round = failures / FAILURES_PER_ROUND
        val duration = lockDurationForRound(round)
        return PinAttemptState(
            failures = failures,
            lockDurationMillis = duration,
            lockStartElapsedMillis = elapsedNowMillis,
            lockUntilWallMillis = wallNowMillis + duration,
        )
    }

    fun onSuccess(): PinAttemptState = PinAttemptState()

    private fun lockDurationForRound(round: Int): Long {
        var duration = BASE_LOCK_MILLIS
        repeat(round - 1) {
            duration = (duration * 2).coerceAtMost(MAX_LOCK_MILLIS)
        }
        return duration
    }
}
