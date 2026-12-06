package com.firatnexus.vitrin.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.firatnexus.vitrin.R
import com.firatnexus.vitrin.data.AppEntry
import com.firatnexus.vitrin.data.AppStatus
import com.firatnexus.vitrin.install.TaskState
import com.firatnexus.vitrin.ui.LocalActions
import com.firatnexus.vitrin.ui.components.ActionButton
import com.firatnexus.vitrin.ui.components.AppIcon
import com.firatnexus.vitrin.ui.components.Hairline
import com.firatnexus.vitrin.ui.components.Tag
import com.firatnexus.vitrin.ui.components.TagKind
import com.firatnexus.vitrin.ui.components.accentFor
import com.firatnexus.vitrin.ui.components.buttonModel
import com.firatnexus.vitrin.ui.components.sharedIcon
import com.firatnexus.vitrin.ui.components.sharedTitle
import com.firatnexus.vitrin.ui.metaFor
import com.firatnexus.vitrin.ui.nameFor
import com.firatnexus.vitrin.ui.components.MetaLine
import com.firatnexus.vitrin.ui.statusFor
import com.firatnexus.vitrin.ui.taskFor
import com.firatnexus.vitrin.ui.theme.Space
import com.firatnexus.vitrin.ui.theme.V
import com.firatnexus.vitrin.util.Format
import com.firatnexus.vitrin.util.Versions
import java.time.Duration
import java.time.Instant

fun isFresh(i: Instant?, days: Long = 21) = i != null && Duration.between(i, Instant.now()).toDays() < days

/** Editorial index row: optional number, icon, serif name, mono meta, live action button. */
@Composable
fun AppRow(
    app: AppEntry,
    origin: String,
    onOpen: (AppEntry, String) -> Unit,
    modifier: Modifier = Modifier,
    index: Int? = null,
    secondLine: String? = null,
    showDivider: Boolean = true,
) {
    val ctx = LocalContext.current
    val c = V.colors
    val meta = metaFor(app.key)
    val status = statusFor(app)
    val task = taskFor(app.key)
    val accent = accentFor(app, meta)
    val key = "$origin-${app.key}"
    Column(modifier) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable { onOpen(app, origin) }
                .padding(horizontal = Space.gutter, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (index != null) {
                Text("%02d".format(index), style = V.type.label, color = c.ink3, modifier = Modifier.width(30.dp))
            }
            AppIcon(app, meta, 56.dp, Modifier.sharedIcon(key))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                // The badge keeps its natural width on one line; only the name shrinks (ellipsis).
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        nameFor(app), style = V.type.titleSmall, color = c.ink, maxLines = 1,
                        overflow = TextOverflow.Ellipsis, softWrap = false,
                        modifier = Modifier.weight(1f, fill = false).sharedTitle(key),
                    )
                    when {
                        status == AppStatus.UpdateAvailable -> Tag(stringResource(R.string.tag_update), TagKind.Update, accent)
                        status == AppStatus.NotInstalled && isFresh(app.latest.publishedInstant, 7) -> Tag(stringResource(R.string.tag_new), TagKind.New)
                        app.latest.isPre -> Tag(stringResource(R.string.tag_prerelease), TagKind.Pre)
                    }
                }
                val line = secondLine ?: app.repo.description
                if (!line.isNullOrBlank()) {
                    Text(line, style = V.type.bodySmall, color = c.ink2, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                MetaLine(
                    listOf(
                        Versions.display(app.latest.tag),
                        Format.size(ctx, app.latest.apk.size),
                        Format.relative(ctx, app.latest.publishedInstant),
                    ),
                    style = V.type.mono.copy(fontSize = V.type.mono.fontSize * 0.92f), color = c.ink3,
                )
            }
            Spacer(Modifier.width(10.dp))
            val actions = LocalActions.current
            ActionButton(
                model = buttonModel(status, task),
                accent = accent,
                onClick = { actions.primary(app) },
                celebrate = task == TaskState.Success,
            )
        }
        if (showDivider) Hairline(Modifier.padding(start = Space.gutter + (if (index != null) 30.dp else 0.dp) + 70.dp, end = Space.gutter))
    }
}

@Composable
fun RowSkeleton() {
    Row(Modifier.fillMaxWidth().padding(horizontal = Space.gutter, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        com.firatnexus.vitrin.ui.components.Skeleton(56.dp, 56.dp, androidx.compose.foundation.shape.RoundedCornerShape(15.dp))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            com.firatnexus.vitrin.ui.components.Skeleton(140.dp, 18.dp, androidx.compose.foundation.shape.RoundedCornerShape(6.dp))
            com.firatnexus.vitrin.ui.components.Skeleton(200.dp, 12.dp, androidx.compose.foundation.shape.RoundedCornerShape(6.dp))
        }
        com.firatnexus.vitrin.ui.components.Skeleton(84.dp, 36.dp, androidx.compose.foundation.shape.RoundedCornerShape(50))
    }
    Spacer(Modifier.height(1.dp))
}
