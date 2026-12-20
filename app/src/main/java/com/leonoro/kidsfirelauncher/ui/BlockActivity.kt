package com.leonoro.kidsfirelauncher.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.leonoro.kidsfirelauncher.R
import com.leonoro.kidsfirelauncher.policy.BlockReason
import com.leonoro.kidsfirelauncher.ui.theme.KidsFireLauncherTheme

/**
 * Tela de bloqueio (RF-12): carinha triste, sem texto para a criança. O botão pequeno com a
 * chave é do adulto (prorrogação com PIN, RF-14). Voltar fecha e cai no menu.
 */
class BlockActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val reason = intent.getStringExtra(EXTRA_REASON)?.let { runCatching { BlockReason.valueOf(it) }.getOrNull() }
        setContent {
            KidsFireLauncherTheme {
                BlockScreen(reason) {
                    startActivity(AdultActivity.intent(this, AdultActivity.Mode.Extend))
                    finish()
                }
            }
        }
    }

    companion object {
        private const val EXTRA_REASON = "reason"

        fun intent(context: Context, reason: BlockReason): Intent =
            Intent(context, BlockActivity::class.java).putExtra(EXTRA_REASON, reason.name)
    }
}

object BlockScreenTags {
    const val FACE = "block_face"
    const val ADULT_BUTTON = "block_adult_button"
}

@Composable
fun BlockScreen(reason: BlockReason?, onAdult: () -> Unit) {
    // Ícone discreto do motivo: lua = fora do horário; relógio = tempo acabou; aviso = erro.
    val reasonIcon = when (reason) {
        BlockReason.OutsideWindow, BlockReason.AppWindow -> stringResource(R.string.block_icon_window)
        BlockReason.DailyLimit, BlockReason.AppLimit -> stringResource(R.string.block_icon_limit)
        else -> stringResource(R.string.block_icon_problem)
    }
    val faceDescription = stringResource(R.string.block_face_description)
    Box(
        modifier = Modifier.fillMaxSize().background(Color(0xFF5C6BC0)),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(24.dp)) {
            Box(
                modifier = Modifier
                    .size(240.dp)
                    .background(Color(0xFFFFF59D), CircleShape)
                    .testTag(BlockScreenTags.FACE)
                    .semantics { contentDescription = faceDescription },
                contentAlignment = Alignment.Center,
            ) {
                Text(stringResource(R.string.block_face_icon), fontSize = 140.sp)
            }
            Text(reasonIcon, fontSize = 64.sp)
        }
        AdultKeyButton(
            modifier = Modifier.align(Alignment.BottomEnd).padding(32.dp),
            onClick = onAdult,
        )
    }
}

@Composable
private fun AdultKeyButton(modifier: Modifier, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val description = stringResource(R.string.block_adult_button_description)
    Box(
        modifier = modifier
            .testTag(BlockScreenTags.ADULT_BUTTON)
            .semantics { contentDescription = description }
            .onFocusChanged { focused = it.isFocused }
            .dpadClickable(onClick)
            .size(72.dp)
            .background(if (focused) Color.White else Color(0x553949AB), CircleShape)
            .border(if (focused) 4.dp else 0.dp, Color(0xFFFFC107), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(stringResource(R.string.block_adult_icon), fontSize = 32.sp)
    }
}
