package com.leonoro.kidsfirelauncher

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.platform.app.InstrumentationRegistry
import com.leonoro.kidsfirelauncher.ui.theme.KidsFireLauncherTheme
import org.junit.Rule
import org.junit.Test

/**
 * Testes de tela da tela inicial provisória (Fase 0, Spike de ambiente em `doc/spikes.md`).
 * Rodam no emulador Android TV API 28 só a pedido (`./gradlew connectedDebugAndroidTest`, ADR-016).
 */
class HomeScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    // O quê: verifica que a tela inicial mostra o nome do app vindo de strings.xml.
    // Por quê: é o critério do Spike de ambiente ("app instala e abre no stick real"): ao abrir,
    //          o adulto precisa reconhecer de imediato que é o nosso app, e não outra tela do Fire OS.
    @Test
    fun showsAppName() {
        // Dado: o tema do app, o mesmo usado pela MainActivity
        // Quando: a tela inicial é montada
        composeRule.setContent { KidsFireLauncherTheme { HomeScreen() } }

        // Então: o título aparece com o nome definido em app_name
        composeRule.onNodeWithTag(HomeScreenTags.TITLE)
            .assertIsDisplayed()
            .assertTextEquals(context.getString(R.string.app_name))
    }

    // O quê: verifica que o ícone amigável aparece junto do título.
    // Por quê: a usuária não sabe ler (regra 8 do AGENTS.md); mesmo nesta tela provisória,
    //          algo visual deve indicar que a TV está pronta, sem depender do texto.
    @Test
    fun showsFriendlyIcon() {
        // Dado: o tema do app, o mesmo usado pela MainActivity
        // Quando: a tela inicial é montada
        composeRule.setContent { KidsFireLauncherTheme { HomeScreen() } }

        // Então: o ícone está visível
        composeRule.onNodeWithTag(HomeScreenTags.ICON).assertIsDisplayed()
    }
}
