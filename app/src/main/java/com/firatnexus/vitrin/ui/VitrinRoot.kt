package com.firatnexus.vitrin.ui

import android.app.Activity
import android.net.Uri
import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.core.view.WindowCompat
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.firatnexus.vitrin.AppContainer
import com.firatnexus.vitrin.R
import com.firatnexus.vitrin.data.MotionMode
import com.firatnexus.vitrin.data.Settings as VSettings
import com.firatnexus.vitrin.data.ThemeMode
import com.firatnexus.vitrin.install.FailReason
import com.firatnexus.vitrin.install.TaskState
import com.firatnexus.vitrin.net.GhError
import com.firatnexus.vitrin.ui.components.Glyphs
import com.firatnexus.vitrin.ui.components.LocalNavScope
import com.firatnexus.vitrin.ui.components.LocalSharedScope
import com.firatnexus.vitrin.ui.components.TabItem
import com.firatnexus.vitrin.ui.components.VitrinBottomBar
import com.firatnexus.vitrin.ui.screens.DetailScreen
import com.firatnexus.vitrin.ui.screens.DiscoverScreen
import com.firatnexus.vitrin.ui.screens.InstallPermissionScreen
import com.firatnexus.vitrin.ui.screens.InstalledScreen
import com.firatnexus.vitrin.ui.screens.OnboardingScreen
import com.firatnexus.vitrin.ui.screens.SettingsScreen
import com.firatnexus.vitrin.ui.screens.UpdatesScreen
import com.firatnexus.vitrin.ui.theme.V
import com.firatnexus.vitrin.ui.theme.VitrinTheme
import kotlinx.coroutines.flow.StateFlow

private fun systemReducedMotion(ctx: android.content.Context): Boolean =
    Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f

private fun detailRoute(key: String, origin: String) =
    "detail/${Uri.encode(key.substringBefore('/'))}/${Uri.encode(key.substringAfter('/'))}?from=${Uri.encode(origin)}"

@Composable
fun VitrinRoot(container: AppContainer, openRepo: StateFlow<String?>, consumeOpenRepo: () -> Unit) {
    val ctx = LocalContext.current
    val settings by container.settings.settings.collectAsState(initial = VSettings())
    val dark = when (settings.theme) {
        ThemeMode.System -> isSystemInDarkTheme()
        ThemeMode.Light -> false
        ThemeMode.Dark -> true
    }
    val reduce = when (settings.motion) {
        MotionMode.System -> remember { systemReducedMotion(ctx) }
        MotionMode.Reduced -> true
        MotionMode.Full -> false
    }
    LaunchedEffect(Unit) { container.catalog.loadCache() }

    VitrinTheme(dark = dark, reduceMotion = reduce, palette = settings.palette) {
        val view = LocalView.current
        val nav = rememberNavController()
        val actions = remember {
            AppActions(ctx, container) { key -> nav.navigate("permission?key=${Uri.encode(key)}") }
        }
        CompositionLocalProvider(LocalContainer provides container, LocalActions provides actions) {
            SharedTransitionLayout(Modifier.fillMaxSize().background(V.colors.canvas)) {
                CompositionLocalProvider(LocalSharedScope provides this) {
                    val start = if (container.tokens.hasToken()) "main" else "onboarding"
                    NavHost(
                        nav, startDestination = start,
                        enterTransition = { fadeIn(tween(if (reduce) 120 else 260)) },
                        exitTransition = { fadeOut(tween(if (reduce) 120 else 200)) },
                        popEnterTransition = { fadeIn(tween(if (reduce) 120 else 260)) },
                        popExitTransition = { fadeOut(tween(if (reduce) 120 else 200)) },
                    ) {
                        composable("onboarding") {
                            SideEffect { lightBars(view, !dark) }
                            OnboardingScreen(onConnected = {
                                nav.navigate("main") { popUpTo(0) { inclusive = true } }
                            })
                        }
                        composable("main") {
                            SideEffect { lightBars(view, !dark) }
                            CompositionLocalProvider(LocalNavScope provides this) {
                                MainTabs(
                                    onOpen = { app, origin -> nav.navigate(detailRoute(app.key, origin)) },
                                    onOpenKey = { key -> nav.navigate(detailRoute(key, "settings")) },
                                    onFixToken = { nav.navigate("onboarding") },
                                    onSignedOut = { nav.navigate("onboarding") { popUpTo(0) } },
                                    onProfile = { nav.navigate("profile") },
                                )
                            }
                        }
                        composable(
                            "detail/{owner}/{name}?from={from}",
                            arguments = listOf(
                                navArgument("owner") { type = NavType.StringType },
                                navArgument("name") { type = NavType.StringType },
                                navArgument("from") { type = NavType.StringType; defaultValue = "all" },
                            ),
                        ) { entry ->
                            val a = entry.arguments!!
                            CompositionLocalProvider(LocalNavScope provides this) {
                                DetailScreen(
                                    "${a.getString("owner")}/${a.getString("name")}",
                                    a.getString("from") ?: "all",
                                    onBack = { nav.popBackStack() },
                                )
                            }
                        }
                        composable("profile") {
                            SideEffect { lightBars(view, !dark) }
                            CompositionLocalProvider(LocalNavScope provides this) {
                                com.firatnexus.vitrin.ui.screens.ProfileScreen(
                                    onBack = { nav.popBackStack() },
                                    onOpenKey = { key -> nav.navigate(detailRoute(key, "profile")) },
                                    onChangeToken = { nav.navigate("onboarding") },
                                    onSignedOut = { nav.navigate("onboarding") { popUpTo(0) } },
                                )
                            }
                        }
                        composable(
                            "permission?key={key}",
                            arguments = listOf(navArgument("key") { type = NavType.StringType; nullable = true; defaultValue = null }),
                        ) { entry ->
                            SideEffect { lightBars(view, !dark) }
                            InstallPermissionScreen(entry.arguments?.getString("key")) { nav.popBackStack() }
                        }
                    }

                    // Notification deep link -> detail.
                    val pending by openRepo.collectAsState()
                    LaunchedEffect(pending) {
                        val p = pending ?: return@LaunchedEffect
                        if (container.tokens.hasToken()) nav.navigate(detailRoute(p, "notif"))
                        consumeOpenRepo()
                    }
                    GlobalDialogs(container)
                }
            }
        }
    }
}

