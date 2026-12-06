package com.firatnexus.vitrin.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.firatnexus.vitrin.R
import com.firatnexus.vitrin.data.AppEntry
import com.firatnexus.vitrin.data.AppStatus
import com.firatnexus.vitrin.ui.LocalContainer
import com.firatnexus.vitrin.ui.components.EmptyState
import com.firatnexus.vitrin.ui.components.Illustration
import com.firatnexus.vitrin.ui.components.Kicker
import com.firatnexus.vitrin.ui.components.MarkdownText
import com.firatnexus.vitrin.ui.components.PillButton
import com.firatnexus.vitrin.ui.components.enterStagger
import com.firatnexus.vitrin.ui.theme.Space
import com.firatnexus.vitrin.ui.theme.V
import com.firatnexus.vitrin.util.Format
import com.firatnexus.vitrin.util.Versions
import com.firatnexus.vitrin.work.Notifications
import java.time.Instant

@Composable
fun ScreenTitle(title: String, kicker: String?) {
    Column(Modifier.fillMaxWidth().padding(start = Space.gutter, end = Space.gutter, top = 20.dp, bottom = 12.dp)) {
        if (kicker != null) {
            Kicker(kicker)
            Spacer(Modifier.height(6.dp))
        }
        Text(title, style = V.type.display, color = V.colors.ink)
    }
}

@Composable
fun UpdatesScreen(onOpen: (AppEntry, String) -> Unit, onFixToken: () -> Unit) {
    val ctx = LocalContext.current
    val container = LocalContainer.current
    val st by container.catalog.state.collectAsState()
    val installed by container.catalog.installed.collectAsState()
    val meta by container.catalog.meta.collectAsState()
    val includePre by container.catalog.includePreFlow.collectAsState()
    val settings by container.settings.settings.collectAsState(initial = null)
    val apps = st.catalog?.apps.orEmpty()
    val updates = remember(apps, installed, meta, includePre) {
        apps.filter { container.catalog.status(it, installed, meta) == AppStatus.UpdateAvailable }
    }
    val played = remember { mutableSetOf<Any>() }
    var canNotify by remember { mutableStateOf(Notifications.canPost(ctx)) }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        canNotify = Notifications.canPost(ctx)
    }
    val actions = com.firatnexus.vitrin.ui.LocalActions.current
    val lastCheck = maxOf(settings?.lastCheck ?: 0L, st.catalog?.fetchedAt ?: 0L)

    PullToRefreshBox(isRefreshing = st.loading, onRefresh = { container.catalog.refreshAsync() }, modifier = Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp)) {
            item("top") { Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars)) }
            item("title") {
                ScreenTitle(
                    stringResource(R.string.tab_updates),
                    if (lastCheck > 0) stringResource(R.string.kicker_last_check, Format.relative(ctx, Instant.ofEpochMilli(lastCheck))) else null,
                )
            }
            if (st.error != null && st.catalog != null) item("banner") { StatusBanner(st, onFixToken) }
            if (!canNotify) {
                item("notif") {
                    Column(
                        Modifier.padding(horizontal = Space.gutter).padding(bottom = 16.dp).fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp)).background(V.colors.surfaceAlt).padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(stringResource(R.string.notif_card_title), style = V.type.subtitle, color = V.colors.ink)
                        Text(stringResource(R.string.notif_card_body), style = V.type.bodySmall, color = V.colors.ink2)
                        PillButton(stringResource(R.string.action_allow_notifications), {
                            if (Build.VERSION.SDK_INT >= 33) permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            else actions.appDetails()
                        })
                    }
                }
            }
            if (updates.isEmpty()) {
                item("empty") {
                    EmptyState(
                        if (st.catalog == null && st.error != null) Illustration.Offline else Illustration.Done,
                        stringResource(R.string.updates_empty_title),
                        stringResource(R.string.updates_empty_body),
                    )
                }
            } else {
                itemsIndexed(updates, key = { _, a -> a.key }) { i, a ->
                    Column(Modifier.enterStagger("u-" + a.key, i, played)) {
                        val inst = installed[a.key]
                        AppRow(
                            a, "updates", onOpen,
                            secondLine = stringResource(
                                R.string.update_from_to, inst?.versionName?.let(Versions::display) ?: "?", Versions.display(a.latest.tag),
                            ),
                            showDivider = false,
                        )
                        a.latest.body?.takeIf { it.isNotBlank() }?.let { body ->
                            MarkdownText(
                                body, maxBlocks = 6, collapsedLines = 4,
                                modifier = Modifier.padding(start = Space.gutter + 70.dp, end = Space.gutter, bottom = 18.dp),
                            )
                        }
                        if (i < updates.lastIndex) com.firatnexus.vitrin.ui.components.Hairline(Modifier.padding(horizontal = Space.gutter))
                    }
                }
            }
        }
    }
}

@Composable
fun InstalledScreen(onOpen: (AppEntry, String) -> Unit) {
    val container = LocalContainer.current
    val st by container.catalog.state.collectAsState()
    val installed by container.catalog.installed.collectAsState()
    val apps = st.catalog?.apps.orEmpty()
    val meta by container.catalog.meta.collectAsState()
    val list = remember(apps, installed, meta) {
        val collator = java.text.Collator.getInstance().apply { strength = java.text.Collator.PRIMARY }
        apps.filter { installed.containsKey(it.key) }
            .sortedWith(compareBy(collator) { com.firatnexus.vitrin.data.displayName(it, meta[it.key], installed[it.key]) })
    }
    val played = remember { mutableSetOf<Any>() }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp)) {
        item("top") { Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars)) }
        item("title") { ScreenTitle(stringResource(R.string.tab_installed), stringResource(R.string.kicker_count, list.size)) }
        if (list.isEmpty()) {
            item("empty") {
                EmptyState(Illustration.Empty, stringResource(R.string.installed_empty_title), stringResource(R.string.installed_empty_body))
            }
        } else {
            itemsIndexed(list, key = { _, a -> a.key }) { i, a ->
                val inst = installed[a.key]
                val line = buildString {
                    append(stringResource(R.string.installed_version, inst?.versionName ?: "?"))
                }
                AppRow(a, "installed", onOpen, Modifier.enterStagger("i-" + a.key, i, played), secondLine = line, showDivider = i < list.lastIndex)
            }
        }
    }
}
