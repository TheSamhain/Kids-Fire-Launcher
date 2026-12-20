package com.leonoro.kidsfirelauncher.policy

/**
 * Decide se o instante atual consome tempo (RF-10, ADR-025).
 */
object CountingPolicy {

    /** Código de "tocando" do `PlaybackState` do Android (STATE_PLAYING). */
    const val STATE_PLAYING = 3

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
