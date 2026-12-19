package com.leonoro.kidsfirelauncher.spike

/**
 * Decide, a cada troca de janela, se o fiscal do Spike 1 deve abrir o nosso menu.
 * Protótipo descartável (doc/spikes.md): o motor de política definitivo fica no `:core-policy`.
 *
 * Kotlin puro (sem `android.*`) para rodar no teste de JVM. O tempo vem de fora por
 * `nowMillis`, como uma função injetada em JS, e o serviço passa um relógio monotônico.
 *
 * Não é thread-safe: o serviço de acessibilidade entrega os eventos sempre na thread principal.
 */
class RedirectDecider(
    private val ownPackage: String,
    private val launcherPackages: Set<String> = AMAZON_LAUNCHER_PACKAGES,
    private val cooldownMillis: Long = DEFAULT_COOLDOWN_MILLIS,
    private val nowMillis: () -> Long,
) {
    // Momento do último redirecionamento; null = nunca redirecionou.
    private var lastRedirectAt: Long? = null

    fun shouldRedirect(packageName: String?): Boolean {
        if (packageName == null || packageName == ownPackage) return false
        if (packageName !in launcherPackages) return false

        val now = nowMillis()
        val last = lastRedirectAt
        // Espera entre redirecionamentos: o launcher dispara vários eventos seguidos.
        if (last != null && now - last < cooldownMillis) return false

        lastRedirectAt = now
        return true
    }

    companion object {
        // NÃO VERIFICADO no Fire OS 7.7.1.8: o log do Spike 1 confirma o pacote real.
        val AMAZON_LAUNCHER_PACKAGES = setOf("com.amazon.tv.launcher")

        // Proposta inicial; o Spike 1 mede se é suficiente para não haver loop.
        const val DEFAULT_COOLDOWN_MILLIS = 1_500L
    }
}
