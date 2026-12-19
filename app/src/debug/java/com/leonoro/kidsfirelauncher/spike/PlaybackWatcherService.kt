package com.leonoro.kidsfirelauncher.spike

import android.content.ComponentName
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.service.notification.NotificationListenerService
import android.util.Log

/**
 * Observador de reprodução do Spike 2 (doc/spikes.md). Protótipo descartável, só no debug.
 *
 * Ser um NotificationListenerService habilitado é o "crachá" que o Android exige para
 * ler as MediaSessions dos outros apps (como o `navigator.mediaSession` de cada player).
 * O serviço NÃO lê notificações: `onNotificationPosted` não é sobrescrito.
 *
 * Log com a tag KidLauncher: só pacote, estado e números. Nunca título nem conteúdo.
 */
class PlaybackWatcherService : NotificationListenerService() {

    private val handler = Handler(Looper.getMainLooper())
    private var sessionManager: MediaSessionManager? = null

    // Um callback por sessão ativa, para poder remover depois (evita vazamento).
    private val callbacks = mutableMapOf<MediaController, MediaController.Callback>()

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        Log.i(TAG, "media sessions changed count=${controllers?.size ?: 0}")
        trackControllers(controllers.orEmpty())
    }

    // Snapshot periódico só enquanto algo toca: compara a posição estimada com a real.
    private val snapshot = object : Runnable {
        override fun run() {
            val playing = callbacks.keys.filter { it.playbackState?.state == PlaybackState.STATE_PLAYING }
            playing.forEach { logController("snapshot", it) }
            if (playing.isNotEmpty()) handler.postDelayed(this, SNAPSHOT_INTERVAL_MILLIS)
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        Log.i(TAG, "media listener connected t=${SystemClock.elapsedRealtime()}")
        val manager = getSystemService(MediaSessionManager::class.java) ?: return
        sessionManager = manager
        val component = ComponentName(this, PlaybackWatcherService::class.java)
        manager.addOnActiveSessionsChangedListener(sessionsListener, component, handler)
        trackControllers(manager.getActiveSessions(component))
    }

    override fun onListenerDisconnected() {
        Log.i(TAG, "media listener disconnected t=${SystemClock.elapsedRealtime()}")
        cleanUp()
        super.onListenerDisconnected()
    }

    override fun onDestroy() {
        cleanUp()
        super.onDestroy()
    }

    private fun trackControllers(controllers: List<MediaController>) {
        // Remove callbacks de sessões que sumiram (ex.: a criança saiu do app).
        val activeTokens = controllers.map { it.sessionToken }.toSet()
        callbacks.keys.filter { it.sessionToken !in activeTokens }.forEach { gone ->
            Log.i(TAG, "media session removed pkg=${gone.packageName}")
            callbacks.remove(gone)?.let { gone.unregisterCallback(it) }
        }

        val knownTokens = callbacks.keys.map { it.sessionToken }.toSet()
        controllers.filter { it.sessionToken !in knownTokens }.forEach { controller ->
            Log.i(TAG, "media session added pkg=${controller.packageName}")
            val callback = object : MediaController.Callback() {
                override fun onPlaybackStateChanged(state: PlaybackState?) {
                    logController("state", controller)
                    restartSnapshot()
                }

                override fun onMetadataChanged(metadata: MediaMetadata?) = logController("metadata", controller)

                override fun onSessionDestroyed() {
                    Log.i(TAG, "media session destroyed pkg=${controller.packageName}")
                }
            }
            controller.registerCallback(callback, handler)
            callbacks[controller] = callback
            logController("initial", controller)
        }
        restartSnapshot()
    }

    private fun restartSnapshot() {
        handler.removeCallbacks(snapshot)
        handler.postDelayed(snapshot, SNAPSHOT_INTERVAL_MILLIS)
    }

    private fun logController(reason: String, controller: MediaController) {
        val state = controller.playbackState
        // Duração 0 ou ausente = sem duração (ao vivo ou o app não informa).
        val duration = controller.metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION)
        val now = SystemClock.elapsedRealtime()
        val estimated = state?.let {
            PlaybackMath.estimatePositionMillis(
                positionMillis = it.position,
                updateTimeMillis = it.lastPositionUpdateTime,
                speed = it.playbackSpeed,
                isPlaying = it.state == PlaybackState.STATE_PLAYING,
                durationMillis = duration,
                nowMillis = now,
            )
        }
        Log.i(
            TAG,
            "media $reason pkg=${controller.packageName} state=${state?.state} " +
                "pos=${state?.position} upd=${state?.lastPositionUpdateTime} speed=${state?.playbackSpeed} " +
                "dur=$duration est=$estimated remaining=${PlaybackMath.remainingMillis(estimated, duration)} t=$now",
        )
    }

    private fun cleanUp() {
        handler.removeCallbacks(snapshot)
        sessionManager?.removeOnActiveSessionsChangedListener(sessionsListener)
        callbacks.forEach { (controller, callback) -> controller.unregisterCallback(callback) }
        callbacks.clear()
    }

    private companion object {
        const val TAG = "KidLauncher"
        const val SNAPSHOT_INTERVAL_MILLIS = 5_000L
    }
}
