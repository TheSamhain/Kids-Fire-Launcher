package com.leonoro.kidsfirelauncher.data

import android.content.Context
import android.content.SharedPreferences
import android.os.SystemClock
import android.util.Base64
import androidx.core.content.edit
import com.leonoro.kidsfirelauncher.enforcement.GuardStore
import com.leonoro.kidsfirelauncher.policy.AppRule
import com.leonoro.kidsfirelauncher.policy.TimeRule
import com.leonoro.kidsfirelauncher.policy.Usage
import com.leonoro.kidsfirelauncher.policy.UsageAccountant
import com.leonoro.kidsfirelauncher.security.PinAttemptLimiter
import com.leonoro.kidsfirelauncher.security.PinAttemptState
import com.leonoro.kidsfirelauncher.security.PinHasher
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Dados do app em SharedPreferences (chave-valor do Android, parecido com o AsyncStorage do
 * React Native). Uma instância por processo ([get]): o fiscal e as telas do adulto veem o
 * mesmo uso em memória. Sem dependência nova (ADR-027 proposta: SharedPreferences no lugar
 * do DataStore).
 *
 * Nada aqui guarda o PIN em claro: só hash, salt e iterações (doc/seguranca.md).
 */
class Repository private constructor(private val prefs: SharedPreferences) : GuardStore {

    @Volatile private var cachedUsage: Usage? = null
    @Volatile private var usageDirty = false

    // ---------- Configuração do adulto ----------

    override fun settings(): AppSettings {
        val text = prefs.getString(KEY_SETTINGS, null) ?: return AppSettings.defaults()
        // Corrompido: configuração inválida de propósito → o motor bloqueia (ADR-007) até o adulto corrigir.
        return SettingsCodec.decode(text) ?: corruptedSettings()
    }

    fun saveSettings(settings: AppSettings) {
        prefs.edit { putString(KEY_SETTINGS, SettingsCodec.encode(settings)) }
    }

    // ---------- Uso do dia ----------

    @Synchronized
    override fun usage(): Usage = cachedUsage ?: loadUsage().also { cachedUsage = it }

    @Synchronized
    override fun saveUsage(usage: Usage) {
        cachedUsage = usage
        usageDirty = true
    }

    @Synchronized
    override fun flushUsage() {
        val usage = cachedUsage ?: return
        if (!usageDirty) return
        prefs.edit { putString(KEY_USAGE, UsageCodec.encode(usage)) }
        usageDirty = false
    }

    /** Prorrogação manual (RF-14): soma ao crédito do dia e grava na hora. */
    @Synchronized
    fun grantCredit(minutes: Int, today: LocalDate) {
        saveUsage(UsageAccountant.grantCredit(usage(), Duration.ofMinutes(minutes.toLong()), today))
        flushUsage()
    }

    private fun loadUsage(): Usage {
        val text = prefs.getString(KEY_USAGE, null) ?: return Usage(LocalDate.now())
        // Corrompido: trata como o dia já gasto (falha fechada); o crédito do adulto ainda funciona.
        return UsageCodec.decode(text) ?: Usage(LocalDate.now(), generalUsed = Duration.ofHours(24))
    }

    // ---------- Relógio ----------

    override fun highWaterMark(): LocalDateTime? =
        prefs.getString(KEY_HIGH_WATER_MARK, null)?.let { runCatching { LocalDateTime.parse(it) }.getOrNull() }

    override fun saveHighWaterMark(mark: LocalDateTime) {
        prefs.edit { putString(KEY_HIGH_WATER_MARK, mark.toString()) }
    }

    /** O adulto confirma que a hora atual está certa: apaga a marca d'água (saída do cenário 16). */
    fun acceptCurrentClock() {
        prefs.edit { remove(KEY_HIGH_WATER_MARK) }
    }

    // ---------- Pausa do fiscal (manutenção pelo adulto) ----------

    override fun pausedUntil(): LocalDateTime? =
        prefs.getString(KEY_PAUSED_UNTIL, null)?.let { runCatching { LocalDateTime.parse(it) }.getOrNull() }

    fun pauseGuard(until: LocalDateTime?) {
        prefs.edit { if (until == null) remove(KEY_PAUSED_UNTIL) else putString(KEY_PAUSED_UNTIL, until.toString()) }
    }

    // ---------- PIN ----------

    fun hasPin(): Boolean = prefs.contains(KEY_PIN_HASH)

