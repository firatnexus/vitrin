package com.firatnexus.vitrin.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.firatnexus.vitrin.R
import com.firatnexus.vitrin.ui.LocalActions
import com.firatnexus.vitrin.ui.LocalContainer
import com.firatnexus.vitrin.ui.components.ArchIllustration
import com.firatnexus.vitrin.ui.components.Illustration
import com.firatnexus.vitrin.ui.components.Kicker
import com.firatnexus.vitrin.ui.components.PillButton
import com.firatnexus.vitrin.ui.theme.Space
import com.firatnexus.vitrin.ui.theme.V

/**
 * Shown when Android's "Install unknown apps" permission is missing for Vitrin. Returning from
 * the settings page with the permission granted continues the pending installation.
 */
@Composable
fun InstallPermissionScreen(pendingKey: String?, onDone: () -> Unit) {
    val ctx = LocalContext.current
    val c = V.colors
    val container = LocalContainer.current
    val actions = LocalActions.current
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (container.installs.canInstallPackages()) {
            pendingKey?.let { container.installs.install(it) }
            onDone()
        }
    }
    Column(
        Modifier.fillMaxSize().background(c.canvas).windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = Space.gutter),
        verticalArrangement = Arrangement.Center,
    ) {
        ArchIllustration(Illustration.Error)
        Spacer(Modifier.height(24.dp))
        Kicker(stringResource(R.string.perm_kicker))
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.perm_title), style = V.type.headline, color = c.ink)
        Spacer(Modifier.height(14.dp))
        Text(stringResource(R.string.perm_body), style = V.type.body, color = c.ink2)
        Spacer(Modifier.height(20.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(c.surface).border(c.stroke, c.cardStroke, RoundedCornerShape(22.dp)).padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(R.string.perm_step1, R.string.perm_step2, R.string.perm_step3).forEachIndexed { i, s ->
                Row {
                    Text("0${i + 1}", style = V.type.label, color = c.brand, modifier = Modifier.width(30.dp).padding(top = 3.dp))
                    Text(stringResource(s), style = V.type.bodySmall, color = c.ink2)
                }
            }
        }
        Spacer(Modifier.height(24.dp))
        PillButton(stringResource(R.string.perm_open), {
            actions.safeStart(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${ctx.packageName}"))) {
                actions.appDetails()
            }
        }, modifier = Modifier.fillMaxWidth(), color = c.ink)
        Spacer(Modifier.height(10.dp))
        PillButton(stringResource(R.string.action_dismiss), onDone, modifier = Modifier.fillMaxWidth(), filled = false)
    }
}
