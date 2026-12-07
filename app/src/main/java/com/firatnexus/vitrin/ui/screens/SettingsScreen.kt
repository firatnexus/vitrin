package com.firatnexus.vitrin.ui.screens

import android.content.ComponentName
import android.content.Intent
import android.provider.Settings
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import com.firatnexus.vitrin.BuildConfig
import com.firatnexus.vitrin.R
import com.firatnexus.vitrin.data.AppStatus
import com.firatnexus.vitrin.data.CatalogRepository
import com.firatnexus.vitrin.data.MotionMode
import com.firatnexus.vitrin.data.ThemeMode
import com.firatnexus.vitrin.ui.LocalActions
import com.firatnexus.vitrin.ui.LocalContainer
import com.firatnexus.vitrin.ui.components.Glyphs
import com.firatnexus.vitrin.ui.components.Hairline
import com.firatnexus.vitrin.ui.components.Kicker
import com.firatnexus.vitrin.ui.components.PillButton
import com.firatnexus.vitrin.ui.components.Segmented
import com.firatnexus.vitrin.ui.theme.Motion
import com.firatnexus.vitrin.ui.theme.Space
import com.firatnexus.vitrin.ui.theme.V
import com.firatnexus.vitrin.ui.theme.motion
import com.firatnexus.vitrin.util.Versions
import com.firatnexus.vitrin.work.UpdateScheduler
import kotlinx.coroutines.launch
import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.foundation.border
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.firatnexus.vitrin.CheckResult
import com.firatnexus.vitrin.ui.ghErrorText
import com.firatnexus.vitrin.util.Format
import java.time.Instant
import android.os.PowerManager
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.semantics.Role
import com.firatnexus.vitrin.data.PaletteId
import com.firatnexus.vitrin.ui.components.ButtonGroup
import com.firatnexus.vitrin.ui.components.VitrinSwitch
import com.firatnexus.vitrin.ui.theme.Palettes

