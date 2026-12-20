package com.leonoro.kidsfirelauncher.data

import com.leonoro.kidsfirelauncher.policy.AppRule
import com.leonoro.kidsfirelauncher.policy.PolicyConfig
import com.leonoro.kidsfirelauncher.policy.TimeRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.LocalTime

/**
 * Testes da gravação da configuração do adulto (RF-06, RNF-03).
 */
class SettingsCodecTest {

    // O quê: o que é gravado volta igual, com janela, limite, app desligado e aviso.
    // Por quê: perder ou trocar uma regra ao reiniciar o stick mudaria o que a criança pode ver.
    @Test
    fun roundTripKeepsEverything() {
        val settings = AppSettings(
            policy = PolicyConfig(
                general = TimeRule(LocalTime.of(10, 0), LocalTime.of(19, 0), Duration.ofHours(2)),
                apps = listOf(
                    AppRule(KnownApps.WHOLPHIN),
                    AppRule(KnownApps.DISNEY_PLUS, enabled = false),
                    AppRule(KnownApps.YOUTUBE, rule = TimeRule(windowEnd = LocalTime.of(12, 0), dailyLimit = Duration.ofMinutes(30))),
                    AppRule(KnownApps.MOONFIN),
                ),
                warnBefore = Duration.ofMinutes(3),
            ),
            extensionMinutes = 20,
            mainApp = KnownApps.WHOLPHIN,
        )
        assertEquals(settings, SettingsCodec.decode(SettingsCodec.encode(settings)))
    }

    // O quê: o padrão (primeira instalação) ida e volta, sem nenhum app liberado e sem app inicial.
    // Por quê: o app é para qualquer Fire TV; nada fica liberado sem o adulto escolher
    //          (decisão do dono, 2026-12-19, ADR-028).
    @Test
    fun defaultsRoundTripAndEnableNothing() {
        val defaults = AppSettings.defaults()
        assertEquals(defaults, SettingsCodec.decode(SettingsCodec.encode(defaults)))
        assertTrue(defaults.policy.apps.isEmpty())
        assertNull(defaults.mainApp)
        assertEquals(TimeRule.UNRESTRICTED, defaults.policy.general)
    }

    // O quê: texto gravado antes da chave "main" ainda é lido, sem app inicial.
    // Por quê: atualizar o app não pode apagar a configuração que o adulto já fez.
    @Test
    fun textWithoutMainKeyHasNoMainApp() {
        val decoded = SettingsCodec.decode("v=1\nwarn=5\next=15\ngeneral=-,-,-\napp.a.b=1,-,-,-")
        assertEquals(listOf(AppRule("a.b")), decoded?.policy?.apps)
        assertNull(decoded?.mainApp)
    }

    // O quê: a ordem dos apps gravada é a ordem lida (nada de lista fixa no meio).
    // Por quê: a lista agora é dinâmica; o código não conhece os apps de antemão.
    @Test
    fun appOrderIsKept() {
        val settings = AppSettings(PolicyConfig(apps = listOf(AppRule("z.app"), AppRule("a.app"))))
        assertEquals(listOf("z.app", "a.app"), SettingsCodec.decode(SettingsCodec.encode(settings))?.policy?.apps?.map { it.packageName })
    }

    // O quê: texto corrompido ou de outra versão vira null.
    // Por quê: quem chama aplica a falha fechada (ADR-007) em vez de usar uma regra pela metade.
    @Test
    fun corruptedTextIsRejected() {
        assertNull(SettingsCodec.decode(""))
        assertNull(SettingsCodec.decode("v=2\nwarn=5\next=15\ngeneral=-,-,-"))
        assertNull(SettingsCodec.decode("v=1\nwarn=5\next=15\ngeneral=10:00,-"))
        assertNull(SettingsCodec.decode("v=1\nwarn=-1\next=15\ngeneral=-,-,-"))
        assertNull(SettingsCodec.decode("v=1\nwarn=5\next=15\ngeneral=-,-,-\napp.x=2,-,-,-"))
    }
}
