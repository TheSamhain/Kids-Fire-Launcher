package com.leonoro.kidsfirelauncher.enforcement

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import androidx.core.content.ContextCompat
import com.leonoro.kidsfirelauncher.MainActivity
import com.leonoro.kidsfirelauncher.data.Repository
import com.leonoro.kidsfirelauncher.policy.Clock
import com.leonoro.kidsfirelauncher.ui.BlockActivity
import com.leonoro.kidsfirelauncher.ui.WarningOverlay
import java.time.LocalDateTime

/**
 * Fiscal (ADR-002): serviço de acessibilidade que o sistema mantém vivo e avisa a cada troca
 * de janela, como um listener global que sobrevive ao app. A lógica fica no [GuardCore]
 * (testado na JVM); aqui só ligamos eventos do Android a ele e executamos as ações.
 *
 * Lê só o pacote da janela (`canRetrieveWindowContent=false`): nunca o conteúdo da tela.
 * Se o serviço morrer, aparece a Home da Amazon (falha aberta, ADR-007).
 *
 * Ativação pelo adulto, por ADB (doc/desenvolvimento.md).
 */
class GuardService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())
    private val overlay by lazy { WarningOverlay(this) }
    private lateinit var core: GuardCore
    private var receiverRegistered = false

    // Cache de "o pacote tem ícone na tela de apps?" para não consultar o sistema a cada evento.
    private val launchableCache = mutableMapOf<String, Boolean>()

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val now = SystemClock.elapsedRealtime()
            when (intent.action) {
                Intent.ACTION_SCREEN_ON -> execute(core.onScreenOn(now))
                Intent.ACTION_SCREEN_OFF -> core.onScreenOff(now)
            }
        }
    }

    private val ticker = object : Runnable {
        override fun run() {
            execute(core.onTick(SystemClock.elapsedRealtime()))
            handler.postDelayed(this, TICK_MILLIS)
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        core = GuardCore(
            ForegroundClassifier(
                ownPackage = packageName,
                launcherPackages = ForegroundClassifier.AMAZON_LAUNCHERS,
                forbiddenPackages = ForegroundClassifier.AMAZON_FORBIDDEN,
                isLaunchableApp = ::isLaunchable,
            ),
            Clock { LocalDateTime.now() },
            Repository.get(this),
            PlaybackRegistry,
        )
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
        }
        // Broadcasts de sistema chegam mesmo com NOT_EXPORTED; o flag fecha o receiver para outros apps.
        ContextCompat.registerReceiver(this, screenReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        receiverRegistered = true
        handler.postDelayed(ticker, TICK_MILLIS)
        Log.i(TAG, "guard connected")

        // Logo depois de ligar o stick (boot), o RF-01 pede o app principal. O serviço conecta
        // no boot sozinho (Spike 1, teste 6); sem precisar da permissão RECEIVE_BOOT_COMPLETED.
        if (SystemClock.elapsedRealtime() < BOOT_WINDOW_MILLIS) {
            execute(core.onScreenOn(SystemClock.elapsedRealtime()))
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        if (!::core.isInitialized) return
        execute(core.onWindow(event.packageName?.toString(), SystemClock.elapsedRealtime()))
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        handler.removeCallbacks(ticker)
        if (::core.isInitialized) core.onScreenOff(SystemClock.elapsedRealtime())
        if (receiverRegistered) unregisterReceiver(screenReceiver)
        overlay.hide()
        Log.i(TAG, "guard destroyed")
        super.onDestroy()
    }

    private fun execute(actions: List<GuardAction>) {
        actions.forEach { action ->
            when (action) {
                GuardAction.OpenMenu -> openActivity(Intent(this, MainActivity::class.java))
                is GuardAction.OpenApp -> launchIntentFor(action.packageName)?.let(::openActivity)
                    ?: openActivity(Intent(this, MainActivity::class.java))
                is GuardAction.ShowBlock -> {
                    overlay.hide()
                    openActivity(BlockActivity.intent(this, action.reason))
                }
                is GuardAction.PausePlayback -> PlaybackRegistry.pause(action.packageName)
                is GuardAction.ShowWarning -> overlay.show()
            }
            Log.i(TAG, "action ${action.javaClass.simpleName}")
        }
    }

    private fun openActivity(intent: Intent) {
        // NEW_TASK é obrigatório ao abrir Activity a partir de um serviço;
        // CLEAR_TOP reaproveita a tela se ela já estiver na pilha.
        startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP))
    }

    private fun launchIntentFor(pkg: String): Intent? =
        packageManager.getLeanbackLaunchIntentForPackage(pkg) ?: packageManager.getLaunchIntentForPackage(pkg)

    private fun isLaunchable(pkg: String): Boolean =
        launchableCache.getOrPut(pkg) { launchIntentFor(pkg) != null }

    companion object {
        private const val TAG = "KidLauncher"
        private const val TICK_MILLIS = 1_000L
        private const val BOOT_WINDOW_MILLIS = 3 * 60_000L

        /** Ativo nas configurações de acessibilidade? Usado na tela do adulto. */
        fun isEnabled(context: Context): Boolean {
            val enabled = android.provider.Settings.Secure.getString(
                context.contentResolver, android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
            ) ?: return false
            return enabled.split(':').any { it.contains(context.packageName) && it.contains("GuardService") }
        }

        /** O leitor de reprodução está liberado? Usado na tela do adulto. */
        fun isPlaybackListenerEnabled(context: Context): Boolean {
            val enabled = android.provider.Settings.Secure.getString(
                context.contentResolver, "enabled_notification_listeners",
            ) ?: return false
            return enabled.split(':').any { it.contains(context.packageName) && it.contains("PlaybackListener") }
        }
    }
}