@Composable
fun SettingsScreen(onOpenApp: (String) -> Unit, onProfile: () -> Unit) {
    val ctx = LocalContext.current
    val c = V.colors
    val container = LocalContainer.current
    val actions = LocalActions.current
    val scope = rememberCoroutineScope()
    val settings by container.settings.settings.collectAsState(initial = null)
    val st by container.catalog.state.collectAsState()
    val installed by container.catalog.installed.collectAsState()
    val meta by container.catalog.meta.collectAsState()

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars))
        ScreenTitle(stringResource(R.string.tab_settings), st.catalog?.login?.let { "@$it" })

        // ---- Vitrin self-update -----------------------------------------------------------
        val self = st.catalog?.apps?.firstOrNull { it.key.equals(CatalogRepository.SELF_REPO, true) }
        Group(stringResource(R.string.set_vitrin)) {
            val selfStatus = self?.let { container.catalog.status(it, installed, meta) }
            val text = when {
                self == null -> stringResource(R.string.self_not_found, CatalogRepository.SELF_REPO)
                selfStatus == AppStatus.UpdateAvailable -> stringResource(R.string.self_update, Versions.display(self.latest.tag))
                else -> stringResource(R.string.self_ok, BuildConfig.VERSION_NAME)
            }
            Text(text, style = V.type.body, color = c.ink)
            if (self != null) {
                Spacer(Modifier.height(12.dp))
                PillButton(
                    stringResource(if (selfStatus == AppStatus.UpdateAvailable) R.string.action_update else R.string.action_view),
                    { onOpenApp(self.key) },
                    filled = selfStatus == AppStatus.UpdateAvailable, color = c.brand,
                )
            }
        }

        // ---- Appearance ---------------------------------------------------------------
        Group(stringResource(R.string.set_appearance)) {
            Label(stringResource(R.string.set_theme))
            Segmented(
                listOf(stringResource(R.string.opt_system), stringResource(R.string.opt_light), stringResource(R.string.opt_dark)),
                settings?.theme?.ordinal ?: 0,
                { scope.launch { container.settings.setTheme(ThemeMode.entries[it]) } },
            )
            Spacer(Modifier.height(18.dp))
            Label(stringResource(R.string.set_palette))
            PalettePicker(settings?.palette ?: PaletteId.Ink) { p -> scope.launch { container.settings.setPalette(p) } }
            Spacer(Modifier.height(18.dp))
            Label(stringResource(R.string.set_language))
            val tags = AppCompatDelegate.getApplicationLocales().toLanguageTags()
            val langIdx = when {
                tags.startsWith("tr") -> 1
                tags.startsWith("en") -> 2
                else -> 0
            }
            Segmented(
                listOf(stringResource(R.string.opt_system), "Türkçe", "English"), langIdx,
                {
                    val l = when (it) { 1 -> LocaleListCompat.forLanguageTags("tr"); 2 -> LocaleListCompat.forLanguageTags("en"); else -> LocaleListCompat.getEmptyLocaleList() }
                    AppCompatDelegate.setApplicationLocales(l)
                },
            )
            Spacer(Modifier.height(18.dp))
            Label(stringResource(R.string.set_motion))
            Segmented(
                listOf(stringResource(R.string.opt_system), stringResource(R.string.opt_reduced), stringResource(R.string.opt_full)),
                settings?.motion?.ordinal ?: 0,
                { scope.launch { container.settings.setMotion(MotionMode.entries[it]) } },
            )
            Text(stringResource(R.string.set_motion_hint), style = V.type.bodySmall, color = c.ink3, modifier = Modifier.padding(top = 8.dp))
        }

        // ---- Updates --------------------------------------------------------------------
        Group(stringResource(R.string.set_updates)) {
            Label(stringResource(R.string.set_interval))
            val choices = UpdateScheduler.choices
            val idx = choices.indexOf(settings?.intervalHours ?: 12).coerceAtLeast(0)
            Segmented(
                choices.map { if (it == 0) stringResource(R.string.opt_off) else stringResource(R.string.opt_hours, it) }, idx,
                { i ->
                    scope.launch {
                        container.settings.setInterval(choices[i])
                        UpdateScheduler.apply(ctx, choices[i])
                    }
                },
            )
            Spacer(Modifier.height(14.dp))
            // "Check now" runs in the foreground: spinner, result line, last-check time, haptic.
            var checking by remember { mutableStateOf(false) }
            var result by remember { mutableStateOf<String?>(null) }
            var resultIsError by remember { mutableStateOf(false) }
            val view = LocalView.current
            ButtonGroup {
                CheckNowButton(checking) {
                    if (checking) return@CheckNowButton
                    checking = true
                    result = null
                    view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                    scope.launch {
                        val r = container.checkForUpdates()
                        checking = false
                        when (r) {
                            is CheckResult.Ok -> {
                                resultIsError = false
                                result = if (r.updates == 0) ctx.getString(R.string.check_none)
                                else ctx.resources.getQuantityString(R.plurals.check_found, r.updates, r.updates)
                                view.performHapticFeedback(if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.LONG_PRESS)
                            }
                            is CheckResult.Failed -> {
                                resultIsError = true
                                result = ctx.getString(R.string.check_failed, ghErrorText(ctx, r.error))
                                view.performHapticFeedback(if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.REJECT else HapticFeedbackConstants.LONG_PRESS)
                            }
                        }
                    }
                }
                PillButton(stringResource(R.string.action_notification_settings), {
                    actions.safeStart(
                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName),
                    ) { actions.appDetails() }
                }, filled = false)
                PillButton(stringResource(R.string.action_install_permission), {
                    actions.safeStart(
                        Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, android.net.Uri.parse("package:${ctx.packageName}")),
                    ) { actions.appDetails() }
                }, filled = false)
            }
            result?.let {
                Text(
                    it, style = V.type.body, color = if (resultIsError) c.danger else c.ink,
                    modifier = Modifier.padding(top = 12.dp).semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
            val last = settings?.lastCheck ?: 0L
            Text(
                if (last > 0) stringResource(R.string.check_last_at, Format.dateTime(ctx, Instant.ofEpochMilli(last)))
                else stringResource(R.string.check_never),
                style = V.type.bodySmall, color = c.ink3, modifier = Modifier.padding(top = 6.dp),
            )

            Spacer(Modifier.height(18.dp))
            Hairline()
            Spacer(Modifier.height(14.dp))
            // Text column takes the flexible width; the switch owns a fixed 60dp slot on the right,
            // so the title wraps inside its column and never runs under the switch.
            val pre = settings?.includePre == true
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                    .toggleable(pre, role = Role.Switch) { v -> scope.launch { container.settings.setIncludePre(v) } },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.set_include_pre), style = V.type.body, color = c.ink)
                    Spacer(Modifier.height(4.dp))
                    Text(stringResource(R.string.set_include_pre_hint), style = V.type.bodySmall, color = c.ink3)
                }
                Spacer(Modifier.width(12.dp))
                Box(Modifier.width(60.dp), contentAlignment = Alignment.CenterEnd) {
                    VitrinSwitch(checked = pre, onCheckedChange = null)
                }
            }
        }

        // ---- Xiaomi / Redmi / POCO only ---------------------------------------------------
        if (Background.isXiaomiFamily()) {
            Group(stringResource(R.string.set_miui)) { XiaomiBackground() }
        }

        // ---- Profile (account lives on the Profile page) -----------------------------------
        Group(stringResource(R.string.set_account)) {
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick = onProfile).padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ProfileAvatar(st.catalog?.avatarUrl, st.catalog?.login, 32.dp)
                Spacer(Modifier.width(12.dp))
                Text(
                    st.catalog?.login?.let { stringResource(R.string.profile_row, it) } ?: stringResource(R.string.profile_title),
                    style = V.type.body, color = c.ink, modifier = Modifier.weight(1f), maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
                Icon(Glyphs.Chevron, null, tint = c.ink3, modifier = Modifier.size(20.dp).rotate(-90f))
            }
        }

        // ---- About ------------------------------------------------------------------------
        Group(stringResource(R.string.set_about)) {
            Text("Vitrin ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})", style = V.type.mono, color = c.ink)
            val apps = st.catalog?.apps.orEmpty()
            if (apps.isNotEmpty()) {
                val bySource = apps.groupingBy { meta[it.key]?.takeIf { m -> m.iconPath != null }?.iconSource ?: "letter" }.eachCount()
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(
                        R.string.icon_report,
                        bySource["installed"] ?: 0, bySource["repo"] ?: 0, bySource["apk"] ?: 0, bySource["letter"] ?: 0,
                    ),
                    style = V.type.bodySmall, color = c.ink3,
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.about_unofficial), style = V.type.bodySmall, color = c.ink2)
            Spacer(Modifier.height(4.dp))
            Text(stringResource(R.string.about_license), style = V.type.bodySmall, color = c.ink3)
            Spacer(Modifier.height(12.dp))
            PillButton(stringResource(R.string.link_source), { actions.browse("https://github.com/${CatalogRepository.SELF_REPO}") }, filled = false)
        }
        Spacer(Modifier.height(40.dp))
    }

}

