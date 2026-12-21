package com.leonoro.kidsfirelauncher.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import androidx.tv.material3.Text
import com.leonoro.kidsfirelauncher.MainActivity
import com.leonoro.kidsfirelauncher.R
import com.leonoro.kidsfirelauncher.data.Repository
import com.leonoro.kidsfirelauncher.ui.theme.KidsFireLauncherTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

/**
 * Área do adulto (RF-06, RF-14), sempre atrás do PIN. Fluxo como um pequeno roteador de
 * estados (parecido com um `useReducer`): criar PIN → (conferir PIN) → configurações ou
 * prorrogação. Textos em pt-BR vindos de strings.xml (RNF-05).
 */
class AdultActivity : ComponentActivity() {

    enum class Mode { Settings, Extend }

    private sealed interface Step {
        data class CreatePin(val first: String? = null) : Step
        data object EnterPin : Step
        data class ChangePin(val first: String? = null) : Step
        data object Settings : Step
        data object Extend : Step
    }

    private val repository by lazy { Repository.get(this) }
    private var step by mutableStateOf<Step>(Step.EnterPin)
    private var message by mutableStateOf<String?>(null)
    private var busy by mutableStateOf(false)
    private lateinit var mode: Mode

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        mode = intent.getStringExtra(EXTRA_MODE)?.let { runCatching { Mode.valueOf(it) }.getOrNull() } ?: Mode.Settings
        step = if (repository.hasPin()) Step.EnterPin else Step.CreatePin()
        setContent {
            KidsFireLauncherTheme {
                Box(Modifier.fillMaxSize().background(Color(0xFF263238)), contentAlignment = Alignment.Center) {
                    Content()
                }
            }
        }
    }

    @Composable
    private fun Content() {
        when (val current = step) {
            is Step.CreatePin -> PinPad(
                title = getString(if (current.first == null) R.string.adult_create_pin else R.string.adult_confirm_pin),
                message = message, busy = busy,
            ) { pin -> onNewPin(current.first, pin) { step = afterUnlock() } }
            is Step.ChangePin -> PinPad(
                title = getString(if (current.first == null) R.string.adult_new_pin else R.string.adult_confirm_pin),
                message = message, busy = busy,
            ) { pin ->
                onNewPin(current.first, pin) {
                    message = getString(R.string.settings_pin_changed)
                    step = Step.Settings
                }
            }
            Step.EnterPin -> PinPad(getString(R.string.adult_enter_pin), message, busy, ::checkPin)
            Step.Settings -> SettingsScreen(
                repository = repository,
                initialMessage = message,
                onChangePin = {
                    message = null
                    step = Step.ChangePin()
                },
                onExit = ::finishToMenu,
            )
            Step.Extend -> ExtendScreen()
        }
    }

    private fun afterUnlock(): Step = if (mode == Mode.Extend) Step.Extend else Step.Settings

    private fun onNewPin(first: String?, pin: String, onDone: () -> Unit) {
        if (first == null) {
            message = null
            step = if (step is Step.ChangePin) Step.ChangePin(pin) else Step.CreatePin(pin)
            return
        }
        if (first != pin) {
            message = getString(R.string.adult_pin_mismatch)
            step = if (step is Step.ChangePin) Step.ChangePin() else Step.CreatePin()
            return
        }
        busy = true
        lifecycleScope.launch {
            // PBKDF2 é lento de propósito: fora da thread principal para a tela não travar.
            withContext(Dispatchers.Default) { repository.setPin(pin) }
            busy = false
            message = null
            onDone()
        }
    }

    private fun checkPin(pin: String) {
        val locked = repository.pinLockRemainingMillis()
        if (locked > 0) {
            message = getString(R.string.adult_pin_locked, ((locked + 999) / 1000).toInt())
            return
        }
        busy = true
        message = getString(R.string.adult_pin_checking)
        lifecycleScope.launch {
            val ok = withContext(Dispatchers.Default) { repository.checkPin(pin) }
            busy = false
            if (ok) {
                message = null
                step = afterUnlock()
            } else {
                val wait = repository.pinLockRemainingMillis()
                message = if (wait > 0) getString(R.string.adult_pin_locked, ((wait + 999) / 1000).toInt())
                else getString(R.string.adult_pin_wrong)
            }
        }
    }

    /** Prorrogação manual (RF-14): +N minutos de uso, mesmo fora da janela ou do limite. */
    @Composable
    private fun ExtendScreen() {
        // De 10 em 10 min, de 10 a 60 (KAN-12); o foco começa no padrão escolhido pelo adulto.
        val default = SettingsEditor.normalizeExtension(repository.settings().extensionMinutes)
        val options = SettingsEditor.EXTENSION_OPTIONS
        val first = remember { FocusRequester() }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(24.dp)) {
            Text(getString(R.string.extend_title), fontSize = 32.sp, color = Color.White)
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                options.forEach { minutes ->
                    AdultButton(
                        getString(R.string.extend_option, minutes),
                        if (minutes == default) Modifier.focusRequester(first) else Modifier,
                    ) {
                        repository.grantCredit(minutes, LocalDate.now())
                        finishToMenu()
                    }
                }
            }
            // Sair numa linha própria: 6 opções + Sair não cabem com folga numa linha da TV.
            AdultButton(getString(R.string.settings_exit)) { finishToMenu() }
        }
        LaunchedEffect(Unit) { runCatching { first.requestFocus() } }
    }

    private fun finishToMenu() {
        startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP))
        finish()
    }

    companion object {
        private const val EXTRA_MODE = "mode"

        fun intent(context: Context, mode: Mode): Intent =
            Intent(context, AdultActivity::class.java).putExtra(EXTRA_MODE, mode.name)
    }
}
