package com.leonoro.kidsfirelauncher.ui

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.leonoro.kidsfirelauncher.data.Repository
import com.leonoro.kidsfirelauncher.policy.Clock
import com.leonoro.kidsfirelauncher.policy.ClockGuard
import com.leonoro.kidsfirelauncher.policy.Decision
import com.leonoro.kidsfirelauncher.policy.PolicyEngine
import java.time.LocalDateTime

/** Teclas de "confirmar" do controle (botão central do D-pad) e de teclados. */
private val CONFIRM_KEYS = setOf(Key.DirectionCenter, Key.Enter, Key.NumPadEnter)

/**
 * Torna um elemento focável pelo D-pad e "clicável" pelo botão central, como um
 * `<button>` com `onClick` no React. Cada tela usa isto em vez de toque.
 */
fun Modifier.dpadClickable(onClick: () -> Unit): Modifier =
    this
        .onKeyEvent { event ->
            if (event.key in CONFIRM_KEYS) {
                if (event.type == KeyEventType.KeyUp) onClick()
                true
            } else {
                false
            }
        }
        .focusable()

/** Botão de texto da área do adulto, com foco bem visível (RF-03). */
@Composable
fun AdultButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Box(
        modifier = modifier
            .onFocusChanged { focused = it.isFocused }
            .dpadClickable(onClick)
            .background(if (focused) Color.White else Color(0xFF37474F), RoundedCornerShape(12.dp))
            .border(3.dp, if (focused) Color(0xFFFFC107) else Color.Transparent, RoundedCornerShape(12.dp))
            .padding(horizontal = 24.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = if (focused) Color.Black else Color.White, fontSize = 20.sp)
    }
}

/** Decisão do motor para um app agora, com os dados salvos (menu e tela de bloqueio). */
fun decisionFor(context: Context, packageName: String): Decision {
    val repository = Repository.get(context)
    val clock = Clock { LocalDateTime.now() }
    val valid = ClockGuard.isValid(clock.now(), repository.highWaterMark())
    return PolicyEngine.evaluate(repository.settings().policy, repository.usage(), packageName, clock, valid)
}