@Composable
private fun CheckNowButton(checking: Boolean, onClick: () -> Unit) {
    val c = V.colors
    Row(
        Modifier.clip(RoundedCornerShape(50)).border(1.dp, c.hairline, RoundedCornerShape(50))
            .clickable(enabled = !checking, onClick = onClick).padding(horizontal = 20.dp, vertical = 13.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // The spinner slot is always reserved so the button's width doesn't jump (and the
        // button group doesn't flip between row and stack) while a check runs.
        Box(Modifier.size(16.dp), contentAlignment = Alignment.Center) {
            if (checking) CircularProgressIndicator(Modifier.size(16.dp), color = c.brand, strokeWidth = 2.dp, trackColor = c.hairline)
        }
        Spacer(Modifier.width(10.dp))
        Text(
            stringResource(if (checking) R.string.check_running else R.string.action_check_now),
            style = V.type.button, color = c.ink, maxLines = 1, softWrap = false,
        )
    }
}

@Composable
private fun Group(title: String, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = Space.gutter)) {
        Spacer(Modifier.height(Space.xxl))
        Kicker(title)
        Spacer(Modifier.height(12.dp))
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(V.colors.surface).border(V.colors.stroke, V.colors.cardStroke, RoundedCornerShape(24.dp)).padding(20.dp),
        ) { content() }
    }
}