    /** Grava um PIN novo (só hash). Chamado na criação e na troca (que exige o PIN atual antes). */
    fun setPin(pin: String) {
        require(PinHasher.isWellFormed(pin))
        val salt = PinHasher.newSalt()
        val hash = PinHasher.hash(pin, salt, PinHasher.DEFAULT_ITERATIONS)
        prefs.edit {
            putString(KEY_PIN_HASH, encode(hash))
            putString(KEY_PIN_SALT, encode(salt))
            putInt(KEY_PIN_ITERATIONS, PinHasher.DEFAULT_ITERATIONS)
        }
        saveAttempts(PinAttemptLimiter.onSuccess())
    }

    /** Milissegundos até poder tentar de novo; 0 = pode tentar. */
    fun pinLockRemainingMillis(): Long =
        PinAttemptLimiter.remainingLockMillis(attempts(), System.currentTimeMillis(), SystemClock.elapsedRealtime())

    /** Confere o PIN e atualiza o limitador. Deve rodar fora da thread principal (PBKDF2 é lento). */
    fun checkPin(pin: String): Boolean {
        if (pinLockRemainingMillis() > 0) return false
        val hash = prefs.getString(KEY_PIN_HASH, null) ?: return false
        val salt = prefs.getString(KEY_PIN_SALT, null) ?: return false
        val iterations = prefs.getInt(KEY_PIN_ITERATIONS, PinHasher.DEFAULT_ITERATIONS)
        val ok = PinHasher.verify(pin, decode(salt), iterations, decode(hash))
        saveAttempts(
            if (ok) PinAttemptLimiter.onSuccess()
            else PinAttemptLimiter.onFailure(attempts(), System.currentTimeMillis(), SystemClock.elapsedRealtime()),
        )
        return ok
    }

    private fun attempts() = PinAttemptState(
        failures = prefs.getInt(KEY_PIN_FAILURES, 0),
        lockDurationMillis = prefs.getLong(KEY_PIN_LOCK_DURATION, 0),
        lockStartElapsedMillis = prefs.getLong(KEY_PIN_LOCK_START, 0),
        lockUntilWallMillis = prefs.getLong(KEY_PIN_LOCK_UNTIL, 0),
    )

    private fun saveAttempts(state: PinAttemptState) {
        // commit = true (síncrono): o contador de erros tem que estar no disco antes da próxima
        // tentativa, senão matar o app logo depois de errar zeraria o bloqueio.
        prefs.edit(commit = true) {
            putInt(KEY_PIN_FAILURES, state.failures)
            putLong(KEY_PIN_LOCK_DURATION, state.lockDurationMillis)
            putLong(KEY_PIN_LOCK_START, state.lockStartElapsedMillis)
            putLong(KEY_PIN_LOCK_UNTIL, state.lockUntilWallMillis)
        }
    }

    private fun encode(bytes: ByteArray) = Base64.encodeToString(bytes, Base64.NO_WRAP)
    private fun decode(text: String) = Base64.decode(text, Base64.NO_WRAP)

    companion object {
        private const val PREFS = "kid_launcher"
        private const val KEY_SETTINGS = "settings"
        private const val KEY_USAGE = "usage"
        private const val KEY_HIGH_WATER_MARK = "clock_high_water_mark"
        private const val KEY_PAUSED_UNTIL = "guard_paused_until"
        private const val KEY_PIN_HASH = "pin_hash"
        private const val KEY_PIN_SALT = "pin_salt"
        private const val KEY_PIN_ITERATIONS = "pin_iterations"
        private const val KEY_PIN_FAILURES = "pin_failures"
        private const val KEY_PIN_LOCK_DURATION = "pin_lock_duration"
        private const val KEY_PIN_LOCK_START = "pin_lock_start_elapsed"
        private const val KEY_PIN_LOCK_UNTIL = "pin_lock_until_wall"

        @Volatile private var instance: Repository? = null

        /** Instância única do processo (como um módulo singleton em JS). */
        fun get(context: Context): Repository = instance ?: synchronized(this) {
            instance ?: Repository(
                context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE),
            ).also { instance = it }
        }

        /** Regra impossível (fim = início): o motor devolve InvalidConfig e bloqueia. */
        private fun corruptedSettings(): AppSettings {
            val noon = LocalTime.NOON
            return AppSettings(
                AppSettings.defaults().policy.copy(
                    general = TimeRule(noon, noon),
                ),
            )
        }
    }
}
