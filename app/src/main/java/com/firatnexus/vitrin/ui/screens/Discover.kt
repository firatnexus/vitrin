package com.firatnexus.vitrin.ui.screens

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.toArgb
import com.firatnexus.vitrin.ui.nameFor
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.firatnexus.vitrin.R
import com.firatnexus.vitrin.data.AppEntry
import com.firatnexus.vitrin.data.CatalogState
import com.firatnexus.vitrin.install.TaskState
import com.firatnexus.vitrin.net.GhError
import com.firatnexus.vitrin.ui.LocalActions
import com.firatnexus.vitrin.ui.LocalContainer
import com.firatnexus.vitrin.ui.components.ActionButton
import com.firatnexus.vitrin.ui.components.AppIcon
import com.firatnexus.vitrin.ui.components.EmptyState
import com.firatnexus.vitrin.ui.components.Illustration
import com.firatnexus.vitrin.ui.components.Kicker
import com.firatnexus.vitrin.ui.components.PillButton
import com.firatnexus.vitrin.ui.components.SectionHeader
import com.firatnexus.vitrin.ui.components.Skeleton
import com.firatnexus.vitrin.ui.components.Tag
import com.firatnexus.vitrin.ui.components.TagKind
import com.firatnexus.vitrin.ui.components.VersionBadge
import com.firatnexus.vitrin.ui.components.accentFor
import com.firatnexus.vitrin.ui.components.buttonModel
import com.firatnexus.vitrin.ui.components.darken
import com.firatnexus.vitrin.ui.components.enterStagger
import com.firatnexus.vitrin.ui.components.lighten
import com.firatnexus.vitrin.ui.components.onAccent
import com.firatnexus.vitrin.ui.components.sharedIcon
import com.firatnexus.vitrin.ui.components.sharedTitle
import com.firatnexus.vitrin.ui.ghErrorText
import com.firatnexus.vitrin.ui.metaFor
import com.firatnexus.vitrin.ui.statusFor
import com.firatnexus.vitrin.ui.taskFor
import com.firatnexus.vitrin.ui.theme.Motion
import com.firatnexus.vitrin.ui.theme.Radius
import com.firatnexus.vitrin.ui.theme.Space
import com.firatnexus.vitrin.ui.theme.V
import com.firatnexus.vitrin.ui.theme.motion
import com.firatnexus.vitrin.util.Format
import com.firatnexus.vitrin.util.Versions
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.absoluteValue

