package com.leonoro.kidsfirelauncher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.leonoro.kidsfirelauncher.R
import com.leonoro.kidsfirelauncher.security.PinHasher

/**
 * Teclado numérico na tela, navegado pelo D-pad (o controle do Fire TV não tem números).
 * Mostra só bolinhas, nunca os dígitos (o PIN não aparece na tela nem em log).
 *
 * @param busy enquanto o PIN é conferido (PBKDF2 leva alguns décimos de segundo).
 * @param message texto ao adulto (erro, espera), em pt-BR vindo de strings.xml.
 */
@Composable
fun PinPad(title: String, message: String?, busy: Boolean, onSubmit: (String) -> Unit) {
    var digits by remember { mutableStateOf("") }
    val firstKey = remember { FocusRequester() }
    val keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", KEY_DELETE, "0", KEY_OK)

    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(title, fontSize = 28.sp, color = Color.White)
        Text(
            (0 until PinHasher.PIN_LENGTH).joinToString(" ") { if (it < digits.length) "●" else "○" },
            fontSize = 36.sp,
            color = Color.White,
        )
        if (message != null) Text(message, fontSize = 20.sp, color = Color(0xFFFFCC80))
        keys.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { key ->
                    PinKey(
                        label = when (key) {
                            KEY_DELETE -> stringResource(R.string.pin_key_delete)
                            KEY_OK -> stringResource(R.string.pin_key_ok)
                            else -> key
                        },
                        modifier = if (key == "1") Modifier.focusRequester(firstKey) else Modifier,
                    ) {
                        if (busy) return@PinKey
                        when (key) {
                            KEY_DELETE -> digits = digits.dropLast(1)
                            KEY_OK -> if (digits.length == PinHasher.PIN_LENGTH) {
                                onSubmit(digits)
                                digits = ""
                            }
                            else -> if (digits.length < PinHasher.PIN_LENGTH) digits += key
                        }
                    }
                }
            }
        }
    }
    LaunchedEffect(title) { runCatching { firstKey.requestFocus() } }
}

@Composable
private fun PinKey(label: String, modifier: Modifier, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Box(
        modifier = modifier
            .onFocusChanged { focused = it.isFocused }
            .dpadClickable(onClick)
            .size(width = 96.dp, height = 64.dp)
            .background(if (focused) Color.White else Color(0xFF455A64), RoundedCornerShape(12.dp))
            .border(3.dp, if (focused) Color(0xFFFFC107) else Color.Transparent, RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, fontSize = 24.sp, color = if (focused) Color.Black else Color.White)
    }
}

private const val KEY_DELETE = "del"
private const val KEY_OK = "ok"
