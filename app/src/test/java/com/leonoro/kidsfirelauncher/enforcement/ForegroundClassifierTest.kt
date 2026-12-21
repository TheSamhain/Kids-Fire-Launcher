package com.leonoro.kidsfirelauncher.enforcement

import com.leonoro.kidsfirelauncher.data.KnownApps
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Testes da classificação das janelas vistas pelo fiscal (RF-02, RF-05, ADR-002).
 */
class ForegroundClassifierTest {

    private val own = "com.leonoro.kidsfirelauncher"
    private val launchable = setOf("tv.pluto.android", "com.amazon.cloud9")
    private val classifier = ForegroundClassifier(
        ownPackage = own,
        launcherPackages = ForegroundClassifier.AMAZON_LAUNCHERS,
        forbiddenPackages = ForegroundClassifier.AMAZON_FORBIDDEN,
        isLaunchableApp = { it in launchable },
    )
    private val enabled = setOf(KnownApps.WHOLPHIN, KnownApps.YOUTUBE)

    // O quê: a Home da Amazon é "launcher".
    // Por quê: é ela que o fiscal redireciona ao menu (RF-02, Spike 1).
    @Test
    fun amazonHomeIsLauncher() {
        assertEquals(WindowKind.Launcher, classifier.classify("com.amazon.tv.launcher", enabled))
    }

    // O quê: app do menu ligado é "controlado"; o nosso app é "próprio".
    // Por quê: só o app controlado passa pelo motor; o nosso menu nunca é bloqueado.
    @Test
    fun enabledAppIsControlledAndOwnIsOwn() {
        assertEquals(WindowKind.Controlled, classifier.classify(KnownApps.YOUTUBE, enabled))
        assertEquals(WindowKind.Own, classifier.classify(own, enabled))
    }

    // O quê: Settings, Appstore, app desligado pelo adulto e outro app abrível são "proibidos".
    // Por quê: RF-05; a criança não pode chegar às configurações nem a apps fora da lista.
    @Test
    fun settingsStoreDisabledAndOtherAppsAreForbidden() {
        assertEquals(WindowKind.Forbidden, classifier.classify("com.amazon.tv.settings.v2", enabled))
        assertEquals(WindowKind.Forbidden, classifier.classify("com.amazon.venezia", enabled))
        assertEquals(WindowKind.Forbidden, classifier.classify("tv.pluto.android", enabled))
    }

    // O quê: app do menu desligado pelo adulto (instalado, abrível) é "proibido".
    // Por quê: desligar um app no RF-06 tem que tirá-lo de verdade, não só do menu.
    @Test
    fun disabledMenuAppIsForbidden() {
        val withDisney = ForegroundClassifier(
            own, ForegroundClassifier.AMAZON_LAUNCHERS, ForegroundClassifier.AMAZON_FORBIDDEN,
        ) { it == KnownApps.DISNEY_PLUS }
        assertEquals(WindowKind.Forbidden, withDisney.classify(KnownApps.DISNEY_PLUS, enabled))
    }

    // O quê: janela sem pacote ou de sistema sem ícone é ignorada.
    // Por quê: teclado e avisos do sistema não podem interromper o vídeo nem parar a contagem.
    @Test
    fun systemWindowsAreIgnored() {
        assertEquals(WindowKind.Ignored, classifier.classify(null, enabled))
        assertEquals(WindowKind.Ignored, classifier.classify("com.amazon.tv.ime", enabled))
    }
}