@Composable
fun DiscoverScreen(onOpen: (AppEntry, String) -> Unit, onFixToken: () -> Unit, onProfile: () -> Unit = {}) {
    val container = LocalContainer.current
    val st by container.catalog.state.collectAsState()
    val installed by container.catalog.installed.collectAsState()
    val meta by container.catalog.meta.collectAsState()
    val includePre by container.catalog.includePreFlow.collectAsState()
    val listState = rememberLazyListState()
    val played = remember { mutableSetOf<Any>() }
    val apps = st.catalog?.apps.orEmpty()

    val featured = remember(apps) { apps.take(4) }
    val newest = remember(apps) {
        apps.sortedByDescending { it.releases.lastOrNull()?.publishedAt ?: "" }.take(8)
    }
    val alphabetical = remember(apps, installed, meta) {
        val collator = java.text.Collator.getInstance().apply { strength = java.text.Collator.PRIMARY }
        apps.sortedWith(compareBy(collator) { com.firatnexus.vitrin.data.displayName(it, meta[it.key], installed[it.key]) })
    }
    val updates = remember(apps, installed, meta, includePre) {
        apps.filter { container.catalog.status(it, installed, meta) == com.firatnexus.vitrin.data.AppStatus.UpdateAvailable }
    }

    PullToRefreshBox(
        isRefreshing = st.loading && st.catalog != null,
        onRefresh = { container.catalog.refreshAsync() },
        modifier = Modifier.fillMaxSize(),
    ) {
        LazyColumn(state = listState, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp)) {
            item("top") { Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars)) }
            item("header") { TodayHeader(st.catalog?.login, st.catalog?.avatarUrl, onProfile) }
            if (st.error != null && st.catalog != null) {
                item("banner") { StatusBanner(st, onFixToken) }
            }
            when {
                st.catalog == null && st.error == null -> item("skeleton") { DiscoverSkeleton() }
                st.catalog == null && st.error != null -> item("error") {
                    val ctx = LocalContext.current
                    EmptyState(
                        if (st.error == GhError.Offline) Illustration.Offline else Illustration.Error,
                        stringResource(R.string.discover_error_title),
                        ghErrorText(ctx, st.error!!),
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            PillButton(stringResource(R.string.action_retry), { container.catalog.refreshAsync() })
                            if (st.error == GhError.Unauthorized || st.error == GhError.Forbidden) {
                                PillButton(stringResource(R.string.action_change_token), onFixToken, filled = false)
                            }
                        }
                    }
                }
                apps.isEmpty() -> item("empty") {
                    EmptyState(Illustration.Empty, stringResource(R.string.discover_empty_title), stringResource(R.string.discover_empty_body))
                }
                else -> {
                    item("featured") { FeaturedPager(featured, listState, onOpen, if (st.error != null && st.catalog != null) 3 else 2) }
                    if (updates.isNotEmpty()) {
                        item("upd-h") {
                            Spacer(Modifier.height(Space.section))
                            SectionHeader(stringResource(R.string.section_updates), stringResource(R.string.kicker_count, updates.size))
                            Spacer(Modifier.height(4.dp))
                        }
                        itemsIndexed(updates, key = { _, a -> "upd-" + a.key }) { i, a ->
                            AppRow(a, "home-upd", onOpen, Modifier.enterStagger("upd-" + a.key, i, played), showDivider = i < updates.lastIndex)
                        }
                    }
                    item("new") {
                        Spacer(Modifier.height(Space.section))
                        SectionHeader(stringResource(R.string.section_new), stringResource(R.string.kicker_new))
                        Spacer(Modifier.height(Space.l))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = Space.gutter),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            itemsIndexed(newest, key = { _, a -> a.key }) { i, a ->
                                NewTile(a, onOpen, Modifier.enterStagger("new-" + a.key, i, played))
                            }
                        }
                    }
                    item("all-h") {
                        Spacer(Modifier.height(Space.section))
                        SectionHeader(stringResource(R.string.section_all), stringResource(R.string.kicker_count, apps.size))
                        Spacer(Modifier.height(4.dp))
                    }
                    itemsIndexed(alphabetical, key = { _, a -> "all-" + a.key }) { i, a ->
                        AppRow(a, "all", onOpen, Modifier.enterStagger("all-" + a.key, i, played), index = i + 1, showDivider = i < alphabetical.lastIndex)
                    }
                    item("foot") {
                        val ctx = LocalContext.current
                        Spacer(Modifier.height(Space.xxl))
                        Kicker(
                            stringResource(R.string.kicker_synced, Format.relative(ctx, st.catalog?.fetchedAt?.let { Instant.ofEpochMilli(it) })),
                            Modifier.padding(horizontal = Space.gutter),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TodayHeader(login: String?, avatar: String?, onProfile: () -> Unit) {
    val ctx = LocalContext.current
    val date = remember {
        DateTimeFormatter.ofPattern("EEEE · d MMMM", Format.locale(ctx)).withZone(ZoneId.systemDefault()).format(Instant.now())
    }
    Row(
        Modifier.fillMaxWidth().padding(start = Space.gutter, end = Space.gutter, top = 20.dp, bottom = 20.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        Column(Modifier.weight(1f)) {
            Kicker(date)
            Spacer(Modifier.height(6.dp))
            Text(stringResource(R.string.today), style = V.type.display, color = V.colors.ink)
        }
        if (login != null) {
            // 48dp touch target around the 38dp avatar; opens the Profile page (shared element).
            Box(
                Modifier.padding(bottom = 5.dp).size(48.dp).clip(CircleShape)
                    .clickable(onClickLabel = stringResource(R.string.profile_title), onClick = onProfile),
                contentAlignment = Alignment.Center,
            ) {
                ProfileAvatar(avatar, login, 38.dp, Modifier.sharedIcon("avatar"))
            }
        }
    }
}

@Composable
fun StatusBanner(st: CatalogState, onFixToken: () -> Unit) {
    val ctx = LocalContext.current
    val c = V.colors
    val err = st.error ?: return
    Row(
        Modifier.padding(horizontal = Space.gutter).padding(bottom = 16.dp).fillMaxWidth()
            .clip(RoundedCornerShape(18.dp)).background(c.surfaceAlt).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(if (err == GhError.Offline) c.ink3 else c.brand))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(ghErrorText(ctx, err), style = V.type.bodySmall, color = c.ink)
            st.catalog?.let {
                Text(
                    stringResource(R.string.banner_cached, Format.relative(ctx, Instant.ofEpochMilli(it.fetchedAt))),
                    style = V.type.mono.copy(fontSize = V.type.mono.fontSize * 0.9f), color = c.ink3,
                )
            }
        }
        if (err == GhError.Unauthorized || err == GhError.Forbidden) {
            Text(
                stringResource(R.string.action_change_token), style = V.type.button, color = c.brand,
                modifier = Modifier.clip(RoundedCornerShape(50)).clickable(onClick = onFixToken).padding(8.dp),
            )
        }
    }
}

@Composable
private fun FeaturedPager(featured: List<AppEntry>, listState: LazyListState, onOpen: (AppEntry, String) -> Unit, itemIndex: Int) {
    val pager = rememberPagerState { featured.size }
    Column {
        HorizontalPager(
            state = pager,
            contentPadding = PaddingValues(horizontal = Space.gutter),
            pageSpacing = 12.dp,
            key = { featured[it].key },
        ) { page ->
            FeaturedCard(featured[page], page, pager, listState, onOpen, itemIndex)
        }
        if (featured.size > 1) {
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                repeat(featured.size) { i ->
                    val active = pager.currentPage == i
                    val w by animateDpAsState(if (active) 22.dp else 6.dp, motion(Motion.settle()), label = "dot")
                    Box(
                        Modifier.padding(horizontal = 3.dp).height(6.dp).width(w).clip(RoundedCornerShape(50))
                            .background(if (active) V.colors.ink else V.colors.hairline),
                    )
                }
            }
        }
    }
}

