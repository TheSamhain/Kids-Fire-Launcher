package com.leonoro.kidsfirelauncher

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.leonoro.kidsfirelauncher.ui.theme.KidsFireLauncherTheme

/**
 * Ponto de entrada do app. `setContent` é como o `root.render(<App />)` do React:
 * monta a árvore de Composables dentro da Activity.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            KidsFireLauncherTheme {
                HomeScreen()
            }
        }
    }
}
