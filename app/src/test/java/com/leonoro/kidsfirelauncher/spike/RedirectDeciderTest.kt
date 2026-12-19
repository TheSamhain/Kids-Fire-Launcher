package com.leonoro.kidsfirelauncher.spike

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Testes da decisão de redirecionar do Spike 1 (fiscal por acessibilidade, ADR-002).
 * O relógio é falso (uma variável que o teste avança), como no React Testing Library
 * com `jest.useFakeTimers()`: nada depende da hora real.
 */
class RedirectDeciderTest {

    private val ownPackage = "com.leonoro.kidsfirelauncher"
    private val launcherPackage = "com.amazon.tv.launcher"
    private var now = 10_000L

    private fun decider() = RedirectDecider(
        ownPackage = ownPackage,
        launcherPackages = setOf(launcherPackage),
        cooldownMillis = 1_500L,
        nowMillis = { now },
    )

    // Verifica: ver o launcher da Amazon em primeiro plano manda redirecionar.
    // Por quê: é a hipótese (d) do Spike 1, tirar a criança da Home com anúncios.
    @Test
    fun launcherEventTriggersRedirect() {
        assertTrue(decider().shouldRedirect(launcherPackage))
    }

    // Verifica: evento do nosso próprio app nunca redireciona.
    // Por quê: redirecionar para nós mesmos geraria loop infinito de Activity.
    @Test
    fun ownPackageNeverTriggersRedirect() {
        assertFalse(decider().shouldRedirect(ownPackage))
    }

    // Verifica: outros apps (ex.: Moonfin) não são redirecionados no spike.
    // Por quê: o spike só mede o launcher; bloquear apps é regra do motor, fora do escopo aqui.
    @Test
    fun otherAppDoesNotTriggerRedirect() {
        assertFalse(decider().shouldRedirect("org.example.player"))
    }

    // Verifica: evento sem pacote (o Android pode mandar nulo) não redireciona.
    // Por quê: na dúvida o fiscal não age; erro interno é falha aberta (ADR-007).
    @Test
    fun nullPackageDoesNotTriggerRedirect() {
        assertFalse(decider().shouldRedirect(null))
    }

    // Verifica: dois eventos do launcher dentro do intervalo de espera geram um só redirecionamento.
    // Por quê: o launcher costuma emitir vários eventos seguidos; sem espera abriríamos o menu
    // várias vezes, o "loop" que o Spike 1 precisa descartar.
    @Test
    fun repeatedLauncherEventsWithinCooldownRedirectOnce() {
        val decider = decider()
        assertTrue(decider.shouldRedirect(launcherPackage))
        now += 1_499L
        assertFalse(decider.shouldRedirect(launcherPackage))
    }

    // Verifica: depois do intervalo de espera o launcher volta a ser redirecionado.
    // Por quê: a criança pode apertar Home de novo; o fiscal não pode "desligar" após o 1º uso.
    @Test
    fun launcherEventAfterCooldownRedirectsAgain() {
        val decider = decider()
        assertTrue(decider.shouldRedirect(launcherPackage))
        now += 1_500L
        assertTrue(decider.shouldRedirect(launcherPackage))
    }
}
