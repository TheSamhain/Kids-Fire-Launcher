package com.leonoro.kidsfirelauncher.policy

import java.time.Duration
import java.time.LocalDateTime

/**
 * Detecta relógio inválido (ADR-007, cenário 16): hora anterior à data mínima do app, ou hora
 * que voltou para trás em relação à maior hora já vista ("marca d'água").
 */
object ClockGuard {

    /** Nenhuma hora válida pode ser anterior a esta (o app não existia antes). */
    val MIN_VALID: LocalDateTime = LocalDateTime.of(2026, 12, 1, 0, 0)

    /** Folga para ajustes normais do relógio pela rede. */
    val TOLERANCE: Duration = Duration.ofMinutes(5)

    fun isValid(now: LocalDateTime, highWaterMark: LocalDateTime?): Boolean {
        if (now.isBefore(MIN_VALID)) return false
        if (highWaterMark != null && now.isBefore(highWaterMark.minus(TOLERANCE))) return false
        return true
    }

    /** Nova marca d'água: avança só com hora válida e maior que a marca atual. */
    fun nextHighWaterMark(now: LocalDateTime, highWaterMark: LocalDateTime?): LocalDateTime? {
        if (!isValid(now, highWaterMark)) return highWaterMark
        return if (highWaterMark == null || now.isAfter(highWaterMark)) now else highWaterMark
    }
}
