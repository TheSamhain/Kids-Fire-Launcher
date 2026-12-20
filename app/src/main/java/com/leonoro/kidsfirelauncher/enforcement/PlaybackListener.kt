package com.leonoro.kidsfirelauncher.enforcement

import android.content.ComponentName
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService
import android.util.Log
import com.leonoro.kidsfirelauncher.policy.CountingPolicy

/**
 * Leitor de reprodução (RF-10, ADR-025). Ser um ouvinte de notificações habilitado é o
 * "crachá" que o Android exige para ler as MediaSessions dos outros apps (Spike 2).
 *
 * Não lê notificações: `onNotificationPosted` não é sobrescrito. Não loga título nem conteúdo
 * do que a criança assiste (doc/seguranca.md).
 *
 * Ativação pelo adulto, por ADB (doc/desenvolvimento.md):
 * `adb shell cmd notification allow_listener com.leonoro.kidsfirelauncher/.enforcement.PlaybackListener`
 */
class PlaybackListener : NotificationListenerService() {

    private val handler = Handler(Looper.getMainLooper())
    private var sessionManager: MediaSessionManager? = null

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        PlaybackRegistry.update(controllers.orEmpty())
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        val manager = getSystemService(MediaSessionManager::class.java) ?: return
        sessionManager = manager
        val component = ComponentName(this, PlaybackListener::class.java)
        try {
            manager.addOnActiveSessionsChangedListener(sessionsListener, component, handler)
            PlaybackRegistry.update(manager.getActiveSessions(component))
            PlaybackRegistry.connected = true
            Log.i(TAG, "playback listener connected")
        } catch (e: SecurityException) {
            // Sem o acesso de ouvinte: o fiscal conta por primeiro plano (ADR-025).
            Log.w(TAG, "playback listener without access")
        }
    }

    override fun onListenerDisconnected() {
        Log.i(TAG, "playback listener disconnected")
        cleanUp()
        super.onListenerDisconnected()
    }

    override fun onDestroy() {
        cleanUp()
        super.onDestroy()
    }

    private fun cleanUp() {
        PlaybackRegistry.connected = false
        PlaybackRegistry.update(emptyList())
        sessionManager?.removeOnActiveSessionsChangedListener(sessionsListener)
        sessionManager = null
    }

    private companion object {
        const val TAG = "KidLauncher"
    }
}

/**
 * Sessões de mídia ativas, compartilhadas entre o leitor e o fiscal (mesmo processo).
 * `object` em Kotlin = singleton, como um módulo JS com estado.
 */
object PlaybackRegistry : PlaybackSource {

    @Volatile var connected: Boolean = false

    @Volatile private var controllers: List<MediaController> = emptyList()

    fun update(list: List<MediaController>) {
        controllers = list
    }

    override fun isAvailable(): Boolean = connected

    override fun stateOf(packageName: String): Int? = try {
        // "Tocando" com velocidade 0 vale como pausado (YouTube navegando, ver CountingPolicy).
        controllers.firstOrNull { it.packageName == packageName }?.playbackState
            ?.let { CountingPolicy.effectiveState(it.state, it.playbackSpeed) }
    } catch (e: RuntimeException) {
        // Sessão morreu entre a lista e a leitura: trata como sem sessão.
        null
    }

    /** Pausa o vídeo do app antes de mostrar o bloqueio (RF-12). */
    fun pause(packageName: String) {
        try {
            controllers.filter { it.packageName == packageName }.forEach { it.transportControls.pause() }
        } catch (e: RuntimeException) {
            // Sem sessão: a tela de bloqueio por cima já interrompe a maioria dos players.
        }
    }
}
