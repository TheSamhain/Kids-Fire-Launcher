package com.leonoro.kidsfirelauncher

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.leonoro.kidsfirelauncher.ui.theme.HomeBubble
import com.leonoro.kidsfirelauncher.ui.theme.HomeGradientBottom
import com.leonoro.kidsfirelauncher.ui.theme.HomeGradientTop
import com.leonoro.kidsfirelauncher.ui.theme.HomeText
import com.leonoro.kidsfirelauncher.ui.theme.KidsFireLauncherTheme

/** Tags usadas pelos testes de tela para achar os elementos sem depender do texto. */
object HomeScreenTags {
    const val ICON = "home_icon"
    const val TITLE = "home_title"
}

/**
 * Tela inicial provisória: só o nome do app sobre um fundo colorido, para validar instalação
 * e abertura no Fire TV Stick (Spike de ambiente, `doc/spikes.md`). Não é o menu final.
 *
 * Pense nela como um componente React sem props nem estado: `@Composable` é o equivalente a um
 * componente de função, e `Modifier` faz o papel do `style`.
 */
@Composable
fun HomeScreen(modifier: Modifier = Modifier) {
    // contentDescription é lido pelo leitor de tela; o texto vem de strings.xml (regra de idioma).
    val iconDescription = stringResource(R.string.home_icon_description)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(HomeGradientTop, HomeGradientBottom))),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            // Círculo com o emoji: elemento visual grande, entendido sem saber ler (regra 8).
            Box(
                modifier = Modifier
                    .size(180.dp)
                    .background(HomeBubble, CircleShape)
                    .testTag(HomeScreenTags.ICON)
                    .semantics { contentDescription = iconDescription },
                contentAlignment = Alignment.Center,
            ) {
                Text(text = stringResource(R.string.home_icon_emoji), fontSize = 96.sp)
            }

            Spacer(modifier = Modifier.height(32.dp))

            Text(
                text = stringResource(R.string.app_name),
                modifier = Modifier.testTag(HomeScreenTags.TITLE),
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.Bold,
                color = HomeText,
            )
        }
    }
}

// Preview do Android Studio (painel "Split"/"Design"): renderiza a tela sem emulador.
@Preview(widthDp = 960, heightDp = 540)
@Composable
private fun HomeScreenPreview() {
    KidsFireLauncherTheme { HomeScreen() }
}
