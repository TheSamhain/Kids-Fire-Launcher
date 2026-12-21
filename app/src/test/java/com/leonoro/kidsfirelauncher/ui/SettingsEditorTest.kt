package com.leonoro.kidsfirelauncher.ui

import com.leonoro.kidsfirelauncher.data.AppSettings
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
 * Testes dos controles da tela de configuração (RF-06, RF-07).
 */
class SettingsEditorTest {

    // O quê: horário anda de 15 em 15 min nos dois sentidos.
    // Por quê: o adulto ajusta pelo D-pad, sem teclado.
    @Test
    fun timeStepsByFifteenMinutes() {
        assertEquals(LocalTime.of(8, 15), SettingsEditor.stepTime(LocalTime.of(8, 0), forward = true))
        assertEquals(LocalTime.of(7, 45), SettingsEditor.stepTime(LocalTime.of(8, 0), forward = false))
    }

    // O quê: o horário nunca sai de 00:15–23:45.
    // Por quê: horários fora de 00:01–23:59 são inválidos (ADR-005); o controle não deixa criar regra inválida.
    @Test
    fun timeStaysInsideValidRange() {
        assertEquals(LocalTime.of(0, 15), SettingsEditor.stepTime(LocalTime.of(0, 15), forward = false))
        assertEquals(LocalTime.of(23, 45), SettingsEditor.stepTime(LocalTime.of(23, 45), forward = true))
        assertTrue(TimeRule(windowStart = SettingsEditor.FIRST_TIME, windowEnd = SettingsEditor.LAST_TIME).isValid)
    }

    // O quê: o limite anda de 15 em 15 min, entre 15 min e 12 h.
    // Por quê: limite zero é inválido (cenário 18); para bloquear tudo, o adulto desliga o app.
    @Test
    fun limitStaysPositiveAndBounded() {
        assertEquals(Duration.ofMinutes(15), SettingsEditor.stepLimit(Duration.ofMinutes(15), forward = false))
        assertEquals(Duration.ofMinutes(75), SettingsEditor.stepLimit(Duration.ofHours(1), forward = true))
        assertEquals(Duration.ofHours(12), SettingsEditor.stepLimit(Duration.ofHours(12), forward = true))
    }

    // O quê: o botão central liga e desliga início, fim e limite, com valores padrão.
    // Por quê: cada parte da regra é opcional (RF-07).
    @Test
    fun togglesTurnPartsOnAndOff() {
        val on = SettingsEditor.toggleLimit(SettingsEditor.toggleEnd(SettingsEditor.toggleStart(TimeRule.UNRESTRICTED)))
        assertEquals(TimeRule(LocalTime.of(8, 0), LocalTime.of(20, 0), Duration.ofHours(1)), on)
        assertTrue(on.isValid)
        assertNull(SettingsEditor.toggleStart(on).windowStart)
    }

    // O quê: minutos simples respeitam mínimo e máximo.
    // Por quê: aviso prévio (0 desliga) e prorrogação não podem ficar negativos.
    @Test
    fun minutesAreClamped() {
        assertEquals(0, SettingsEditor.stepMinutes(0, forward = false, step = 1, min = 0, max = 30))
        assertEquals(30, SettingsEditor.stepMinutes(30, forward = true, step = 1, min = 0, max = 30))
        assertEquals(20, SettingsEditor.stepMinutes(15, forward = true, step = 5, min = 5, max = 120))
    }

    // O quê: liberar um app que ainda não tem regra cria a regra dele, sem limite.
    // Por quê: lista dinâmica (ADR-028): o app novo do aparelho só passa a existir na config ao ser liberado.
    @Test
    fun enablingNewAppAddsRule() {
        val result = SettingsEditor.setEnabled(AppSettings.defaults(), "com.x.app", enabled = true)
        assertEquals(listOf(AppRule("com.x.app")), result.policy.apps)
    }