private fun lightBars(view: android.view.View, light: Boolean) {
    val w = (view.context as? Activity)?.window ?: return
    WindowCompat.getInsetsController(w, view).apply {
        isAppearanceLightStatusBars = light
        isAppearanceLightNavigationBars = light
    }
}

@Composable
private fun MainTabs(
    onOpen: (com.firatnexus.vitrin.data.AppEntry, String) -> Unit,
    onOpenKey: (String) -> Unit,
    onFixToken: () -> Unit,
    onSignedOut: () -> Unit,
    onProfile: () -> Unit,
) {
    val container = LocalContainer.current
    val reduce = V.reduceMotion
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val installed by container.catalog.installed.collectAsState()
    val meta by container.catalog.meta.collectAsState()
    val st by container.catalog.state.collectAsState()
    val updateCount = remember(st.catalog, installed, meta) {
        st.catalog?.apps?.count { container.catalog.status(it, installed, meta) == com.firatnexus.vitrin.data.AppStatus.UpdateAvailable } ?: 0
    }
    LaunchedEffect(Unit) {
        if (container.catalog.state.value.loading.not()) container.catalog.refreshAsync()
    }
    androidx.activity.compose.BackHandler(enabled = tab != 0) { tab = 0 }
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f)) {
            AnimatedContent(
                targetState = tab,
                transitionSpec = {
                    if (reduce) fadeIn(tween(100)) togetherWith fadeOut(tween(100))
                    else (fadeIn(tween(220, delayMillis = 40)) + scaleIn(tween(260), initialScale = 0.985f)) togetherWith fadeOut(tween(140))
                },
                label = "tabs",
            ) { t ->
                when (t) {
                    0 -> DiscoverScreen(onOpen, onFixToken, onProfile)
                    1 -> UpdatesScreen(onOpen, onFixToken)
                    2 -> InstalledScreen(onOpen)
                    else -> SettingsScreen(onOpenKey, onProfile)
                }
            }
            com.firatnexus.vitrin.ui.components.StatusBarScrim(Modifier.align(Alignment.TopCenter))
        }
        VitrinBottomBar(
            listOf(
                TabItem(stringResource(R.string.tab_discover), Glyphs.Discover),
                TabItem(stringResource(R.string.tab_updates), Glyphs.Updates, updateCount),
                TabItem(stringResource(R.string.tab_installed), Glyphs.Installed),
                TabItem(stringResource(R.string.tab_settings), Glyphs.Settings),
            ),
            tab,
        ) { tab = it }
    }
}

/** Signature mismatch is never swallowed: explain and offer the system uninstall screen. */
@Composable
private fun GlobalDialogs(container: AppContainer) {
    val c = V.colors
    val actions = LocalActions.current
    val tasks by container.installs.tasks.collectAsState()
    val mismatch = tasks.entries.firstOrNull { (it.value as? TaskState.Failed)?.reason is FailReason.SignatureMismatch }
    if (mismatch != null) {
        val pkg = ((mismatch.value as TaskState.Failed).reason as FailReason.SignatureMismatch).packageName
        AlertDialog(
            onDismissRequest = { container.installs.reset(mismatch.key) },
            containerColor = c.surface,
            title = { Text(stringResource(R.string.sig_title), style = V.type.titleSmall, color = c.ink) },
            text = {
                Column {
                    Text(stringResource(R.string.sig_body), style = V.type.body, color = c.ink2)
                    Text(stringResource(R.string.sig_body2), style = V.type.bodySmall, color = c.ink3, modifier = Modifier)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    container.installs.reset(mismatch.key)
                    if (pkg.isNotBlank()) actions.uninstall(pkg)
                }) { Text(stringResource(R.string.sig_uninstall), color = c.brand, style = V.type.button) }
            },
            dismissButton = {
                TextButton(onClick = { container.installs.reset(mismatch.key) }) {
                    Text(stringResource(R.string.action_dismiss), color = c.ink, style = V.type.button)
                }
            },
        )
    }
}
