package com.leonoro.kidsfirelauncher.data

/** App com ícone na tela inicial do aparelho (o que o adulto pode liberar). */
data class InstalledApp(val packageName: String, val label: String)

/** Card da grade de apps na configuração do adulto. */
data class CatalogEntry(val packageName: String, val label: String, val enabled: Boolean, val isMain: Boolean)

/**
 * Lista dinâmica de apps (ADR-028): junta o que está instalado com o que o adulto liberou.
 * Kotlin puro; quem chama consulta o PackageManager e passa a lista pronta.
 */
object AppCatalog {

    private val byLabel = compareBy<InstalledApp, String>(String.CASE_INSENSITIVE_ORDER) { it.label }.thenBy { it.packageName }

    /**
     * Grade do adulto: todos os instalados menos os escondidos (nosso app, Home, loja, configurações),
     * os liberados primeiro e cada grupo em ordem alfabética.
     */
    fun grid(installed: List<InstalledApp>, settings: AppSettings, hidden: Set<String>): List<CatalogEntry> {
        val enabled = settings.policy.apps.filter { it.enabled }.map { it.packageName }.toSet()
        return installed
            .distinctBy { it.packageName }
            .filter { it.packageName !in hidden }
            .sortedWith(compareBy<InstalledApp> { it.packageName !in enabled }.then(byLabel))
            .map { CatalogEntry(it.packageName, it.label, it.packageName in enabled, it.packageName == settings.mainApp) }
    }

    /** Menu da criança: liberados e instalados, com o app inicial primeiro e o resto em ordem alfabética. */
    fun menu(installed: List<InstalledApp>, settings: AppSettings): List<InstalledApp> {
        val enabled = settings.policy.apps.filter { it.enabled }.map { it.packageName }.toSet()
        return installed
            .distinctBy { it.packageName }
            .filter { it.packageName in enabled }
            .sortedWith(compareBy<InstalledApp> { it.packageName != settings.mainApp }.then(byLabel))
    }
}
