package com.leonoro.kidsfirelauncher.policy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Testes do motor de política com os cenários de aceite de `doc/requisitos.md`.
 * Configuração de exemplo (a mesma da tabela): geral 10:00–19:00 e limite 2 h;
 * YouTube com limite de 30 min e janela 10:00–12:00.
 */
class PolicyEngineTest {

    private val wholphin = "com.github.damontecres.wholphin"
    private val youtube = "com.amazon.firetv.youtube"
    private val today: LocalDate = LocalDate.of(2026, 12, 21)

    private val exampleConfig = PolicyConfig(
        general = TimeRule(LocalTime.of(10, 0), LocalTime.of(19, 0), Duration.ofHours(2)),
        apps = listOf(
            AppRule(wholphin),
            AppRule(youtube, rule = TimeRule(LocalTime.of(10, 0), LocalTime.of(12, 0), Duration.ofMinutes(30))),
        ),
        warnBefore = Duration.ofMinutes(5),
    )

    private fun at(hour: Int, minute: Int) = Clock { LocalDateTime.of(today, LocalTime.of(hour, minute)) }

    private fun emptyUsage() = Usage(today)

    // Cenário 1. O quê: às 09:59, antes da janela geral, o Wholphin é bloqueado.
    // Por quê: a janela geral é a regra base do adulto (RF-07).
    @Test
    fun blocksBeforeGeneralWindow() {
        val decision = PolicyEngine.evaluate(exampleConfig, emptyUsage(), wholphin, at(9, 59))
        assertEquals(Decision.Block(BlockReason.OutsideWindow), decision)
    }

    // Cenário 2. O quê: às 10:00 libera, com 2 h restantes (o limite é mais curto que a janela).
    // Por quê: início da janela é inclusivo e o restante mostra a regra mais restritiva (RF-09).
    @Test
    fun allowsAtWindowStartWithLimitAsRemaining() {
        val decision = PolicyEngine.evaluate(exampleConfig, emptyUsage(), wholphin, at(10, 0))
        assertEquals(Decision.Allow(Duration.ofHours(2)), decision)
    }

    // Cenário 3. O quê: às 12:00 o YouTube bloqueia pela janela dele; o Wholphin segue liberado.
    // Por quê: a janela do app só vale para o app (RF-08), e o fim da janela é exclusivo.
    @Test
    fun appWindowBlocksOnlyThatApp() {
        assertEquals(
            Decision.Block(BlockReason.AppWindow),
            PolicyEngine.evaluate(exampleConfig, emptyUsage(), youtube, at(12, 0)),
        )
        assertTrue(PolicyEngine.evaluate(exampleConfig, emptyUsage(), wholphin, at(12, 0)) is Decision.Allow)
    }

    // Cenário 4. O quê: com 30 min de YouTube usados, o YouTube bloqueia pelo limite dele.
    // Por quê: limite por app (RF-08); o consumo do geral é testado no UsageAccountantTest.
    @Test
    fun appLimitBlocksApp() {
        val usage = Usage(today, Duration.ofMinutes(30), mapOf(youtube to Duration.ofMinutes(30)))
        assertEquals(
            Decision.Block(BlockReason.AppLimit),
            PolicyEngine.evaluate(exampleConfig, usage, youtube, at(11, 0)),
        )
    }

    // Cenário 5. O quê: restam 10 min no geral e 30 no YouTube → o YouTube tem 10 min.
    // Por quê: a regra mais restritiva vence (RF-09, ADR-006).
    @Test
    fun mostRestrictiveRemainingWins() {
        val usage = Usage(today, Duration.ofMinutes(110))
        val decision = PolicyEngine.evaluate(exampleConfig, usage, youtube, at(10, 30))
        assertEquals(Duration.ofMinutes(10), (decision as Decision.Allow).remaining)
    }

    // Cenário 7. O quê: às 19:00 tudo bloqueia.
    // Por quê: o fim da janela geral é exclusivo e vale para todos os apps.
    @Test
    fun blocksEverythingAtGeneralWindowEnd() {
        assertEquals(
            Decision.Block(BlockReason.OutsideWindow),
            PolicyEngine.evaluate(exampleConfig, emptyUsage(), wholphin, at(19, 0)),
        )
    }

