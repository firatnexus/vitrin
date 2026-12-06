package com.firatnexus.vitrin.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import com.firatnexus.vitrin.AppContainer
import com.firatnexus.vitrin.R
import com.firatnexus.vitrin.data.AppEntry
import com.firatnexus.vitrin.data.AppMeta
import com.firatnexus.vitrin.data.AppStatus
import com.firatnexus.vitrin.data.InstalledInfo
import com.firatnexus.vitrin.install.TaskState

val LocalContainer = staticCompositionLocalOf<AppContainer> { error("no container") }
val LocalActions = staticCompositionLocalOf<AppActions> { error("no actions") }

/** Per-row subscriptions via derivedStateOf: a progress tick only recomposes the affected row. */
@Composable
fun taskFor(key: String): TaskState? {
    val all = LocalContainer.current.installs.tasks.collectAsState()
    return remember(key) { derivedStateOf { all.value[key] } }.value
}

@Composable
fun metaFor(key: String): AppMeta? {
    val all = LocalContainer.current.catalog.meta.collectAsState()
    return remember(key) { derivedStateOf { all.value[key] } }.value
}

@Composable
fun installedFor(key: String): InstalledInfo? {
    val all = LocalContainer.current.catalog.installed.collectAsState()
    return remember(key) { derivedStateOf { all.value[key] } }.value
}

@Composable
fun statusFor(app: AppEntry): AppStatus {
    val c = LocalContainer.current
    val inst = c.catalog.installed.collectAsState()
    val meta = c.catalog.meta.collectAsState()
    return remember(app) { derivedStateOf { c.catalog.status(app, inst.value, meta.value) } }.value
}

class AppActions(
    private val context: Context,
    private val container: AppContainer,
    private val openInstallPermission: (String) -> Unit,
) {
    fun primary(app: AppEntry) {
        val installs = container.installs
        when (val t = installs.tasks.value[app.key]) {
            is TaskState.Downloading -> installs.cancel(app.key)
            TaskState.Verifying, TaskState.Installing -> Unit
            is TaskState.Ready -> install(app.key)
            TaskState.Success -> open(app)
            is TaskState.Failed, null, TaskState.Idle -> {
                val status = container.catalog.status(app, container.catalog.installed.value, container.catalog.meta.value)
                if (t == null && status == AppStatus.Installed) open(app) else installs.download(app)
            }
        }
    }

    fun install(key: String) {
        if (!container.installs.canInstallPackages()) openInstallPermission(key)
        else container.installs.install(key)
    }

    fun open(app: AppEntry) {
        val pkg = container.catalog.installed.value[app.key]?.packageName
            ?: container.catalog.meta.value[app.key]?.packageName ?: return
        val intent = container.installedApps.launchIntent(pkg)
        if (intent == null) {
            Toast.makeText(context, R.string.error_cannot_open, Toast.LENGTH_SHORT).show()
            return
        }
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun uninstall(pkg: String) {
        val i = Intent(Intent.ACTION_DELETE, Uri.fromParts("package", pkg, null)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        safeStart(i) { appDetails(pkg) }
    }

    fun appDetails(pkg: String = context.packageName) {
        safeStart(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", pkg, null)))
    }

    fun browse(url: String) {
        safeStart(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }

    fun safeStart(intent: Intent, fallback: (() -> Unit)? = null) {
        try {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: ActivityNotFoundException) {
            fallback?.invoke()
        } catch (e: SecurityException) {
            fallback?.invoke()
        }
    }
}
