package com.leonoro.kidsfirelauncher.data

import com.leonoro.kidsfirelauncher.policy.AppRule
import com.leonoro.kidsfirelauncher.policy.PolicyConfig
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Testes da lista dinâmica de apps: a grade do adulto e o menu da criança (RF-03, RF-06, ADR-028).
 */
class AppCatalogTest {

    private val installed = listOf(
        InstalledApp("com.b.zoo", "zoo"),
        InstalledApp("com.a.alpha", "Alpha"),
        InstalledApp("com.c.beta", "Beta"),
        InstalledApp("com.d.cartoons", "Cartoons"),
        InstalledApp("com.amazon.venezia", "Appstore"),
    )

    private val settings = AppSettings(
        PolicyConfig(
            apps = listOf(
                AppRule("com.c.beta"),
                AppRule("com.d.cartoons"),
                AppRule("com.a.alpha", enabled = false),
                AppRule("com.gone.app"),
            ),
        ),
        mainApp = "com.d.cartoons",
    )

    // O quê: a grade mostra todos os instalados, liberados primeiro e cada grupo em ordem alfabética.
    // Por quê: pedido do dono; o adulto acha rápido o que já liberou e vê os outros apps do aparelho.
    @Test
    fun gridShowsEnabledFirstThenAlphabetical() {
        val grid = AppCatalog.grid(installed, settings, hidden = setOf("com.amazon.venezia"))
        assertEquals(listOf("com.c.beta", "com.d.cartoons", "com.a.alpha", "com.b.zoo"), grid.map { it.packageName })
        assertEquals(listOf(true, true, false, false), grid.map { it.enabled })
        assertEquals(listOf(false, true, false, false), grid.map { it.isMain })
    }

    // O quê: apps de sistema proibidos (loja, configurações, nosso app) não entram na grade.
    // Por quê: liberar a Appstore ou as configurações abriria a porta para a criança (RF-05).
    @Test
    fun gridHidesForbiddenApps() {
        val grid = AppCatalog.grid(installed, settings, hidden = setOf("com.amazon.venezia", "com.b.zoo"))
        assertEquals(listOf("com.c.beta", "com.d.cartoons", "com.a.alpha"), grid.map { it.packageName })
    }

    // O quê: app que aparece duas vezes (ícone de TV e de celular) entra uma vez só.
    // Por quê: a busca junta duas listas do sistema; card repetido confunde o adulto.
    @Test
    fun gridRemovesDuplicates() {
        val grid = AppCatalog.grid(installed + InstalledApp("com.c.beta", "Beta"), settings, hidden = emptySet())
        assertEquals(1, grid.count { it.packageName == "com.c.beta" })
    }

    // O quê: o menu mostra só liberados e instalados, com o app inicial primeiro.
    // Por quê: a criança vê só o que o adulto liberou; app desinstalado não vira card quebrado.
    @Test
    fun menuShowsEnabledInstalledAppsWithMainFirst() {
        val menu = AppCatalog.menu(installed, settings)
        assertEquals(listOf("com.d.cartoons", "com.c.beta"), menu.map { it.packageName })
    }
}