    // Cenário 8. O quê: só início 08:00 + limite 2 h. Às 07:59 bloqueia; às 08:00 libera 2 h.
    // Por quê: janela com só um lado é permitida (RF-07); sem fim, o restante vem do limite.
    @Test
    fun onlyStartWindowWithLimit() {
        val config = PolicyConfig(
            general = TimeRule(windowStart = LocalTime.of(8, 0), dailyLimit = Duration.ofHours(2)),
            apps = listOf(AppRule(wholphin)),
        )
        assertEquals(
            Decision.Block(BlockReason.OutsideWindow),
            PolicyEngine.evaluate(config, emptyUsage(), wholphin, at(7, 59)),
        )
        assertEquals(
            Decision.Allow(Duration.ofHours(2)),
            PolicyEngine.evaluate(config, emptyUsage(), wholphin, at(8, 0)),
        )
    }

    // Cenário 9. O quê: só fim 19:00 + limite 3 h. Às 17:00 o restante é 2 h (a janela acaba antes).
    // Por quê: o que vier primeiro, fim da janela ou fim do limite, define o restante.
    @Test
    fun onlyEndWindowWithLimitUsesWhicheverComesFirst() {
        val config = PolicyConfig(
            general = TimeRule(windowEnd = LocalTime.of(19, 0), dailyLimit = Duration.ofHours(3)),
            apps = listOf(AppRule(wholphin)),
        )
        val decision = PolicyEngine.evaluate(config, emptyUsage(), wholphin, at(17, 0))
        assertEquals(Decision.Allow(Duration.ofHours(2)), decision)
    }

    // O quê: limite geral esgotado bloqueia com o motivo do limite geral.
    // Por quê: o adulto (e a tela de bloqueio) precisa do motivo certo.
    @Test
    fun generalLimitBlocks() {
        val usage = Usage(today, Duration.ofHours(2))
        assertEquals(
            Decision.Block(BlockReason.DailyLimit),
            PolicyEngine.evaluate(exampleConfig, usage, wholphin, at(15, 0)),
        )
    }

    // Cenário 10. O quê: uso de ontem não conta hoje.
    // Por quê: o uso é zerado à meia-noite (RF-07).
    @Test
    fun usageFromYesterdayIsIgnored() {
        val usage = Usage(today.minusDays(1), Duration.ofHours(2))
        assertEquals(
            Decision.Allow(Duration.ofHours(2)),
            PolicyEngine.evaluate(exampleConfig, usage, wholphin, at(10, 0)),
        )
    }

    // Cenário 15. O quê: fora da janela, com 15 min de crédito do adulto, libera por 15 min.
    // Por quê: a prorrogação manual vale mesmo fora da janela ou do limite (RF-14).
    @Test
    fun manualCreditAllowsOutsideWindow() {
        val usage = Usage(today, credit = Duration.ofMinutes(15))
        val decision = PolicyEngine.evaluate(exampleConfig, usage, wholphin, at(20, 0))
        assertEquals(Decision.Allow(Duration.ofMinutes(15), warn = false, usingCredit = true), decision)
    }

    // O quê: crédito de ontem não vale hoje.
    // Por quê: o crédito expira à meia-noite (RF-14).
    @Test
    fun creditFromYesterdayExpires() {
        val usage = Usage(today.minusDays(1), credit = Duration.ofMinutes(15))
        assertEquals(
            Decision.Block(BlockReason.OutsideWindow),
            PolicyEngine.evaluate(exampleConfig, usage, wholphin, at(20, 0)),
        )
    }

    // O quê: dentro das regras, o crédito não é usado.
    // Por quê: o crédito só deve ser gasto quando as regras normais bloqueariam.
    @Test
    fun creditIsNotUsedWhileRulesAllow() {
        val usage = Usage(today, credit = Duration.ofMinutes(15))
        val decision = PolicyEngine.evaluate(exampleConfig, usage, wholphin, at(10, 0)) as Decision.Allow
        assertFalse(decision.usingCredit)
    }

