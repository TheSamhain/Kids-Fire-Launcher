package com.leonoro.kidsfirelauncher.ui

import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.core.graphics.drawable.toBitmap
import com.leonoro.kidsfirelauncher.data.AppCatalog
import com.leonoro.kidsfirelauncher.data.CatalogEntry
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.leonoro.kidsfirelauncher.R
import com.leonoro.kidsfirelauncher.data.AppSettings
import com.leonoro.kidsfirelauncher.data.Repository
import com.leonoro.kidsfirelauncher.enforcement.GuardService
import com.leonoro.kidsfirelauncher.policy.ClockGuard
import com.leonoro.kidsfirelauncher.policy.TimeRule
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/**
 * Configurações do adulto (RF-06): situação dos serviços, uso de hoje, regra geral, regra por
 * app (RF-08), aviso prévio (RF-11), prorrogação padrão (RF-14), troca de PIN e manutenção.
 * Lista vertical: cima/baixo navega, esquerda/direita muda o valor, centro liga ou desliga.
 */
@Composable
fun SettingsScreen(
    repository: Repository,
    initialMessage: String?,
    onChangePin: () -> Unit,
    onExit: () -> Unit,
) {
    val context = LocalContext.current
    var settings by remember { mutableStateOf(repository.settings()) }
    // Última versão gravada: Voltar com mudanças pendentes avisa antes de sair.
    var saved by remember { mutableStateOf(settings) }
    var backWarned by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf(initialMessage) }
    var refresh by remember { mutableIntStateOf(0) }
    val first = remember { FocusRequester() }
    val pm = context.packageManager
    // App aberto na tela de detalhe (null = lista geral). `snapshot` guarda o antes, para desfazer.
    var selected by remember { mutableStateOf<String?>(null) }
    // Último app aberto: o foco volta para o card dele ao sair do detalhe (D-pad não se perde).
    var lastSelected by remember { mutableStateOf<String?>(null) }
    val returnTile = remember { FocusRequester() }
    val saveButton = remember { FocusRequester() }
    var snapshot by remember { mutableStateOf(settings) }
    val catalog = remember(settings) {
        AppCatalog.grid(InstalledApps.query(pm), settings, InstalledApps.hiddenPackages(context.packageName))
    }

    val unsavedText = stringResource(R.string.settings_unsaved)
    // Voltar do controle: no detalhe volta à grade; na lista, com mudanças pendentes, avisa uma vez.
    BackHandler {
        when {
            selected != null -> selected = null
            settings != saved && !backWarned -> {
                backWarned = true
                message = unsavedText
                // Leva o foco ao Salvar: a mensagem aparece logo acima dele.
                runCatching { saveButton.requestFocus() }
            }
            else -> onExit()
        }
    }

    selected?.let { pkg ->
        AppDetail(
            label = catalog.firstOrNull { it.packageName == pkg }?.label ?: appLabel(pm, pkg),
            settings = settings,
            packageName = pkg,
            onChange = { settings = it },
            onBack = { selected = null },
            onCancel = {
                settings = snapshot
                selected = null
            },
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 96.dp, vertical = 32.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(stringResource(R.string.adult_title_settings), fontSize = 32.sp, color = Color.White)
        Text(stringResource(R.string.settings_hint), fontSize = 16.sp, color = Color(0xFFB0BEC5))
        message?.let { Text(it, fontSize = 20.sp, color = Color(0xFFFFCC80)) }

        // ----- Situação -----
        key(refresh) {
            Section(stringResource(R.string.settings_section_status))
            Info(stringResource(if (GuardService.isEnabled(context)) R.string.settings_guard_on else R.string.settings_guard_off))
            Info(
                stringResource(
                    if (GuardService.isPlaybackListenerEnabled(context)) R.string.settings_listener_on else R.string.settings_listener_off,
                ),
            )
            val clockOk = ClockGuard.isValid(LocalDateTime.now(), repository.highWaterMark())
            Info(stringResource(if (clockOk) R.string.settings_clock_ok else R.string.settings_clock_invalid))
            repository.pausedUntil()?.takeIf { it.isAfter(LocalDateTime.now()) }?.let {
                Info(stringResource(R.string.settings_guard_paused, it.format(DateTimeFormatter.ofPattern("HH:mm"))))
            }
            val usage = repository.usage().forDate(LocalDate.now())
            Info(stringResource(R.string.settings_usage_today, usage.generalUsed.toMinutes().toInt()))
            usage.perAppUsed.forEach { (pkg, used) ->
                Info(stringResource(R.string.settings_usage_app, appLabel(pm, pkg), used.toMinutes().toInt()))
            }
            if (!usage.credit.isZero) Info(stringResource(R.string.settings_credit, usage.credit.toMinutes().toInt()))
        }

        // ----- Regra geral -----
        Section(stringResource(R.string.settings_section_general))
        RuleRows(settings.policy.general, modifier = Modifier.focusRequester(first)) {
            settings = settings.copy(policy = settings.policy.copy(general = it))
        }
        ValueRow(
            stringResource(R.string.settings_warn_before),
            minutesText(settings.policy.warnBefore.toMinutes().toInt()),
            onStep = { forward ->
                val value = SettingsEditor.stepMinutes(settings.policy.warnBefore.toMinutes().toInt(), forward, 1, 0, 30)
                settings = settings.copy(policy = settings.policy.copy(warnBefore = Duration.ofMinutes(value.toLong())))
            },
        )
        ValueRow(
            stringResource(R.string.settings_extension_default),
            minutesText(SettingsEditor.normalizeExtension(settings.extensionMinutes)),
            onStep = { forward ->
                settings = settings.copy(extensionMinutes = SettingsEditor.stepExtension(settings.extensionMinutes, forward))
            },
        )

        // ----- Apps do aparelho (ADR-028) -----
        Section(stringResource(R.string.settings_section_apps))
        Text(stringResource(R.string.settings_apps_hint), fontSize = 16.sp, color = Color(0xFFB0BEC5))
        if (catalog.isEmpty()) Info(stringResource(R.string.settings_apps_empty))
        catalog.chunked(GRID_COLUMNS).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                row.forEach { entry ->
                    val tileModifier = if (entry.packageName == lastSelected) Modifier.focusRequester(returnTile) else Modifier
                    AppTile(entry, pm, Modifier.weight(1f).then(tileModifier)) {
                        snapshot = settings
                        selected = entry.packageName
                        lastSelected = entry.packageName
                    }
                }
                repeat(GRID_COLUMNS - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }

        // ----- Ações -----
        Section(stringResource(R.string.settings_section_actions))
        // Repete a mensagem aqui: o topo da lista está fora da tela quando o foco chega nas ações.
        message?.let { Text(it, fontSize = 20.sp, color = Color(0xFFFFCC80)) }
        val savedText = stringResource(R.string.settings_saved)
        val invalidText = stringResource(R.string.settings_invalid)
        AdultButton(stringResource(R.string.settings_save), Modifier.focusRequester(saveButton)) {
            if (settings.policy.isValid) {
                repository.saveSettings(settings)
                saved = settings
                backWarned = false
                message = savedText
            } else {
                message = invalidText
            }
        }
        AdultButton(stringResource(R.string.settings_change_pin), onClick = onChangePin)
        AdultButton(stringResource(R.string.settings_pause_guard)) {
            repository.pauseGuard(LocalDateTime.now().plusMinutes(15))
            refresh++
        }
        AdultButton(stringResource(R.string.settings_resume_guard)) {
            repository.pauseGuard(null)
            refresh++
        }
        AdultButton(stringResource(R.string.settings_accept_clock)) {
            repository.acceptCurrentClock()
            refresh++
        }
        AdultButton(stringResource(R.string.settings_exit), onClick = onExit)
    }
    LaunchedEffect(Unit) {
        runCatching { if (lastSelected != null) returnTile.requestFocus() else first.requestFocus() }
    }
}

