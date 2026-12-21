package com.leonoro.kidsfirelauncher.data

/**
 * Apps cuja leitura de reprodução foi verificada no Spike 2. A lista de apps do menu não é
 * mais fixa (ADR-028): isto só decide como contar o tempo de cada app (ADR-025).
 */
object KnownApps {
    const val WHOLPHIN = "com.github.damontecres.wholphin"
    const val MOONFIN = "org.moonfin.androidtv"
    const val DISNEY_PLUS = "com.disney.disneyplus"
    const val YOUTUBE = "com.amazon.firetv.youtube"

    /**
     * Leitura de estado verificada no stick: conta só "tocando". Qualquer outro app (inclusive o
     * Moonfin, sem sessão legível) conta o tempo inteiro em primeiro plano.
     */
    private val PLAYBACK_VERIFIED = setOf(WHOLPHIN, DISNEY_PLUS, YOUTUBE)

    fun isPlaybackVerified(packageName: String): Boolean = packageName in PLAYBACK_VERIFIED
}