    // Cenário 16. O quê: relógio inválido bloqueia.
    // Por quê: falha fechada (ADR-007): mexer no relógio não pode liberar tempo.
    @Test
    fun invalidClockBlocks() {
        assertEquals(
            Decision.Block(BlockReason.InvalidClock),
            PolicyEngine.evaluate(exampleConfig, emptyUsage(), wholphin, at(10, 0), clockValid = false),
        )
    }

    // O quê: com relógio inválido, nem o crédito manual libera.
    // Por quê: ADR-007 e cenário 16 (falha fechada); o RF-14 só abre exceção para janela e limite.
    @Test
    fun creditDoesNotOverrideInvalidClock() {
        val usage = Usage(today, credit = Duration.ofMinutes(10))
        assertEquals(
            Decision.Block(BlockReason.InvalidClock),
            PolicyEngine.evaluate(exampleConfig, usage, wholphin, at(10, 0), clockValid = false),
        )
    }

    // Cenário 17. O quê: sem janela e sem limite, libera sem restante.
    // Por quê: o adulto pode usar só o menu e a lista de apps, sem regra de tempo.
    @Test
    fun noRulesAllowsWithoutLimit() {
        val config = PolicyConfig(apps = listOf(AppRule(wholphin)))
        assertEquals(Decision.Allow(null), PolicyEngine.evaluate(config, emptyUsage(), wholphin, at(3, 0)))
    }

    // Cenário 18. O quê: configuração inválida (fim antes do início) bloqueia.
    // Por quê: regra ambígua → falha fechada (ADR-007).
    @Test
    fun invalidConfigBlocks() {
        val config = PolicyConfig(
            general = TimeRule(LocalTime.of(18, 0), LocalTime.of(10, 0)),
            apps = listOf(AppRule(wholphin)),
        )
        assertEquals(
            Decision.Block(BlockReason.InvalidConfig),
            PolicyEngine.evaluate(config, emptyUsage(), wholphin, at(12, 0)),
        )
    }

    // O quê: app fora da lista ou desligado pelo adulto é bloqueado, mesmo com crédito.
    // Por quê: o crédito prorroga tempo, não libera apps que o adulto não escolheu (RF-03, RF-06).
    @Test
    fun unknownOrDisabledAppIsNotAllowed() {
        val config = exampleConfig.copy(apps = listOf(AppRule(wholphin, enabled = false)))
        val usage = Usage(today, credit = Duration.ofMinutes(15))
        assertEquals(
            Decision.Block(BlockReason.AppNotAllowed),
            PolicyEngine.evaluate(config, usage, wholphin, at(10, 0)),
        )
        assertEquals(
            Decision.Block(BlockReason.AppNotAllowed),
            PolicyEngine.evaluate(config, usage, "com.example.other", at(10, 0)),
        )
    }

    // O quê: faltando 5 min ou menos, a decisão sai com aviso.
    // Por quê: aviso prévio visual antes do bloqueio (RF-11).
    @Test
    fun warnsWithinWarnBefore() {
        val usage = Usage(today, Duration.ofMinutes(115))
        val decision = PolicyEngine.evaluate(exampleConfig, usage, wholphin, at(11, 0))
        assertEquals(Decision.Allow(Duration.ofMinutes(5), warn = true), decision)
    }

    // O quê: o aviso também vale para o fim da janela, não só do limite.
    // Por quê: às 18:57 faltam 3 min para o bloqueio das 19:00.
    @Test
    fun warnsBeforeWindowEnd() {
        val decision = PolicyEngine.evaluate(exampleConfig, emptyUsage(), wholphin, at(18, 57)) as Decision.Allow
        assertEquals(Duration.ofMinutes(3), decision.remaining)
        assertTrue(decision.warn)
    }

    // O quê: aviso desligado (antecedência zero) nunca avisa.
    // Por quê: o adulto pode desligar o aviso (RF-11 configurável).
    @Test
    fun zeroWarnBeforeNeverWarns() {
        val config = exampleConfig.copy(warnBefore = Duration.ZERO)
        val usage = Usage(today, Duration.ofMinutes(119))
        val decision = PolicyEngine.evaluate(config, usage, wholphin, at(11, 0)) as Decision.Allow
        assertFalse(decision.warn)
    }
}