private const val GRID_COLUMNS = 5

/** Card da grade: imagem do app, nome e marcas (🚫 fora do menu, ⭐ abre ao ligar). */
@Composable
private fun AppTile(entry: CatalogEntry, pm: PackageManager, modifier: Modifier, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = modifier
            .onFocusChanged { focused = it.isFocused }
            .dpadClickable(onClick)
            .background(if (focused) Color(0xFF455A64) else Color(0xFF37474F), shape)
            .border(3.dp, if (focused) Color(0xFFFFC107) else Color.Transparent, shape)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f), contentAlignment = Alignment.Center) {
            val bitmap = remember(entry.packageName) {
                InstalledApps.image(pm, entry.packageName)?.toBitmap(192, 108)?.asImageBitmap()
            }
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize().alpha(if (entry.enabled) 1f else 0.35f),
                )
            }
            if (!entry.enabled) Text(stringResource(R.string.settings_app_disabled_icon), fontSize = 40.sp)
            if (entry.isMain) {
                Text(
                    stringResource(R.string.settings_app_main_icon),
                    fontSize = 24.sp,
                    modifier = Modifier.align(Alignment.TopEnd),
                )
            }
        }
        Text(entry.label, fontSize = 16.sp, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Tela de um app: liberado ou não, abrir ao ligar e a regra dele (RF-06, RF-07, RF-08). */
@Composable
private fun AppDetail(
    label: String,
    settings: AppSettings,
    packageName: String,
    onChange: (AppSettings) -> Unit,
    onBack: () -> Unit,
    onCancel: () -> Unit,
) {
    val first = remember { FocusRequester() }
    val app = settings.policy.appRule(packageName)
    val enabled = app?.enabled == true
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 96.dp, vertical = 32.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(label, fontSize = 32.sp, color = Color.White)
        ValueRow(
            stringResource(R.string.settings_app_enabled),
            stringResource(if (enabled) R.string.settings_yes else R.string.settings_no),
            modifier = Modifier.focusRequester(first),
            onCenter = { onChange(SettingsEditor.setEnabled(settings, packageName, !enabled)) },
        )
        ValueRow(
            stringResource(R.string.settings_app_main),
            stringResource(if (settings.mainApp == packageName) R.string.settings_yes else R.string.settings_no),
            onCenter = { onChange(SettingsEditor.toggleMain(settings, packageName)) },
        )
        RuleRows(app?.rule ?: TimeRule.UNRESTRICTED) { onChange(SettingsEditor.setRule(settings, packageName, it)) }
        Text(stringResource(R.string.settings_hint), fontSize = 16.sp, color = Color(0xFFB0BEC5))
        AdultButton(stringResource(R.string.settings_app_back), onClick = onBack)
        AdultButton(stringResource(R.string.settings_app_cancel), onClick = onCancel)
    }
    LaunchedEffect(packageName) { runCatching { first.requestFocus() } }
}

