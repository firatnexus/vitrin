package com.firatnexus.vitrin.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.firatnexus.vitrin.R
import com.firatnexus.vitrin.data.AppEntry
import com.firatnexus.vitrin.data.ReleaseInfo
import com.firatnexus.vitrin.data.displayName
import com.firatnexus.vitrin.ui.LocalActions
import com.firatnexus.vitrin.ui.LocalContainer
import com.firatnexus.vitrin.ui.components.AppIcon
import com.firatnexus.vitrin.ui.components.ButtonGroup
import com.firatnexus.vitrin.ui.components.Glyphs
import com.firatnexus.vitrin.ui.components.Hairline
import com.firatnexus.vitrin.ui.components.Kicker
import com.firatnexus.vitrin.ui.components.MarkdownText
import com.firatnexus.vitrin.ui.components.Md
import com.firatnexus.vitrin.ui.components.PillButton
import com.firatnexus.vitrin.ui.components.StatusBarScrim
import com.firatnexus.vitrin.ui.components.Tag
import com.firatnexus.vitrin.ui.components.TagKind
import com.firatnexus.vitrin.ui.components.VersionBadge
import com.firatnexus.vitrin.ui.components.sharedIcon
import com.firatnexus.vitrin.ui.theme.Space
import com.firatnexus.vitrin.ui.theme.V
import com.firatnexus.vitrin.util.Format
import com.firatnexus.vitrin.util.Versions
import kotlinx.coroutines.launch
import java.text.NumberFormat

/** Avatar from avatars.githubusercontent.com (allowed by HostGuard), letter disc as fallback. */
@Composable
fun ProfileAvatar(url: String?, login: String?, size: Dp, modifier: Modifier = Modifier) {
    val c = V.colors
    Box(modifier.size(size).clip(CircleShape).background(c.surfaceAlt), contentAlignment = Alignment.Center) {
        Text(
            (login ?: "?").take(1).uppercase(java.util.Locale.ROOT),
            style = if (size > 60.dp) V.type.display else V.type.subtitle, color = c.ink2,
        )
        if (url != null) AsyncImage(model = url, contentDescription = login, modifier = Modifier.size(size).clip(CircleShape))
    }
}

private sealed interface Readme {
    data object Loading : Readme
    data object None : Readme
    data class Text(val md: String) : Readme
}

