package com.leonoro.kidsfirelauncher.data

import com.leonoro.kidsfirelauncher.policy.AppRule
import com.leonoro.kidsfirelauncher.policy.PolicyConfig
import com.leonoro.kidsfirelauncher.policy.TimeRule
import java.time.Duration
import java.time.LocalTime

/**
 * Configuração completa do adulto: regras do motor + valor padrão da prorrogação manual.
 */
data class AppSettings(
    val policy: PolicyConfig,
    /** Minutos sugeridos na prorrogação manual (RF-14). De 10 em 10, de 10 a 60 (KAN-12). */
    val extensionMinutes: Int = DEFAULT_EXTENSION_MINUTES,
    /** App que abre ao ligar ou acordar (RF-01). null = abre o nosso menu. */
    val mainApp: String? = null,
) {
    companion object {
        const val DEFAULT_EXTENSION_MINUTES = 10

        /** Primeira instalação: nenhum app liberado e sem app inicial (ADR-028). */
        fun defaults(): AppSettings = AppSettings(PolicyConfig())
    }
}

/**
 * Converte [AppSettings] para texto e de volta, para guardar em SharedPreferences.
 *
 * Formato de linhas `chave=valor`, simples de ler e testável na JVM (o `org.json` do Android
 * não roda no teste de JVM). Regra: `início,fim,limite`, com `-` para "não definido";
 * horários em HH:mm e limite em minutos.
 */
object SettingsCodec {

    private const val VERSION = "1"

    fun encode(settings: AppSettings): String = buildString {
        appendLine("v=$VERSION")
        appendLine("warn=${settings.policy.warnBefore.toMinutes()}")
        appendLine("ext=${settings.extensionMinutes}")
        appendLine("general=${encodeRule(settings.policy.general)}")
        appendLine("main=${settings.mainApp ?: "-"}")
        settings.policy.apps.forEach { app ->
            appendLine("app.${app.packageName}=${if (app.enabled) 1 else 0},${encodeRule(app.rule)}")
        }
    }

    /** null = texto corrompido ou de versão desconhecida (quem chama decide a falha). */
    fun decode(text: String): AppSettings? = try {
        val lines = text.lines().filter { it.isNotBlank() }.associate {
            val index = it.indexOf('=')
            require(index > 0)
            it.substring(0, index) to it.substring(index + 1)
        }
        require(lines["v"] == VERSION)
        val apps = lines.filterKeys { it.startsWith("app.") }.map { (key, value) ->
            val parts = value.split(',')
            require(parts.size == 4)
            AppRule(
                packageName = key.removePrefix("app."),
                enabled = when (parts[0]) { "1" -> true; "0" -> false; else -> error("enabled") },
                rule = decodeRule(parts.drop(1)),
            )
        }
        AppSettings(
            policy = PolicyConfig(
                general = decodeRule(lines.getValue("general").split(',')),
                apps = apps,
                warnBefore = Duration.ofMinutes(lines.getValue("warn").toLong().also { require(it >= 0) }),
            ),
            extensionMinutes = lines.getValue("ext").toInt().also { require(it > 0) },
            // Chave ausente (texto gravado antes da ADR-028) = sem app inicial.
            mainApp = lines["main"]?.takeUnless { it == "-" },
        )
    } catch (e: RuntimeException) {
        null
    }

    private fun encodeRule(rule: TimeRule): String = listOf(
        rule.windowStart?.toString() ?: "-",
        rule.windowEnd?.toString() ?: "-",
        rule.dailyLimit?.toMinutes()?.toString() ?: "-",
    ).joinToString(",")

    private fun decodeRule(parts: List<String>): TimeRule {
        require(parts.size == 3)
        return TimeRule(
            windowStart = parts[0].takeUnless { it == "-" }?.let(LocalTime::parse),
            windowEnd = parts[1].takeUnless { it == "-" }?.let(LocalTime::parse),
            dailyLimit = parts[2].takeUnless { it == "-" }?.let { Duration.ofMinutes(it.toLong()) },
        )
    }
}
