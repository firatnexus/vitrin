package com.firatnexus.vitrin.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import com.firatnexus.vitrin.R
import com.firatnexus.vitrin.net.GhException
import com.firatnexus.vitrin.ui.LocalActions
import com.firatnexus.vitrin.ui.LocalContainer
import com.firatnexus.vitrin.ui.components.Kicker
import com.firatnexus.vitrin.ui.components.PillButton
import com.firatnexus.vitrin.ui.components.TextAction
import com.firatnexus.vitrin.ui.ghErrorText
import com.firatnexus.vitrin.ui.theme.Space
import com.firatnexus.vitrin.ui.theme.V
import kotlinx.coroutines.launch

const val TOKEN_URL = "https://github.com/settings/personal-access-tokens/new"

@Composable
fun OnboardingScreen(onConnected: () -> Unit) {
    val ctx = LocalContext.current
    val c = V.colors
    val container = LocalContainer.current
    val actions = LocalActions.current
    val scope = rememberCoroutineScope()
    var token by remember { mutableStateOf("") }
    var show by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun connect() {
        val t = token.trim()
        if (t.isEmpty() || busy) return
        busy = true; error = null
        scope.launch {
            // "Change token" keeps the old one until the new one is proven to work.
            val previous = runCatching { container.tokens.get() }.getOrNull()
            container.gh.clearConditionalCache()
            container.tokens.save(t)
            try {
                container.gh.user()
                token = ""
                container.catalog.refreshAsync()
                onConnected()
            } catch (e: GhException) {
                if (previous != null) container.tokens.save(previous) else container.tokens.clear()
                container.gh.clearConditionalCache()
                error = ghErrorText(ctx, e.error)
            } finally {
                busy = false
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
    Column(
        Modifier.fillMaxSize().background(c.canvas).verticalScroll(rememberScrollState()).imePadding()
            .padding(horizontal = Space.gutter),
    ) {
        Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars))
        Spacer(Modifier.height(40.dp))
        Box(Modifier.size(72.dp).clip(RoundedCornerShape(20.dp)).background(androidx.compose.ui.graphics.Color(0xFF17140F)), contentAlignment = Alignment.Center) {
            androidx.compose.foundation.Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.size(72.dp))
        }
        Spacer(Modifier.height(28.dp))
        Kicker(stringResource(R.string.onb_kicker))
        Spacer(Modifier.height(8.dp))
        Text("Vitrin", style = V.type.display.copy(fontSize = V.type.display.fontSize * 1.25f), color = c.ink)
        Text(stringResource(R.string.onb_tagline), style = V.type.title.copy(fontStyle = FontStyle.Italic), color = c.ink2)
        Spacer(Modifier.height(20.dp))
        Text(stringResource(R.string.onb_body), style = V.type.body, color = c.ink2)
        Spacer(Modifier.height(28.dp))

        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(c.surface).border(c.stroke, c.cardStroke, RoundedCornerShape(24.dp)).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Kicker(stringResource(R.string.onb_steps_title))
            listOf(R.string.onb_step1, R.string.onb_step2, R.string.onb_step3, R.string.onb_step4).forEachIndexed { i, s ->
                Row {
                    Text("0${i + 1}", style = V.type.label, color = c.brand, modifier = Modifier.width(30.dp).padding(top = 3.dp))
                    Text(stringResource(s), style = V.type.bodySmall, color = c.ink2)
                }
            }
            TextAction(stringResource(R.string.onb_open_github), { actions.browse(TOKEN_URL) }, color = c.brand)
        }
        Spacer(Modifier.height(24.dp))

        Text(stringResource(R.string.onb_token_label), style = V.type.subtitle, color = c.ink)
        Spacer(Modifier.height(10.dp))
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(c.surface)
                .border(1.dp, if (error != null) c.danger else c.hairline, RoundedCornerShape(18.dp))
                .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.weight(1f).padding(vertical = 10.dp)) {
                if (token.isEmpty()) Text("github_pat_…", style = V.type.mono, color = c.ink3)
                BasicTextField(
                    value = token, onValueChange = { token = it; error = null },
                    singleLine = true,
                    textStyle = V.type.mono.copy(color = c.ink),
                    cursorBrush = SolidColor(c.brand),
                    visualTransformation = if (show) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Go, autoCorrectEnabled = false),
                    keyboardActions = androidx.compose.foundation.text.KeyboardActions(onGo = { connect() }),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            TextAction(stringResource(if (show) R.string.action_hide else R.string.action_show), { show = !show }, color = c.ink2)
        }
        error?.let { Text(it, style = V.type.bodySmall, color = c.danger, modifier = Modifier.padding(top = 10.dp)) }
        Spacer(Modifier.height(18.dp))
        PillButton(
            stringResource(if (busy) R.string.onb_connecting else R.string.onb_connect), { connect() },
            modifier = Modifier.fillMaxWidth(), color = c.ink,
        )
        Spacer(Modifier.height(18.dp))
        Text(stringResource(R.string.onb_privacy), style = V.type.bodySmall, color = c.ink3)
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.about_unofficial), style = V.type.bodySmall, color = c.ink3)
        Spacer(Modifier.height(32.dp))
        Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
    }
    com.firatnexus.vitrin.ui.components.StatusBarScrim(Modifier.align(Alignment.TopCenter))
    }
}
