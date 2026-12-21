package com.leonoro.kidsfirelauncher.enforcement

/** O que o fiscal faz com cada janela que aparece. */
enum class WindowKind {
    /** O nosso app (menu, bloqueio, configuração). */
    Own,

    /** Home da Amazon: redireciona ao menu (RF-02, RF-04). */
    Launcher,

    /** App do menu ligado pelo adulto: o motor decide (RF-08). */
    Controlled,

    /** App que a criança não deve usar (Settings, Appstore, app desligado ou fora da lista): vai ao menu (RF-05). */
    Forbidden,

    /** Janela de sistema sem importância (teclado, avisos, Alexa): não muda nada. */
    Ignored,
}

/**
 * Classifica o pacote de uma janela. Kotlin puro: as consultas ao Android entram como funções.
 *
 * @param isLaunchableApp true se o pacote tem ícone na tela de apps (intent de abertura). App
 *        abrível fora da lista é tratado como proibido (RF-05); janelas de sistema sem ícone
 *        (teclado, sobreposições) são ignoradas. Comportamento no Fire OS: NÃO VERIFICADO.
 */
class ForegroundClassifier(
    private val ownPackage: String,
    private val launcherPackages: Set<String>,
    private val forbiddenPackages: Set<String>,
    private val isLaunchableApp: (String) -> Boolean,
) {
    fun classify(packageName: String?, enabledApps: Set<String>): WindowKind = when {
        packageName == null -> WindowKind.Ignored
        packageName == ownPackage -> WindowKind.Own
        packageName in launcherPackages -> WindowKind.Launcher
        packageName in enabledApps -> WindowKind.Controlled
        packageName in forbiddenPackages -> WindowKind.Forbidden
        isLaunchableApp(packageName) -> WindowKind.Forbidden
        else -> WindowKind.Ignored
    }

    companion object {
        /** Home da Amazon (Spike 1: com.amazon.tv.launcher/.ui.HomeActivity_vNext). */
        val AMAZON_LAUNCHERS = setOf("com.amazon.tv.launcher")

        /**
         * Telas de sistema que dão acesso a configurações ou à loja. `settings.v2` e a Appstore
         * foram vistos no stick (Spike 1 e `pm list packages`); as configurações rápidas são
         * NÃO VERIFICADO (o pacote existe no stick, o nome da janela não foi visto).
         */
        val AMAZON_FORBIDDEN = setOf(
            "com.amazon.tv.settings.v2",
            "com.amazon.venezia",
            "com.android.settings",
            "com.amazon.tv.quicksettings.ui",
        )
    }
}
