package com.leonoro.kidsfirelauncher.ui

import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import com.leonoro.kidsfirelauncher.data.InstalledApp
import com.leonoro.kidsfirelauncher.enforcement.ForegroundClassifier

/**
 * Consulta ao Android dos apps com ícone na tela inicial (ADR-028). A lógica de ordem e filtro
 * fica no AppCatalog (Kotlin puro, testado na JVM); aqui só se busca o dado.
 */
object InstalledApps {

    /**
     * Apps de TV (LEANBACK_LAUNCHER) e de celular (LAUNCHER), juntos. No Android 11+ a consulta
     * depende do `<queries>` com estes intents no manifest; no Android 9 do stick ela é livre.
     */
    fun query(pm: PackageManager): List<InstalledApp> =
        listOf(Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER).flatMap { category ->
            val intent = Intent(Intent.ACTION_MAIN).addCategory(category)
            pm.queryIntentActivities(intent, 0).map {
                InstalledApp(it.activityInfo.packageName, it.loadLabel(pm).toString())
            }
        }.distinctBy { it.packageName }

    /** Pacotes que nunca entram na grade: o nosso app, a Home e as telas de sistema proibidas (RF-05). */
    fun hiddenPackages(ownPackage: String): Set<String> =
        setOf(ownPackage) + ForegroundClassifier.AMAZON_LAUNCHERS + ForegroundClassifier.AMAZON_FORBIDDEN

    /** Banner de TV (16:9) se houver; senão o ícone. */
    fun image(pm: PackageManager, packageName: String): Drawable? = runCatching {
        val info = pm.getApplicationInfo(packageName, 0)
        pm.getApplicationBanner(info) ?: pm.getApplicationIcon(info)
    }.getOrNull()
}
