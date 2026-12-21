package com.leonoro.kidsfirelauncher.spike

/**
 * Contas de reprodução do Spike 2 (RF-10, RF-13). Protótipo descartável (doc/spikes.md).
 *
 * Kotlin puro (sem `android.*`): recebe os números que o `PlaybackState`/`MediaMetadata`
 * do Android entregam, já convertidos para tipos simples, e roda no teste de JVM.
 * `object` é um singleton, como exportar funções soltas de um módulo JS.
 *
 * Regra geral: dado desconhecido ou inválido → null ("não sei"), nunca um palpite.
 */
object PlaybackMath {

    /**
     * Posição atual estimada. O Android informa a posição só quando o estado muda
     * (play, pausa, avanço); entre os avisos, tocando, ela anda no ritmo de `speed`.
     */
    fun estimatePositionMillis(
        positionMillis: Long,
        updateTimeMillis: Long,
        speed: Float,
        isPlaying: Boolean,
        durationMillis: Long?,
        nowMillis: Long,
    ): Long? {
        // O Android usa -1 (PLAYBACK_POSITION_UNKNOWN) para posição desconhecida.
        if (positionMillis < 0) return null

        // Relógio antes da atualização (salto ou dado estranho): não anda para trás.
        val elapsed = (nowMillis - updateTimeMillis).coerceAtLeast(0L)
        val estimated = if (isPlaying) positionMillis + (elapsed * speed).toLong() else positionMillis

        return if (durationMillis != null && durationMillis > 0) estimated.coerceAtMost(durationMillis) else estimated
    }

    /** Quanto falta para o fim; null se não houver duração (ao vivo) ou posição. */
    fun remainingMillis(positionMillis: Long?, durationMillis: Long?): Long? {
        if (positionMillis == null || durationMillis == null || durationMillis <= 0) return null
        return (durationMillis - positionMillis).coerceAtLeast(0L)
    }
}
