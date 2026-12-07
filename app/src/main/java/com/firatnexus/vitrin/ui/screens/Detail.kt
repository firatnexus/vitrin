package com.firatnexus.vitrin.ui.screens

import android.app.Activity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.sp
import com.firatnexus.vitrin.ui.theme.readableOn
import com.firatnexus.vitrin.ui.reasonText
import com.firatnexus.vitrin.ui.verdictFor
import com.firatnexus.vitrin.ui.nameFor
import coil.request.ImageRequest
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.view.WindowCompat
import coil.compose.AsyncImage
import com.firatnexus.vitrin.R
import com.firatnexus.vitrin.data.AppEntry
import com.firatnexus.vitrin.data.ReleaseInfo
import com.firatnexus.vitrin.install.FailReason
import com.firatnexus.vitrin.install.TaskState
import com.firatnexus.vitrin.ui.LocalActions
import com.firatnexus.vitrin.ui.LocalContainer
import com.firatnexus.vitrin.ui.components.ActionButton
import com.firatnexus.vitrin.ui.components.AppIcon
import com.firatnexus.vitrin.ui.components.ArchIllustration
import com.firatnexus.vitrin.ui.components.ButtonSize
import com.firatnexus.vitrin.ui.components.Glyphs
import com.firatnexus.vitrin.ui.components.Hairline
import com.firatnexus.vitrin.ui.components.Illustration
import com.firatnexus.vitrin.ui.components.Kicker
import com.firatnexus.vitrin.ui.components.MarkdownText
import com.firatnexus.vitrin.ui.components.SectionHeader
import com.firatnexus.vitrin.ui.components.Skeleton
import com.firatnexus.vitrin.ui.components.Tag
import com.firatnexus.vitrin.ui.components.TagKind
import com.firatnexus.vitrin.ui.components.accentFor
import com.firatnexus.vitrin.ui.components.buttonModel
import com.firatnexus.vitrin.ui.components.darken
import com.firatnexus.vitrin.ui.components.onAccent
import com.firatnexus.vitrin.ui.components.sharedIcon
import com.firatnexus.vitrin.ui.components.sharedTitle
import com.firatnexus.vitrin.ui.failText
import com.firatnexus.vitrin.ui.installedFor
import com.firatnexus.vitrin.ui.metaFor
import com.firatnexus.vitrin.ui.statusFor
import com.firatnexus.vitrin.ui.taskFor
import com.firatnexus.vitrin.ui.theme.LocalReduceMotion
import com.firatnexus.vitrin.ui.theme.Motion
import com.firatnexus.vitrin.ui.theme.Radius
import com.firatnexus.vitrin.ui.theme.Space
import com.firatnexus.vitrin.ui.theme.V
import com.firatnexus.vitrin.ui.theme.motion
import com.firatnexus.vitrin.util.Format
import com.firatnexus.vitrin.util.Versions

private sealed class Shots {
    data object Loading : Shots()
    data class Loaded(val files: List<java.io.File>) : Shots()
}

@Composable
fun DetailScreen(appKey: String, origin: String, onBack: () -> Unit) {
    val container = LocalContainer.current
    val st by container.catalog.state.collectAsState()
    val app = remember(st.catalog, appKey) { st.catalog?.apps?.firstOrNull { it.key == appKey } }
    if (app == null) {
        Box(Modifier.fillMaxSize().background(V.colors.canvas), contentAlignment = Alignment.Center) {
            com.firatnexus.vitrin.ui.components.EmptyState(Illustration.Error, stringResource(R.string.detail_missing), null) {
                com.firatnexus.vitrin.ui.components.PillButton(stringResource(R.string.action_back), onBack)
            }
        }
        return
    }
    DetailContent(app, origin, onBack)
}