@Composable
private fun FeaturedCard(app: AppEntry, page: Int, pager: PagerState, listState: LazyListState, onOpen: (AppEntry, String) -> Unit, itemIndex: Int) {
    val ctx = LocalContext.current
    val meta = metaFor(app.key)
    val status = statusFor(app)
    val task = taskFor(app.key)
    val actions = LocalActions.current
    val accent = accentFor(app, meta)
    val fg = onAccent(accent)
    val onDark = fg.toArgb() != com.firatnexus.vitrin.ui.theme.Contrast.DARK_ON
    val name = nameFor(app)
    val key = "featured-${app.key}"
    val bg = remember(accent) {
        Brush.verticalGradient(listOf(accent.lighten(0.10f), accent, accent.darken(0.34f)))
    }
    fun offset() = ((pager.currentPage - page) + pager.currentPageOffsetFraction)

    Box(
        Modifier
            .fillMaxWidth()
            .height(472.dp)
            .graphicsLayer {
                val o = offset().absoluteValue.coerceIn(0f, 1f)
                val s = 1f - 0.05f * o
                scaleX = s; scaleY = s
            }
            .clip(RoundedCornerShape(Radius.card))
            .background(bg)
            .clickable { onOpen(app, "featured") },
    ) {
        // Art layer: moves slower than the card both horizontally (pager) and vertically (scroll).
        Box(
            Modifier.fillMaxWidth().height(262.dp).graphicsLayer {
                translationX = offset() * size.width * 0.38f
                val first = listState.firstVisibleItemIndex
                val dy = if (first == itemIndex) listState.firstVisibleItemScrollOffset.toFloat() else 0f
                translationY = dy * 0.35f
            },
            contentAlignment = Alignment.Center,
        ) {
            // The arch lives only in the art area and fades out before the text block starts,
            // so no line runs through the title or description.
            Canvas(Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val l = w * 0.22f
                val r = w * 0.78f
                val arch = Path().apply {
                    moveTo(l, h * 0.86f); lineTo(l, h * 0.46f)
                    cubicTo(l, h * 0.02f, r, h * 0.02f, r, h * 0.46f); lineTo(r, h * 0.86f)
                }
                val fadeOut = Brush.verticalGradient(0f to fg.copy(alpha = 0.24f), 0.6f to fg.copy(alpha = 0.16f), 0.86f to Color.Transparent, startY = 0f, endY = h)
                val fillFade = Brush.verticalGradient(0f to fg.copy(alpha = 0.08f), 0.86f to Color.Transparent, startY = 0f, endY = h)
                drawPath(Path().apply { addPath(arch); close() }, fillFade)
                drawPath(arch, fadeOut, style = Stroke(1.5.dp.toPx()))
                // Accent glow behind the icon.
                drawCircle(
                    Brush.radialGradient(listOf(Color.White.copy(alpha = 0.22f), Color.Transparent), center = Offset(w / 2, h * 0.46f), radius = w * 0.42f),
                    radius = w * 0.42f, center = Offset(w / 2, h * 0.46f),
                )
                drawCircle(fg.copy(alpha = 0.06f), radius = w * 0.5f, center = Offset(w * 0.92f, -h * 0.05f))
            }
            AppIcon(app, meta, 124.dp, Modifier.padding(top = 20.dp).sharedIcon(key))
        }
        Column(
            Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Kicker(
                if (page == 0) stringResource(R.string.kicker_latest, Format.relative(ctx, app.latest.publishedInstant))
                else stringResource(R.string.kicker_featured),
                color = fg.copy(alpha = 0.78f),
            )
            Text(
                name, style = V.type.headline, color = fg, maxLines = 2, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.sharedTitle(key),
            )
            app.repo.description?.takeIf { it.isNotBlank() }?.let {
                Text(it, style = V.type.body, color = fg.copy(alpha = 0.9f), maxLines = 2, minLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                VersionBadge(Versions.display(app.latest.tag), onDark = onDark)
                Text(Format.size(ctx, app.latest.apk.size), style = V.type.mono, color = fg.copy(alpha = 0.85f), maxLines = 1, softWrap = false)
                if (app.repo.isPrivate) Tag(stringResource(R.string.tag_private), TagKind.Private, onDark = onDark)
                if (app.latest.isPre) Tag(stringResource(R.string.tag_prerelease), TagKind.Pre, onDark = onDark)
                Spacer(Modifier.weight(1f))
                ActionButton(
                    model = buttonModel(status, task),
                    accent = accent,
                    onClick = { actions.primary(app) },
                    celebrate = task == TaskState.Success,
                    onDark = onDark,
                    // Solid label-coloured pill: "Open" stands out instead of a faint tonal chip.
                    heroFill = fg,
                )
            }
        }
    }
}

@Composable
private fun NewTile(app: AppEntry, onOpen: (AppEntry, String) -> Unit, modifier: Modifier) {
    val ctx = LocalContext.current
    val meta = metaFor(app.key)
    val accent = accentFor(app, meta)
    val key = "new-${app.key}"
    val glow = maxOf(V_GLOW, V.colors.accentGlow)
    val first = app.releases.lastOrNull()?.publishedInstant
    // The column itself is not clipped: the rounded clip used to cut the start of the version
    // line and the end of "… ago" (bottom corners). Only the artwork is rounded.
    Column(modifier.width(164.dp).clickable(interactionSource = null, indication = null) { onOpen(app, "new") }) {
        Box(
            Modifier.size(164.dp).clip(RoundedCornerShape(Radius.tile))
                .background(Brush.linearGradient(listOf(accent.copy(alpha = 0.26f), accent.copy(alpha = 0.08f))))
                .drawBehind {
                    drawCircle(
                        Brush.radialGradient(listOf(accent.copy(alpha = glow), Color.Transparent), center = center, radius = size.minDimension * 0.55f),
                        radius = size.minDimension * 0.55f,
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            AppIcon(app, meta, 78.dp, Modifier.sharedIcon(key))
            if (isFresh(first)) {
                Box(Modifier.align(Alignment.TopStart).padding(12.dp)) { Tag(stringResource(R.string.tag_new), TagKind.New) }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(nameFor(app), style = V.type.titleSmall, color = V.colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.sharedTitle(key))
        Spacer(Modifier.height(2.dp))
        // Version and age on separate lines so neither is cut.
        Text(
            Versions.display(app.latest.tag),
            style = V.type.mono.copy(fontSize = V.type.mono.fontSize * 0.92f), color = V.colors.ink2,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        Text(
            Format.relative(ctx, first),
            style = V.type.bodySmall, color = V.colors.ink3, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}

private const val V_GLOW = 0.30f

@Composable
private fun DiscoverSkeleton() {
    Column {
        Skeleton(
            width = androidx.compose.ui.unit.Dp.Unspecified, height = 472.dp, shape = RoundedCornerShape(Radius.card),
            modifier = Modifier.padding(horizontal = Space.gutter).fillMaxWidth(),
        )
        Spacer(Modifier.height(Space.section))
        Skeleton(160.dp, 26.dp, RoundedCornerShape(8.dp), Modifier.padding(horizontal = Space.gutter))
        Spacer(Modifier.height(12.dp))
        repeat(4) { RowSkeleton() }
    }
}