@Composable
fun ProfileScreen(
    onBack: () -> Unit,
    onOpenKey: (String) -> Unit,
    onChangeToken: () -> Unit,
    onSignedOut: () -> Unit,
) {
    val ctx = LocalContext.current
    val c = V.colors
    val container = LocalContainer.current
    val actions = LocalActions.current
    val scope = rememberCoroutineScope()
    val st by container.catalog.state.collectAsState()
    val installed by container.catalog.installed.collectAsState()
    val meta by container.catalog.meta.collectAsState()
    val cat = st.catalog
    val login = cat?.login
    val p = cat?.profile
    var confirmSignOut by remember { mutableStateOf(false) }

    // Profile README: <login>/<login>, one ETag-cached request; 404 hides the section.
    var readme by remember(login) { mutableStateOf<Readme>(Readme.Loading) }
    LaunchedEffect(login) {
        if (login == null) { readme = Readme.None; return@LaunchedEffect }
        readme = runCatching { container.catalog.profileReadme(login) }.getOrNull()
            ?.let { Md.textOnly(it) }?.takeIf { it.isNotBlank() }?.let { Readme.Text(it) } ?: Readme.None
    }

    val apps = cat?.apps.orEmpty()
    val installedCount = apps.count { installed[it.key] != null }
    val downloads = apps.sumOf { a -> a.releases.sumOf { it.downloads } }
    val recent: List<Pair<AppEntry, ReleaseInfo>> = remember(apps) {
        apps.flatMap { a -> a.releases.map { a to it } }
            .sortedByDescending { it.second.publishedAt ?: "" }
            .take(5)
    }

    Box(Modifier.fillMaxSize().background(c.canvas)) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars))
            Spacer(Modifier.height(64.dp))
            // ---- Header ------------------------------------------------------------------
            Column(Modifier.fillMaxWidth().padding(horizontal = Space.gutter), horizontalAlignment = Alignment.CenterHorizontally) {
                ProfileAvatar(cat?.avatarUrl, login, 112.dp, Modifier.sharedIcon("avatar"))
                Spacer(Modifier.height(18.dp))
                Text(
                    p?.name ?: login ?: stringResource(R.string.profile_title),
                    style = V.type.title, color = c.ink, textAlign = TextAlign.Center,
                )
                if (login != null) {
                    Spacer(Modifier.height(4.dp))
                    Text("@$login", style = V.type.mono, color = c.ink3)
                }
                p?.bio?.let {
                    Spacer(Modifier.height(12.dp))
                    Text(it, style = V.type.body, color = c.ink2, textAlign = TextAlign.Center)
                }
                val facts = listOfNotNull(p?.location, p?.company)
                if (facts.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Text(facts.joinToString("  ·  "), style = V.type.bodySmall, color = c.ink3, textAlign = TextAlign.Center)
                }
                p?.blog?.let { blog ->
                    val url = if (blog.startsWith("http")) blog else "https://$blog"
                    Spacer(Modifier.height(6.dp))
                    Text(
                        blog.removePrefix("https://").removePrefix("http://").trimEnd('/'),
                        style = V.type.bodySmall, color = c.brand, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { actions.browse(url) }.padding(4.dp),
                    )
                }
            }

            // ---- Stats -------------------------------------------------------------------
            Spacer(Modifier.height(Space.xl))
            Row(
                Modifier.padding(horizontal = Space.gutter).fillMaxWidth().clip(RoundedCornerShape(24.dp))
                    .background(c.surface).border(c.stroke, c.cardStroke, RoundedCornerShape(24.dp))
                    .padding(vertical = 18.dp),
            ) {
                val nf = remember { NumberFormat.getIntegerInstance(Format.locale(ctx)) }
                Stat(nf.format(apps.size), stringResource(R.string.profile_apps), Modifier.weight(1f))
                Stat(nf.format(installedCount), stringResource(R.string.profile_installed), Modifier.weight(1f))
                Stat(nf.format(downloads), stringResource(R.string.profile_downloads), Modifier.weight(1f))
            }
            Text(
                stringResource(R.string.profile_downloads_hint), style = V.type.bodySmall, color = c.ink3,
                modifier = Modifier.padding(horizontal = Space.gutter).padding(top = 8.dp),
            )

            // ---- Recent releases -----------------------------------------------------------
            if (recent.isNotEmpty()) {
                Spacer(Modifier.height(Space.xxl))
                Kicker(stringResource(R.string.profile_recent), Modifier.padding(horizontal = Space.gutter))
                Spacer(Modifier.height(10.dp))
                Column(
                    Modifier.padding(horizontal = Space.gutter).fillMaxWidth().clip(RoundedCornerShape(24.dp))
                        .background(c.surface).border(c.stroke, c.cardStroke, RoundedCornerShape(24.dp)),
                ) {
                    recent.forEachIndexed { i, (app, r) ->
                        Row(
                            Modifier.fillMaxWidth().clickable { onOpenKey(app.key) }.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AppIcon(app, meta[app.key], 40.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    displayName(app, meta[app.key], installed[app.key]),
                                    style = V.type.subtitle, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.height(4.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    VersionBadge(Versions.display(r.tag))
                                    if (r.isPre) {
                                        Spacer(Modifier.width(6.dp))
                                        Tag(stringResource(R.string.tag_prerelease), TagKind.Pre)
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        Format.relative(ctx, r.publishedInstant), style = V.type.bodySmall, color = c.ink3,
                                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            Icon(Glyphs.Chevron, null, tint = c.ink3, modifier = Modifier.size(18.dp).rotate(-90f))
                        }
                        if (i < recent.lastIndex) Hairline(Modifier.padding(start = 68.dp))
                    }
                }
            }

            // ---- Profile README (text + links only, starts collapsed) -----------------------
            val rm = readme
            if (rm is Readme.Text) {
                Spacer(Modifier.height(Space.xxl))
                Kicker(stringResource(R.string.profile_readme), Modifier.padding(horizontal = Space.gutter))
                Spacer(Modifier.height(10.dp))
                Box(
                    Modifier.padding(horizontal = Space.gutter).fillMaxWidth().clip(RoundedCornerShape(24.dp))
                        .background(c.surface).border(c.stroke, c.cardStroke, RoundedCornerShape(24.dp)).padding(20.dp),
                ) {
                    MarkdownText(rm.md, collapsedLines = 6, fade = c.surface)
                }
            }

            // ---- Account -------------------------------------------------------------------
            Spacer(Modifier.height(Space.xxl))
            Column(
                Modifier.padding(horizontal = Space.gutter).fillMaxWidth().clip(RoundedCornerShape(24.dp))
                    .background(c.surface).border(c.stroke, c.cardStroke, RoundedCornerShape(24.dp)).padding(20.dp),
            ) {
                Text(stringResource(R.string.account_privacy), style = V.type.bodySmall, color = c.ink3)
                Spacer(Modifier.height(14.dp))
                ButtonGroup {
                    PillButton(stringResource(R.string.profile_open_github), {
                        actions.browse(p?.htmlUrl ?: "https://github.com/${login.orEmpty()}")
                    }, color = c.brand)
                    PillButton(stringResource(R.string.action_change_token), onChangeToken, filled = false)
                    PillButton(stringResource(R.string.profile_sign_out), { confirmSignOut = true }, filled = false)
                }
            }
            Spacer(Modifier.height(40.dp))
            Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
        }

        StatusBarScrim(Modifier.align(Alignment.TopCenter), tail = 64.dp)
        Box(
            Modifier.windowInsetsPadding(WindowInsets.statusBars).padding(start = 12.dp, top = 8.dp).size(40.dp)
                .clip(CircleShape).background(c.surfaceAlt).clickable(onClick = onBack),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Glyphs.Back, stringResource(R.string.action_back), tint = c.ink, modifier = Modifier.size(22.dp))
        }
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
                }) { Text(stringResource(R.string.profile_sign_out), color = c.danger, style = V.type.button) }
            },
            dismissButton = {
                TextButton(onClick = { confirmSignOut = false }) { Text(stringResource(R.string.action_dismiss), color = c.ink, style = V.type.button) }
            },
        )
    }
}

@Composable
private fun Stat(value: String, label: String, modifier: Modifier) {
    val c = V.colors
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = V.type.title, color = c.ink, maxLines = 1)
        Spacer(Modifier.height(2.dp))
        Text(label, style = V.type.bodySmall, color = c.ink3, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
