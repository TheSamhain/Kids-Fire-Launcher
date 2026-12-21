package com.leonoro.kidsfirelauncher.policy

/**
 * Decide se o instante atual consome tempo (RF-10, ADR-025).
 */
object CountingPolicy {

    /** Código de "tocando" do `PlaybackState` do Android (STATE_PLAYING). */
    const val STATE_PLAYING = 3

    /** Código de "pausado" do `PlaybackState` do Android (STATE_PAUSED). */
    const val STATE_PAUSED = 2

    /**
     * Estado que vale para a contagem. "Tocando" com velocidade 0 (ou negativa) é tratado como
     * pausado: o YouTube informa assim enquanto a criança só navega (visto no stick na v1).
     */
    fun effectiveState(state: Int?, speed: Float?): Int? =
        if (state == STATE_PLAYING && speed != null && speed <= 0f) STATE_PAUSED else state


    /**
     * @param isControlledApp o app em primeiro plano é um app do menu (fora do menu não conta).
     * @param playbackReadable o leitor de reprodução está ligado e o app expõe a sessão de mídia.
     * @param playbackState estado da sessão do app; null = sem sessão agora.
     */
    fun shouldCount(isControlledApp: Boolean, playbackReadable: Boolean, playbackState: Int?): Boolean {
        if (!isControlledApp) return false
        // Sem leitura: conta o primeiro plano inteiro (mais restritivo, ADR-025).
        if (!playbackReadable) return true
        // Com leitura: só "tocando"; pausa, buffering (6) e conectando (8) não contam.
        return playbackState == STATE_PLAYING
    }
}