    // O quê: desligar o app inicial desliga também o "abrir ao ligar", e a regra dele fica guardada.
    // Por quê: app desligado não pode abrir sozinho (RF-01); religar não deve perder os horários.
    @Test
    fun disablingMainAppClearsMainAndKeepsRule() {
        val rule = TimeRule(dailyLimit = Duration.ofMinutes(30))
        val start = AppSettings(PolicyConfig(apps = listOf(AppRule("com.x.app", rule = rule))), mainApp = "com.x.app")
        val result = SettingsEditor.setEnabled(start, "com.x.app", enabled = false)
        assertNull(result.mainApp)
        assertEquals(listOf(AppRule("com.x.app", enabled = false, rule = rule)), result.policy.apps)
    }

    // O quê: marcar "abrir ao ligar" libera o app e desmarca o anterior; marcar de novo desmarca.
    // Por quê: só um app abre ao ligar (decisão do dono, 2026-12-19).
    @Test
    fun toggleMainKeepsOnlyOne() {
        val start = AppSettings(PolicyConfig(apps = listOf(AppRule("a"))), mainApp = "a")
        val moved = SettingsEditor.toggleMain(start, "b")
        assertEquals("b", moved.mainApp)
        assertTrue(moved.policy.appRule("b")!!.enabled)
        assertNull(SettingsEditor.toggleMain(moved, "b").mainApp)
    }

    // O quê: trocar a regra de um app muda só aquele app.
    // Por quê: a tela de cada app edita só a regra dele.
    @Test
    fun setRuleChangesOnlyThatApp() {
        val start = AppSettings(PolicyConfig(apps = listOf(AppRule("a"), AppRule("b"))))
        val rule = TimeRule(windowStart = LocalTime.of(9, 0))
        val result = SettingsEditor.setRule(start, "b", rule)
        assertEquals(listOf(AppRule("a"), AppRule("b", rule = rule)), result.policy.apps)
    }
    // O quê: a tela de prorrogação oferece de 10 em 10 min, de 10 a 60.
    // Por quê: decisão do dono (KAN-12, ADR-029) para a prorrogação manual (RF-14).
    @Test
    fun extensionOptionsGoFromTenToSixtyByTen() {
        assertEquals(listOf(10, 20, 30, 40, 50, 60), SettingsEditor.EXTENSION_OPTIONS)
    }

    // O quê: o valor padrão da prorrogação anda de 10 em 10 e não sai de 10–60.
    // Por quê: o adulto não pode configurar um padrão fora das opções da tela de prorrogação.
    @Test
    fun extensionDefaultStepsByTenWithinRange() {
        assertEquals(20, SettingsEditor.stepExtension(10, forward = true))
        assertEquals(10, SettingsEditor.stepExtension(10, forward = false))
        assertEquals(60, SettingsEditor.stepExtension(60, forward = true))
        assertEquals(50, SettingsEditor.stepExtension(60, forward = false))
    }

    // O quê: valor salvo antes da KAN-12 (ex.: 15, 5, 120) vira a opção válida mais próxima.
    // Por quê: o stick já tem configuração salva com 15 min; ela continua funcionando sem reconfigurar.
    @Test
    fun oldExtensionValueIsNormalized() {
        assertEquals(20, SettingsEditor.normalizeExtension(15))
        assertEquals(10, SettingsEditor.normalizeExtension(5))
        assertEquals(60, SettingsEditor.normalizeExtension(120))
        assertEquals(30, SettingsEditor.normalizeExtension(30))
        assertEquals(20, SettingsEditor.stepExtension(15, forward = false))
    }

    // O quê: a primeira instalação sugere 10 min de prorrogação.
    // Por quê: o antigo padrão (15) não é mais uma opção válida (KAN-12).
    @Test
    fun defaultExtensionIsTenMinutes() {
        assertEquals(10, AppSettings.defaults().extensionMinutes)
    }
}
