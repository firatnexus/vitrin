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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.firatnexus.vitrin.CheckResult
import com.firatnexus.vitrin.ui.ghErrorText
import com.firatnexus.vitrin.util.Format
import java.time.Instant

@Composable
fun SettingsScreen(onSignedOut: () -> Unit, onOpenApp: (String) -> Unit) {
    val ctx = LocalContext.current
    val c = V.colors
    val container = LocalContainer.current
    val actions = LocalActions.current
    val scope = rememberCoroutineScope()
    val settings by container.settings.settings.collectAsState(initial = null)
    val st by container.catalog.state.collectAsState()
    val installed by container.catalog.installed.collectAsState()
    val meta by container.catalog.meta.collectAsState()
    var confirmSignOut by remember { mutableStateOf(false) }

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
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.set_include_pre), style = V.type.body, color = c.ink)
                    Text(stringResource(R.string.set_include_pre_hint), style = V.type.bodySmall, color = c.ink3)
                }
                Spacer(Modifier.width(12.dp))
                Switch(
                    checked = settings?.includePre == true,
                    onCheckedChange = { v -> scope.launch { container.settings.setIncludePre(v) } },
                    colors = SwitchDefaults.colors(checkedTrackColor = c.brand, checkedThumbColor = c.onBrand),
                )
            }
        }

        // ---- MIUI / HyperOS guide ---------------------------------------------------------
        Group(stringResource(R.string.set_miui)) {
            var open by remember { mutableStateOf(false) }
            val rot by animateFloatAsState(if (open) 180f else 0f, motion(Motion.settle()), label = "r")
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { open = !open }.padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.miui_intro), style = V.type.body, color = c.ink, modifier = Modifier.weight(1f))
                Icon(Glyphs.Chevron, null, tint = c.ink3, modifier = Modifier.size(20.dp).rotate(rot))
            }
            AnimatedVisibility(open) {
                Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    listOf(R.string.miui_step1, R.string.miui_step2, R.string.miui_step3, R.string.miui_step4).forEachIndexed { i, s ->
                        Row {
                            Text("0${i + 1}", style = V.type.label, color = c.brand, modifier = Modifier.width(30.dp).padding(top = 3.dp))
                            Text(stringResource(s), style = V.type.bodySmall, color = c.ink2)
                        }
                    }
                    Text(stringResource(R.string.miui_note), style = V.type.bodySmall, color = c.ink3)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PillButton(stringResource(R.string.action_app_settings), { actions.appDetails() }, filled = false)
                        PillButton(stringResource(R.string.action_autostart), {
                            val i = Intent().setComponent(
                                ComponentName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"),
                            )
                            actions.safeStart(i) { actions.appDetails() }
                        }, filled = false)
                    }
                    PillButton(stringResource(R.string.action_battery), {
                        actions.safeStart(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) { actions.appDetails() }
                    }, filled = false)
                }
            }
        }

        // ---- Account --------------------------------------------------------------------
        Group(stringResource(R.string.set_account)) {
            Text(
                st.catalog?.login?.let { stringResource(R.string.account_signed_in, it) } ?: stringResource(R.string.account_token_saved),
                style = V.type.body, color = c.ink,
            )
            Text(stringResource(R.string.account_privacy), style = V.type.bodySmall, color = c.ink3, modifier = Modifier.padding(top = 6.dp))
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PillButton(stringResource(R.string.action_change_token), { confirmSignOut = true }, filled = false)
                PillButton(stringResource(R.string.action_install_permission), {
                    actions.safeStart(
                        Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, android.net.Uri.parse("package:${ctx.packageName}")),
                    ) { actions.appDetails() }
                }, filled = false)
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

    if (confirmSignOut) {
        AlertDialog(
            onDismissRequest = { confirmSignOut = false },
            containerColor = c.surface,
            title = { Text(stringResource(R.string.signout_title), style = V.type.titleSmall, color = c.ink) },
            text = { Text(stringResource(R.string.signout_body), style = V.type.body, color = c.ink2) },
            confirmButton = {
                TextButton(onClick = {
                    confirmSignOut = false
                    scope.launch {
                        container.tokens.clear()
                        container.catalog.signOut()
                        onSignedOut()
                    }
                }) { Text(stringResource(R.string.action_continue), color = c.brand, style = V.type.button) }
            },
            dismissButton = {
                TextButton(onClick = { confirmSignOut = false }) { Text(stringResource(R.string.action_dismiss), color = c.ink, style = V.type.button) }
            },
        )
    }
}

@Composable
private fun CheckNowButton(checking: Boolean, onClick: () -> Unit) {
    val c = V.colors
    Row(
        Modifier.clip(RoundedCornerShape(50)).border(1.dp, c.hairline, RoundedCornerShape(50))
            .clickable(enabled = !checking, onClick = onClick).padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (checking) {
            CircularProgressIndicator(Modifier.size(16.dp), color = c.brand, strokeWidth = 2.dp, trackColor = c.hairline)
            Spacer(Modifier.width(10.dp))
        }
        Text(
            stringResource(if (checking) R.string.check_running else R.string.action_check_now),
            style = V.type.button, color = c.ink,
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
            Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(V.colors.surface).padding(20.dp),
        ) { content() }
    }
}

@Composable
private fun Label(text: String) {
    Text(text, style = V.type.subtitle, color = V.colors.ink, modifier = Modifier.padding(bottom = 10.dp))
}