@Composable
private fun Label(text: String) {
    Text(text, style = V.type.subtitle, color = V.colors.ink, modifier = Modifier.padding(bottom = 10.dp))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PalettePicker(selected: PaletteId, onPick: (PaletteId) -> Unit) {
    val c = V.colors
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PaletteId.entries.forEach { id ->
            val p = Palettes.of(id, c.isDark)
            val on = id == selected
            Row(
                Modifier.clip(RoundedCornerShape(50))
                    .border(if (on) 2.dp else 1.dp, if (on) c.brand else c.hairline, RoundedCornerShape(50))
                    .selectable(on, role = Role.RadioButton) { onPick(id) }
                    .padding(start = 6.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Preview: canvas disc, a surface half and the palette's brand dot.
                Box(Modifier.size(28.dp).clip(CircleShape).background(p.canvas).border(1.dp, p.hairline, CircleShape)) {
                    Box(Modifier.align(Alignment.BottomEnd).size(28.dp, 14.dp).background(p.surfaceAlt))
                    Box(Modifier.align(Alignment.Center).size(12.dp).clip(CircleShape).background(p.brand))
                    if (p.fresh != p.brand) Box(Modifier.align(Alignment.TopEnd).padding(3.dp).size(7.dp).clip(CircleShape).background(p.fresh))
                }
                Spacer(Modifier.width(8.dp))
                Text(stringResource(paletteName(id)), style = V.type.button, color = c.ink, maxLines = 1, softWrap = false)
            }
        }
    }
}

fun paletteName(id: PaletteId): Int = when (id) {
    PaletteId.Cocoa -> R.string.palette_cocoa
    PaletteId.Ink -> R.string.palette_ink
    PaletteId.Oled -> R.string.palette_oled
    PaletteId.Forest -> R.string.palette_forest
    PaletteId.Graphite -> R.string.palette_graphite
}

/** Background-run helpers for Xiaomi-family phones (MIUI / HyperOS). */
object Background {
    fun isXiaomiFamily(): Boolean {
        val m = (Build.MANUFACTURER.orEmpty() + " " + Build.BRAND.orEmpty()).lowercase(java.util.Locale.ROOT)
        return listOf("xiaomi", "redmi", "poco").any { it in m }
    }

    fun isExempt(ctx: android.content.Context): Boolean =
        (ctx.getSystemService(android.content.Context.POWER_SERVICE) as? PowerManager)
            ?.isIgnoringBatteryOptimizations(ctx.packageName) == true

    /** Opens the most direct screen that exists: system exemption dialog → MIUI battery saver → list → app info. */
    fun open(ctx: android.content.Context, actions: com.firatnexus.vitrin.ui.AppActions) {
        val pkg = ctx.packageName
        val request = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, android.net.Uri.parse("package:$pkg"))
        val miui = Intent().setComponent(ComponentName("com.miui.powerkeeper", "com.miui.powerkeeper.ui.HiddenAppsConfigActivity"))
            .putExtra("package_name", pkg)
            .putExtra("package_label", ctx.getString(R.string.app_name))
        val list = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        actions.safeStart(request) {
            actions.safeStart(miui) {
                actions.safeStart(list) { actions.appDetails() }
            }
        }
    }
}

@Composable
private fun XiaomiBackground() {
    val ctx = LocalContext.current
    val c = V.colors
    val actions = LocalActions.current
    var exempt by remember { mutableStateOf(Background.isExempt(ctx)) }
    // Re-check when coming back from the system screen.
    val owner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(owner) {
        val obs = androidx.lifecycle.LifecycleEventObserver { _, e ->
            if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) exempt = Background.isExempt(ctx)
        }
        owner.lifecycle.addObserver(obs)
        onDispose { owner.lifecycle.removeObserver(obs) }
    }
    if (exempt) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(c.positive))
            Spacer(Modifier.width(10.dp))
            Text(stringResource(R.string.bg_ok), style = V.type.bodySmall, color = c.ink2)
        }
        return
    }
    Text(stringResource(R.string.bg_intro), style = V.type.bodySmall, color = c.ink2)
    Spacer(Modifier.height(12.dp))
    PillButton(stringResource(R.string.bg_allow), { Background.open(ctx, actions) }, Modifier.fillMaxWidth(), color = c.brand)
    var open by remember { mutableStateOf(false) }
    val rot by animateFloatAsState(if (open) 180f else 0f, motion(Motion.settle()), label = "r")
    Spacer(Modifier.height(8.dp))
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { open = !open }.padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(R.string.bg_how), style = V.type.body, color = c.ink, modifier = Modifier.weight(1f))
        Icon(Glyphs.Chevron, null, tint = c.ink3, modifier = Modifier.size(20.dp).rotate(rot))
    }
    AnimatedVisibility(open) {
        Column(Modifier.padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(R.string.bg_step1, R.string.bg_step2, R.string.bg_step3).forEach {
                Text(stringResource(it), style = V.type.bodySmall, color = c.ink2)
            }
        }
    }
}