private fun appLabel(pm: PackageManager, pkg: String): String =
    runCatching { pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString() }.getOrDefault(pkg)

/** Três linhas de uma regra (RF-07): início, fim e limite, cada um opcional. */
@Composable
private fun RuleRows(rule: TimeRule, modifier: Modifier = Modifier, onChange: (TimeRule) -> Unit) {
    ValueRow(
        stringResource(R.string.settings_window_start),
        timeText(rule.windowStart),
        modifier = modifier,
        onCenter = { onChange(SettingsEditor.toggleStart(rule)) },
        onStep = { forward -> rule.windowStart?.let { onChange(rule.copy(windowStart = SettingsEditor.stepTime(it, forward))) } },
    )
    ValueRow(
        stringResource(R.string.settings_window_end),
        timeText(rule.windowEnd),
        onCenter = { onChange(SettingsEditor.toggleEnd(rule)) },
        onStep = { forward -> rule.windowEnd?.let { onChange(rule.copy(windowEnd = SettingsEditor.stepTime(it, forward))) } },
    )
    ValueRow(
        stringResource(R.string.settings_daily_limit),
        rule.dailyLimit?.let { minutesText(it.toMinutes().toInt()) } ?: stringResource(R.string.settings_off),
        onCenter = { onChange(SettingsEditor.toggleLimit(rule)) },
        onStep = { forward -> rule.dailyLimit?.let { onChange(rule.copy(dailyLimit = SettingsEditor.stepLimit(it, forward))) } },
    )
}

@Composable
private fun timeText(time: LocalTime?): String =
    time?.format(DateTimeFormatter.ofPattern("HH:mm")) ?: stringResource(R.string.settings_off)

@Composable
private fun minutesText(minutes: Int): String = stringResource(R.string.settings_minutes, minutes)

@Composable
private fun Section(title: String) {
    Text(title, fontSize = 24.sp, color = Color(0xFF80CBC4), modifier = Modifier.padding(top = 16.dp))
}

@Composable
private fun Info(text: String) {
    Text(text, fontSize = 18.sp, color = Color.White)
}

/** Linha focável: rótulo e valor; esquerda/direita chamam onStep, centro chama onCenter. */
@Composable
private fun ValueRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    onCenter: (() -> Unit)? = null,
    onStep: ((forward: Boolean) -> Unit)? = null,
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier = modifier
            .onFocusChanged { focused = it.isFocused }
            .onKeyEvent { event ->
                val step = onStep
                when (event.key) {
                    Key.DirectionLeft, Key.DirectionRight -> {
                        if (step != null && event.type == KeyEventType.KeyDown) step(event.key == Key.DirectionRight)
                        step != null
                    }
                    else -> false
                }
            }
            .dpadClickable { onCenter?.invoke() }
            .fillMaxWidth()
            .background(if (focused) Color(0xFF455A64) else Color.Transparent, shape)
            .border(2.dp, if (focused) Color(0xFFFFC107) else Color.Transparent, shape)
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Text(label, fontSize = 20.sp, color = Color.White, modifier = Modifier.width(420.dp))
        Text(value, fontSize = 20.sp, color = Color.White)
    }
}