@Composable
private fun DetailContent(app: AppEntry, origin: String, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val c = V.colors
    val container = LocalContainer.current
    val actions = LocalActions.current
    val meta = metaFor(app.key)
    val status = statusFor(app)
    val task = taskFor(app.key)
    val installed = installedFor(app.key)
    val accent = accentFor(app, meta)
    val fgOnAccent = onAccent(accent)
    val name = nameFor(app)
    val verdict = verdictFor(app)
    val key = "$origin-${app.key}"
    val listState = rememberLazyListState()
    val density = LocalDensity.current
    val headerH = 430.dp
    val headerPx = with(density) { headerH.toPx() }
    val barPx = with(density) { 120.dp.toPx() }

    val collapse by remember {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) 1f
            else (listState.firstVisibleItemScrollOffset / (headerPx - barPx)).coerceIn(0f, 1f)
        }
    }

    // Status bar icons follow whatever is behind them (accent header or canvas).
    val view = LocalView.current
    val lightIcons = if (collapse < 0.7f) fgOnAccent.toArgb() != com.firatnexus.vitrin.ui.theme.Contrast.DARK_ON else c.isDark
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !lightIcons
    }

    var shots by remember(app.key) { mutableStateOf<Shots>(Shots.Loading) }
    LaunchedEffect(app.key) { shots = Shots.Loaded(container.catalog.screenshots(app)) }
    var viewer by remember { mutableStateOf<Int?>(null) }

    Box(Modifier.fillMaxSize().background(c.canvas)) {
        LazyColumn(state = listState, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 40.dp)) {
            item("header") {
                Box(
                    Modifier.fillMaxWidth().height(headerH).background(
                        Brush.verticalGradient(0f to accent, 0.62f to accent.darken(0.12f), 1f to c.canvas),
                    ),
                ) {
                    Canvas(
                        Modifier.fillMaxSize().graphicsLayer {
                            translationY = if (listState.firstVisibleItemIndex == 0) listState.firstVisibleItemScrollOffset * 0.45f else 0f
                        },
                    ) {
                        val w = size.width
                        val h = size.height
                        val l = w * 0.16f
                        val r = w * 0.84f
                        val arch = Path().apply {
                            moveTo(l, h * 0.98f); lineTo(l, h * 0.44f)
                            cubicTo(l, h * 0.05f, r, h * 0.05f, r, h * 0.44f); lineTo(r, h * 0.98f)
                        }
                        drawPath(arch, fgOnAccent.copy(alpha = 0.16f), style = Stroke(1.5.dp.toPx()))
                    }
                    Column(
                        Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars).padding(top = 58.dp)
                            .graphicsLayer {
                                val f = if (listState.firstVisibleItemIndex == 0) (listState.firstVisibleItemScrollOffset / (headerPx - barPx)).coerceIn(0f, 1f) else 1f
                                val s = 1f - 0.18f * f
                                scaleX = s; scaleY = s
                                alpha = (1f - f * 1.25f).coerceIn(0f, 1f)
                                translationY = (if (listState.firstVisibleItemIndex == 0) listState.firstVisibleItemScrollOffset else 0) * 0.3f
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        AppIcon(app, meta, 120.dp, Modifier.sharedIcon(key))
                        Spacer(Modifier.height(20.dp))
                        Text(
                            name, style = V.type.display, color = fgOnAccent, textAlign = TextAlign.Center,
                            maxLines = 2, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = Space.gutter).sharedTitle(key),
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(app.repo.fullName, style = V.type.mono, color = fgOnAccent.copy(alpha = 0.75f))
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (app.repo.isPrivate) Tag(stringResource(R.string.tag_private), TagKind.Private, onDark = true)
                            if (app.latest.isPre) Tag(stringResource(R.string.tag_prerelease), TagKind.Pre, onDark = true)
                        }
                    }
                }
            }
            item("action") {
                Column(Modifier.padding(horizontal = Space.gutter)) {
                    app.repo.description?.takeIf { it.isNotBlank() }?.let {
                        Text(it, style = V.type.body.copy(fontSize = V.type.body.fontSize * 1.08f), color = c.ink2)
                        Spacer(Modifier.height(20.dp))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ActionButton(
                            buttonModel(status, task), accent, { actions.primary(app) },
                            size = ButtonSize.Large, celebrate = task == TaskState.Success,
                        )
                        Spacer(Modifier.width(16.dp))
                        Column(Modifier.weight(1f)) {
                            val line1 = when (task) {
                                is TaskState.Downloading -> stringResource(
                                    R.string.progress_bytes, Format.size(ctx, task.bytes), Format.size(ctx, task.total),
                                )
                                TaskState.Verifying -> stringResource(R.string.state_verifying)
                                TaskState.Installing -> stringResource(R.string.state_installing)
                                is TaskState.Ready -> stringResource(R.string.state_ready)
                                TaskState.Success -> stringResource(R.string.state_success)
                                else -> if (installed != null) stringResource(R.string.installed_version, installed.versionName ?: "?")
                                else stringResource(R.string.not_installed)
                            }
                            Text(line1, style = V.type.subtitle, color = c.ink)
                            val line2 = when (task) {
                                is TaskState.Ready -> when (task.verified) {
                                    true -> stringResource(R.string.digest_ok)
                                    else -> stringResource(R.string.digest_none_after)
                                }
                                is TaskState.Downloading -> stringResource(R.string.tap_to_cancel)
                                else -> if (app.latest.apk.digest != null) stringResource(R.string.digest_available)
                                else stringResource(R.string.digest_missing)
                            }
                            Text(line2, style = V.type.bodySmall, color = c.ink3)
                        }
                    }
                    val failed = task as? TaskState.Failed
                    AnimatedVisibility(failed != null && failed.reason !is FailReason.SignatureMismatch) {
                        if (failed != null) {
                            Text(
                                failText(ctx, failed.reason), style = V.type.bodySmall, color = c.danger,
                                modifier = Modifier.padding(top = 14.dp),
                            )
                        }
                    }
                    // Why the button says what it says (item 1), and tag ≠ app version.
                    val why = if (installed != null && task == null) reasonText(verdict.reason) else null
                    if (why != null) {
                        Text(why, style = V.type.bodySmall, color = c.ink3, modifier = Modifier.padding(top = 12.dp))
                    }
                    val apkName = meta?.versionName
                    if (meta != null && meta.assetId == app.latest.apk.id && apkName != null && Versions.differs(app.latest.tag, apkName)) {
                        Text(
                            stringResource(R.string.tag_vs_app, Versions.display(app.latest.tag), apkName, meta.versionCode),
                            style = V.type.mono.copy(fontSize = V.type.mono.fontSize * 0.95f), color = c.ink2,
                            modifier = Modifier.padding(top = 8.dp)
                                .clip(RoundedCornerShape(8.dp)).background(c.surfaceAlt).padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }
            item("facts") {
                Spacer(Modifier.height(28.dp))
                Hairline(Modifier.padding(horizontal = Space.gutter))
                Row(Modifier.padding(horizontal = Space.gutter).padding(vertical = 16.dp)) {
                    Fact(stringResource(R.string.fact_version), Versions.display(app.latest.tag), Modifier.weight(1f), mono = true)
                    Fact(stringResource(R.string.fact_size), Format.size(ctx, app.latest.apk.size), Modifier.weight(1f))
                    Fact(stringResource(R.string.fact_date), Format.date(ctx, app.latest.publishedInstant), Modifier.weight(1.2f))
                }
                Hairline(Modifier.padding(horizontal = Space.gutter))
            }
            // Hidden completely when the repository has no usable portrait phone screenshots.
            val shotsNow = shots
            if (shotsNow !is Shots.Loaded || shotsNow.files.isNotEmpty()) item("shots") {
                Spacer(Modifier.height(Space.section))
                SectionHeader(stringResource(R.string.section_screens), stringResource(R.string.kicker_from_repo))
                Spacer(Modifier.height(Space.l))
                Gallery(shotsNow, onOpen = { viewer = it })
            }
            item("notes") {
                Spacer(Modifier.height(Space.section))
                SectionHeader(
                    stringResource(R.string.section_whats_new),
                    Versions.display(app.latest.tag) + " · " + Format.relative(ctx, app.latest.publishedInstant),
                )
                Spacer(Modifier.height(Space.l))
                val body = app.latest.body
                if (body.isNullOrBlank()) {
                    Text(stringResource(R.string.no_notes), style = V.type.body, color = c.ink3, modifier = Modifier.padding(horizontal = Space.gutter))
                } else {
                    MarkdownText(body, Modifier.padding(horizontal = Space.gutter), link = accent.readableOn(c.canvas), collapsedLines = 8)
                }
            }
            val older = app.releases.filter { it.id != app.latest.id }
            if (older.isNotEmpty()) {
                item("older-h") {
                    Spacer(Modifier.height(Space.section))
                    SectionHeader(stringResource(R.string.section_older), stringResource(R.string.kicker_count, older.size))
                    Spacer(Modifier.height(8.dp))
                }
                itemsIndexed(older, key = { _, r -> r.id }) { i, r -> OlderRow(r, i < older.lastIndex) }
            }
            item("links") {
                Spacer(Modifier.height(Space.section))
                Row(Modifier.padding(horizontal = Space.gutter), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LinkChip(stringResource(R.string.link_repo)) { actions.browse(app.repo.htmlUrl) }
                    LinkChip(stringResource(R.string.link_release)) { actions.browse(app.latest.htmlUrl) }
                }
                Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
            }
        }

        // Collapsing top bar.
        Box(
            Modifier.fillMaxWidth()
                .graphicsLayer { }
                .background(c.canvas.copy(alpha = collapse))
                .windowInsetsPadding(WindowInsets.statusBars)
                .height(56.dp),
        ) {
            Box(
                Modifier.padding(start = 12.dp).align(Alignment.CenterStart).size(40.dp).clip(CircleShape)
                    .background(if (collapse > 0.6f) c.surfaceAlt else Color.Black.copy(alpha = 0.16f))
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Glyphs.Back, stringResource(R.string.action_back),
                    tint = if (collapse > 0.6f) c.ink else Color(0xFFFFF8EE), modifier = Modifier.size(22.dp),
                )
            }
            Text(
                name, style = V.type.titleSmall, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.align(Alignment.Center).padding(horizontal = 64.dp)
                    .graphicsLayer { alpha = ((collapse - 0.75f) / 0.25f).coerceIn(0f, 1f) },
            )
        }
        // Soft tail under the collapsed bar (the bar itself covers the status bar once opaque).
        if (collapse > 0f) Box(
            Modifier.windowInsetsPadding(WindowInsets.statusBars).padding(top = 56.dp).fillMaxWidth().height(16.dp)
                .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(c.canvas.copy(alpha = 0.7f * collapse), Color.Transparent))),
        )
        if (collapse >= 1f) Hairline(Modifier.windowInsetsPadding(WindowInsets.statusBars).padding(top = 56.dp))
    }

    val sl = shots
    val v = viewer
    if (v != null && sl is Shots.Loaded) ShotViewer(sl.files, v) { viewer = null }
}

