package com.leonoro.kidsfirelauncher.ui

import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.tv.material3.Text
import com.leonoro.kidsfirelauncher.R
import com.leonoro.kidsfirelauncher.ui.theme.HomeGradientBottom
import com.leonoro.kidsfirelauncher.ui.theme.HomeGradientTop

/** Um card do menu: o app, a imagem dele e se está liberado agora. */
data class MenuEntry(
    val packageName: String,
    val label: String,
    val image: Drawable?,
    val allowed: Boolean,
)

/** Tags para testes de tela futuros (testes de tela estão desabilitados, ADR-016). */
object MenuScreenTags {
    const val CARD_PREFIX = "menu_card_"
}

/**
 * Menu da criança (RF-03, ADR-011): cards grandes com a imagem de cada app, sem texto.
 * App sem tempo aparece apagado e com cadeado. Navegação só por D-pad.
 */
@Composable
fun MenuScreen(entries: List<MenuEntry>, onOpen: (MenuEntry) -> Unit) {
    val firstCard = remember { FocusRequester() }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(HomeGradientTop, HomeGradientBottom))),
        contentAlignment = Alignment.Center,
    ) {
        if (entries.isEmpty()) {
            // Primeira instalação (nada liberado): texto para o adulto; a criança não usa esta tela assim.
            Text(
                stringResource(R.string.menu_empty),
                fontSize = 28.sp,
                color = Color.White,
                modifier = Modifier.padding(96.dp),
            )
        }
        // Grade de 4 colunas: os cards dividem a largura (weight) em 16:9. Mais de 8 apps rolam.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 72.dp, vertical = 72.dp),
            verticalArrangement = Arrangement.spacedBy(48.dp),
        ) {
            entries.chunked(COLUMNS).forEachIndexed { rowIndex, row ->
                Row(horizontalArrangement = Arrangement.spacedBy(36.dp)) {
                    row.forEachIndexed { columnIndex, entry ->
                        MenuCard(
                            entry = entry,
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(16f / 9f)
                                .then(if (rowIndex == 0 && columnIndex == 0) Modifier.focusRequester(firstCard) else Modifier),
                            onClick = { onOpen(entry) },
                        )
                    }
                    // Completa a última linha para os cards manterem o mesmo tamanho.
                    repeat(COLUMNS - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
    // Foco no primeiro card ao abrir: sem foco, o D-pad não faria nada.
    LaunchedEffect(entries.size) {
        if (entries.isNotEmpty()) runCatching { firstCard.requestFocus() }
    }
}

private const val COLUMNS = 4

@Composable
private fun MenuCard(entry: MenuEntry, modifier: Modifier, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier = modifier
            .testTag(MenuScreenTags.CARD_PREFIX + entry.packageName)
            .semantics { contentDescription = entry.label }
            .onFocusChanged { focused = it.isFocused }
            .dpadClickable(onClick)
            .scale(if (focused) 1.12f else 1f)
            .border(if (focused) 6.dp else 0.dp, Color.White, shape)
            .clip(shape)
            .background(Color(0xFF263238)),
        contentAlignment = Alignment.Center,
    ) {
        val bitmap = remember(entry.packageName) { entry.image?.toBitmap(320, 180)?.asImageBitmap() }
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().alpha(if (entry.allowed) 1f else 0.3f),
            )
        }
        if (!entry.allowed) {
            // Cadeado: a criança entende "agora não" sem ler (RF-12).
            Text(stringResource(R.string.menu_locked_icon), fontSize = 72.sp, modifier = Modifier.padding(8.dp))
        }
    }
}
