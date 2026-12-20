package com.leonoro.kidsfirelauncher.policy

import java.time.Duration
import java.time.LocalTime

/**
 * Motor de política (ADR-004): decide se um app pode ser usado agora.
 * Função pura: mesma entrada, mesma saída. Não guarda estado nem lê o relógio sozinho.
 */
object PolicyEngine {

    /**
     * @param clockValid falso quando o relógio foi considerado inválido (ver [ClockGuard]);
     *        nesse caso o motor bloqueia sempre (falha fechada, ADR-007), mesmo com crédito.
     */
    fun evaluate(
        config: PolicyConfig,
        usage: Usage,
        packageName: String,
        clock: Clock,
        clockValid: Boolean = true,
    ): Decision {
        val now = clock.now()
        val today = now.toLocalDate()
        val time = now.toLocalTime()
        // Uso de outro dia vale como vazio: virada à meia-noite (RF-07), crédito incluído (RF-14).
        val todayUsage = usage.forDate(today)

        // App fora da lista ou desligado: nem o crédito libera (o crédito prorroga tempo, não apps).
        val appRule = config.appRule(packageName)
        if (appRule == null || !appRule.enabled) return Decision.Block(BlockReason.AppNotAllowed)

        // Relógio inválido sempre bloqueia, mesmo com crédito (ADR-007, cenário 16). A saída do
        // adulto é a tela de configuração, que permite reconhecer a hora atual como válida.
        if (!clockValid) return Decision.Block(BlockReason.InvalidClock)

        val reason = blockReason(config, appRule, todayUsage, time)
        if (reason != null) {
            // Prorrogação manual (RF-14): vale fora da janela ou do limite.
            if (todayUsage.credit > Duration.ZERO) {
                return allow(todayUsage.credit, config.warnBefore, usingCredit = true)
            }
            return Decision.Block(reason)
        }

        return allow(remaining(config.general, appRule, todayUsage, packageName, time), config.warnBefore)
    }

    /** Primeiro motivo de bloqueio, na ordem: configuração, janelas, limites. */
    private fun blockReason(
        config: PolicyConfig,
        appRule: AppRule,
        usage: Usage,
        time: LocalTime,
    ): BlockReason? = when {
        !config.isValid -> BlockReason.InvalidConfig
        !config.general.isInsideWindow(time) -> BlockReason.OutsideWindow
        !appRule.rule.isInsideWindow(time) -> BlockReason.AppWindow
        isExhausted(config.general.dailyLimit, usage.generalUsed) -> BlockReason.DailyLimit
        isExhausted(appRule.rule.dailyLimit, usage.appUsed(appRule.packageName)) -> BlockReason.AppLimit
        else -> null
    }

    private fun isExhausted(limit: Duration?, used: Duration): Boolean = limit != null && used >= limit

    /**
     * Tempo até o primeiro bloqueio: o menor entre os limites restantes e o tempo até o fim
     * das janelas (RF-09: a regra mais restritiva vence). null = nenhuma regra limita.
     */
    private fun remaining(
        general: TimeRule,
        appRule: AppRule,
        usage: Usage,
        packageName: String,
        time: LocalTime,
    ): Duration? = listOfNotNull(
        general.dailyLimit?.minus(usage.generalUsed),
        appRule.rule.dailyLimit?.minus(usage.appUsed(packageName)),
        general.windowEnd?.let { Duration.between(time, it) },
        appRule.rule.windowEnd?.let { Duration.between(time, it) },
    ).minOrNull()

    private fun allow(remaining: Duration?, warnBefore: Duration, usingCredit: Boolean = false): Decision.Allow {
        val warn = remaining != null && warnBefore > Duration.ZERO && remaining <= warnBefore
        return Decision.Allow(remaining, warn, usingCredit)
    }
}