@Composable
private fun Fact(label: String, value: String, modifier: Modifier, mono: Boolean = false) {
    Column(modifier) {
        Kicker(label)
        Spacer(Modifier.height(6.dp))
        Text(value, style = if (mono) V.type.subtitle.copy(fontFamily = com.firatnexus.vitrin.ui.theme.MonoFamily, fontSize = V.type.subtitle.fontSize * 0.94f, letterSpacing = 0.sp) else V.type.subtitle, color = V.colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun Gallery(shots: Shots, onOpen: (Int) -> Unit) {
    val c = V.colors
    when (shots) {
        Shots.Loading -> Row(Modifier.padding(horizontal = Space.gutter), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            repeat(3) { Skeleton(176.dp, 360.dp, RoundedCornerShape(Radius.shot)) }
        }
        is Shots.Loaded -> {
            val files = shots.files
            val rowState = rememberLazyListState()
            val ctx = LocalContext.current
            val px = with(LocalDensity.current) { 176.dp.roundToPx() to 360.dp.roundToPx() }
            LazyRow(
                state = rowState,
                flingBehavior = rememberSnapFlingBehavior(lazyListState = rowState),
                contentPadding = PaddingValues(horizontal = Space.gutter),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                itemsIndexed(files, key = { _, f -> f.path }) { i, f ->
                    // Decode at thumbnail size, not the stored (≤1600 px) size.
                    val req = remember(f, px) { ImageRequest.Builder(ctx).data(f).size(px.first, px.second).build() }
                    AsyncImage(
                        model = req, contentDescription = null, contentScale = ContentScale.Crop,
                        modifier = Modifier.size(176.dp, 360.dp).clip(RoundedCornerShape(Radius.shot))
                            .background(c.surfaceAlt).clickable { onOpen(i) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ShotViewer(urls: List<java.io.File>, start: Int, onClose: () -> Unit) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val pager = rememberPagerState(initialPage = start.coerceIn(0, (urls.size - 1).coerceAtLeast(0))) { urls.size }
        Box(Modifier.fillMaxSize().background(Color(0xF0100E0B)).clickable(onClick = onClose)) {
            HorizontalPager(pager, Modifier.fillMaxSize(), pageSpacing = 16.dp) { p ->
                AsyncImage(
                    model = urls[p], contentDescription = null, contentScale = ContentScale.Fit,
                    // Full stored size only in the viewer.
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                )
            }
            Text(
                "${pager.currentPage + 1} / ${urls.size}", style = V.type.label, color = Color(0xFFF3EDE2),
                modifier = Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.navigationBars).padding(20.dp),
            )
        }
    }
}

@Composable
private fun OlderRow(r: ReleaseInfo, divider: Boolean) {
    val ctx = LocalContext.current
    val c = V.colors
    var open by remember { mutableStateOf(false) }
    val reduce = LocalReduceMotion.current
    val rot by animateFloatAsState(if (open) 180f else 0f, motion(Motion.settle()), label = "rot")
    Column {
        Row(
            Modifier.fillMaxWidth().clickable { open = !open }.padding(horizontal = Space.gutter, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(Versions.display(r.tag), style = V.type.subtitle, color = c.ink)
                    if (r.isPre) Tag(stringResource(R.string.tag_prerelease), TagKind.Pre)
                }
                Text(
                    Format.date(ctx, r.publishedInstant) + "  ·  " + Format.size(ctx, r.apk.size) + "  ·  " + r.apk.name,
                    style = V.type.mono.copy(fontSize = V.type.mono.fontSize * 0.9f), color = c.ink3, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(Glyphs.Chevron, null, tint = c.ink3, modifier = Modifier.size(20.dp).rotate(rot))
        }
        AnimatedVisibility(
            open,
            enter = if (reduce) fadeIn() else expandVertically(motion(Motion.settle())) + fadeIn(),
            exit = if (reduce) fadeOut() else shrinkVertically(motion(Motion.settle())) + fadeOut(),
        ) {
            val b = r.body
            if (b.isNullOrBlank()) Text(stringResource(R.string.no_notes), style = V.type.bodySmall, color = c.ink3, modifier = Modifier.padding(horizontal = Space.gutter).padding(bottom = 14.dp))
            else MarkdownText(b, Modifier.padding(horizontal = Space.gutter).padding(bottom = 16.dp))
        }
        if (divider) Hairline(Modifier.padding(horizontal = Space.gutter))
    }
}

@Composable
private fun LinkChip(text: String, onClick: () -> Unit) {
    val c = V.colors
    Row(
        Modifier.clip(RoundedCornerShape(50)).border(1.dp, c.hairline, RoundedCornerShape(50)).clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, style = V.type.button.copy(fontSize = V.type.button.fontSize * 0.93f), color = c.ink)
        Spacer(Modifier.width(6.dp))
        Icon(Glyphs.External, null, tint = c.ink2, modifier = Modifier.size(16.dp))
    }
}
