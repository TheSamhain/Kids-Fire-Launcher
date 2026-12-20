package com.leonoro.kidsfirelauncher

import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.lifecycleScope
import com.leonoro.kidsfirelauncher.data.AppCatalog
import com.leonoro.kidsfirelauncher.data.Repository
import com.leonoro.kidsfirelauncher.policy.Decision
import com.leonoro.kidsfirelauncher.ui.AdultActivity
import com.leonoro.kidsfirelauncher.ui.BlockActivity
import com.leonoro.kidsfirelauncher.ui.InstalledApps
import com.leonoro.kidsfirelauncher.ui.MenuEntry
import com.leonoro.kidsfirelauncher.ui.MenuScreen
import com.leonoro.kidsfirelauncher.ui.decisionFor
import com.leonoro.kidsfirelauncher.ui.theme.KidsFireLauncherTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Menu da criança (RF-03). `setContent` é como o `root.render(<App />)` do React: monta a
 * árvore de Composables dentro da Activity. O estado `entries` é como um `useState` fora do
 * componente: ao trocar o valor, a tela redesenha.
 */
class MainActivity : ComponentActivity() {

    private val entries = mutableStateOf<List<MenuEntry>>(emptyList())

    // Gesto oculto do adulto: botão Menu (≡) 3 vezes em até 2 s (proposta, pendencias.md).
    private val menuPresses = ArrayDeque<Long>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Voltar no menu não faz nada: sair daqui mostraria a Home da Amazon (RF-02, RF-04).
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = Unit
        })
        setContent {
            KidsFireLauncherTheme {
                MenuScreen(entries.value, ::open)
            }
        }
        // Atualiza o cadeado dos cards enquanto o menu está aberto (janela pode abrir ou fechar).
        lifecycleScope.launch {
            while (true) {
                delay(REFRESH_MILLIS)
                refresh()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    // O botão Menu não é usado pelas telas em Compose, então chega aqui (como um keydown global).
    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean =
        keyCode == KeyEvent.KEYCODE_MENU || super.onKeyDown(keyCode, event)

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        if (keyCode != KeyEvent.KEYCODE_MENU) return super.onKeyUp(keyCode, event)
        onMenuPressed()
        return true
    }

    private fun onMenuPressed() {
        val now = SystemClock.elapsedRealtime()
        menuPresses.addLast(now)
        while (menuPresses.isNotEmpty() && now - menuPresses.first() > GESTURE_WINDOW_MILLIS) menuPresses.removeFirst()
        if (menuPresses.size >= GESTURE_PRESSES) {
            menuPresses.clear()
            startActivity(AdultActivity.intent(this, AdultActivity.Mode.Settings))
        }
    }

    private fun refresh() {
        val settings = Repository.get(this).settings()
        // Liberados e instalados, app inicial primeiro (AppCatalog, ADR-028).
        entries.value = AppCatalog.menu(InstalledApps.query(packageManager), settings).map { app ->
            MenuEntry(
                packageName = app.packageName,
                label = app.label,
                image = InstalledApps.image(packageManager, app.packageName),
                allowed = decisionFor(this, app.packageName) is Decision.Allow,
            )
        }
    }

    private fun open(entry: MenuEntry) {
        val decision = decisionFor(this, entry.packageName)
        if (decision is Decision.Block) {
            startActivity(BlockActivity.intent(this, decision.reason))
            return
        }
        val launch = packageManager.getLeanbackLaunchIntentForPackage(entry.packageName)
            ?: packageManager.getLaunchIntentForPackage(entry.packageName)
            ?: return
        startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    private companion object {
        const val REFRESH_MILLIS = 30_000L
        const val GESTURE_PRESSES = 3
        const val GESTURE_WINDOW_MILLIS = 2_000L
    }
}
