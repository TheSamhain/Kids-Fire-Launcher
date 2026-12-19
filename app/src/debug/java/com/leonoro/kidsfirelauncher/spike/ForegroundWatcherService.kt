package com.leonoro.kidsfirelauncher.spike

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.SystemClock
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import androidx.core.content.ContextCompat
import com.leonoro.kidsfirelauncher.MainActivity

/**
 * Fiscal do Spike 1 (doc/spikes.md, ADR-002). Protótipo descartável, só no build de debug.
 *
 * Um AccessibilityService é um serviço que o sistema mantém vivo e avisa a cada evento de
 * tela, parecido com um listener global (`window.addEventListener`) que sobrevive ao app.
 * Aqui ele só registra no Logcat e, se vir o launcher da Amazon, abre a MainActivity.
 *
 * Log com a tag KidLauncher: apenas pacote e classe de janela, nunca conteúdo de tela.
 */
class ForegroundWatcherService : AccessibilityService() {

    // Relógio monotônico: não muda se alguém alterar a hora do aparelho.
    private val decider by lazy {
        RedirectDecider(ownPackage = packageName, nowMillis = SystemClock::elapsedRealtime)
    }

    // Responde à hipótese (c): o stick "acorda" do repouso, e isso aparece como SCREEN_ON?
    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            Log.i(TAG, "screen action=${intent.action} t=${SystemClock.elapsedRealtime()}")
        }
    }

    // onDestroy pode vir sem onServiceConnected; desregistrar sem registro lança exceção.
    private var receiverRegistered = false

    override fun onServiceConnected() {
        super.onServiceConnected()
        Log.i(TAG, "service connected t=${SystemClock.elapsedRealtime()}")
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
        }
        // Broadcasts de sistema chegam mesmo com NOT_EXPORTED; o flag fecha o receiver para outros apps.
        ContextCompat.registerReceiver(this, screenReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        receiverRegistered = true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString()
        Log.i(TAG, "window pkg=$pkg cls=${event.className} t=${SystemClock.elapsedRealtime()}")

        if (decider.shouldRedirect(pkg)) {
            Log.i(TAG, "redirect to menu t=${SystemClock.elapsedRealtime()}")
            val intent = Intent(this, MainActivity::class.java)
                // NEW_TASK é obrigatório ao abrir Activity a partir de um serviço;
                // CLEAR_TOP reaproveita o menu se ele já estiver na pilha.
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            startActivity(intent)
        }
    }

    override fun onInterrupt() {
        Log.i(TAG, "service interrupted")
    }

    override fun onDestroy() {
        // Hipótese do teste 7 do spike: o que acontece quando o serviço morre (falha aberta, ADR-007).
        Log.i(TAG, "service destroyed t=${SystemClock.elapsedRealtime()}")
        if (receiverRegistered) unregisterReceiver(screenReceiver)
        super.onDestroy()
    }

    private companion object {
        const val TAG = "KidLauncher"
    }
}
