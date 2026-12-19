package com.leonoro.kidsfirelauncher.spike

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Testes das contas de reprodução do Spike 2 (RF-10, RF-13).
 * O Android informa a posição só quando ela muda de estado; entre um aviso e outro o
 * app precisa estimar. Estas contas dizem se dá para saber "quanto falta para acabar".
 */
class PlaybackMathTest {

    // Verifica: tocando, a posição avança pelo tempo decorrido desde a última atualização.
    // Por quê: o player não avisa a cada segundo; sem extrapolar, o "falta X min" do RF-13 ficaria velho.
    @Test
    fun playingPositionAdvancesWithElapsedTime() {
        val pos = PlaybackMath.estimatePositionMillis(
            positionMillis = 60_000L, updateTimeMillis = 1_000L, speed = 1f,
            isPlaying = true, durationMillis = 600_000L, nowMillis = 11_000L,
        )
        assertEquals(70_000L, pos)
    }

    // Verifica: a velocidade (ex.: 2x) multiplica o avanço.
    // Por quê: avanço rápido muda o ritmo; a estimativa precisa acompanhar.
    @Test
    fun playingPositionUsesSpeed() {
        val pos = PlaybackMath.estimatePositionMillis(
            positionMillis = 0L, updateTimeMillis = 0L, speed = 2f,
            isPlaying = true, durationMillis = 600_000L, nowMillis = 5_000L,
        )
        assertEquals(10_000L, pos)
    }

    // Verifica: pausado, a posição não anda.
    // Por quê: tempo de pausa não pode "consumir" o conteúdo na conta do fim.
    @Test
    fun pausedPositionDoesNotAdvance() {
        val pos = PlaybackMath.estimatePositionMillis(
            positionMillis = 60_000L, updateTimeMillis = 1_000L, speed = 1f,
            isPlaying = false, durationMillis = 600_000L, nowMillis = 100_000L,
        )
        assertEquals(60_000L, pos)
    }

    // Verifica: a estimativa nunca passa da duração.
    // Por quê: passar do fim daria "falta" negativo e poderia confundir a prorrogação.
    @Test
    fun estimatedPositionIsClampedToDuration() {
        val pos = PlaybackMath.estimatePositionMillis(
            positionMillis = 590_000L, updateTimeMillis = 0L, speed = 1f,
            isPlaying = true, durationMillis = 600_000L, nowMillis = 60_000L,
        )
        assertEquals(600_000L, pos)
    }

    // Verifica: relógio "voltando" (agora antes da atualização) não faz a posição recuar.
    // Por quê: o relógio pode ter saltos; na dúvida mantém o último valor conhecido.
    @Test
    fun clockBeforeUpdateKeepsReportedPosition() {
        val pos = PlaybackMath.estimatePositionMillis(
            positionMillis = 60_000L, updateTimeMillis = 10_000L, speed = 1f,
            isPlaying = true, durationMillis = 600_000L, nowMillis = 5_000L,
        )
        assertEquals(60_000L, pos)
    }

    // Verifica: posição desconhecida (o Android usa -1) resulta em null.
    // Por quê: sem dado confiável o sistema não decide prorrogar (ADR-007, na dúvida não age).
    @Test
    fun unknownPositionIsNull() {
        val pos = PlaybackMath.estimatePositionMillis(
            positionMillis = -1L, updateTimeMillis = 0L, speed = 1f,
            isPlaying = true, durationMillis = 600_000L, nowMillis = 1_000L,
        )
        assertNull(pos)
    }

    // Verifica: restante = duração − posição.
    // Por quê: é o número que o RF-13 compara com X minutos para esperar o fim.
    @Test
    fun remainingIsDurationMinusPosition() {
        assertEquals(540_000L, PlaybackMath.remainingMillis(positionMillis = 60_000L, durationMillis = 600_000L))
    }

    // Verifica: sem duração (zero, negativa ou ausente) não há restante.
    // Por quê: conteúdo ao vivo não tem fim; o RF-13 cai na tolerância fixa nesses casos.
    @Test
    fun liveContentHasNoRemaining() {
        assertNull(PlaybackMath.remainingMillis(positionMillis = 60_000L, durationMillis = 0L))
        assertNull(PlaybackMath.remainingMillis(positionMillis = 60_000L, durationMillis = null))
    }

    // Verifica: posição desconhecida também não tem restante.
    // Por quê: mesmo motivo da posição desconhecida, não inventar o fim do conteúdo.
    @Test
    fun unknownPositionHasNoRemaining() {
        assertNull(PlaybackMath.remainingMillis(positionMillis = null, durationMillis = 600_000L))
    }
}
