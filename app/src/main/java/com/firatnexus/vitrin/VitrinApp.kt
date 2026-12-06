package com.firatnexus.vitrin

import android.app.Application
import android.content.Context
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.firatnexus.vitrin.data.CatalogRepository
import com.firatnexus.vitrin.data.InstalledApps
import com.firatnexus.vitrin.data.RepoAssets
import com.firatnexus.vitrin.net.GhError
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import com.firatnexus.vitrin.data.SecureTokenStore
import com.firatnexus.vitrin.data.SettingsStore
import com.firatnexus.vitrin.install.InstallManager
import com.firatnexus.vitrin.net.GitHubClient
import com.firatnexus.vitrin.work.Notifications
import com.firatnexus.vitrin.work.UpdateScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Manual dependency graph (no Hilt on purpose). */
class AppContainer(context: Context) {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val tokens = SecureTokenStore(context)
    val settings = SettingsStore(context)
    val gh = GitHubClient(context) { tokens.get() }
    val installedApps = InstalledApps(context)
    val catalog = CatalogRepository(context, gh, installedApps, scope)
    val installs = InstallManager(context, gh, catalog, installedApps, scope)
    val assets = RepoAssets(context, gh, catalog, installedApps).also { catalog.assets = it }

    init {
        // Enrich (package names, icons, labels) in the background after every successful refresh.
        catalog.onCatalog = { cat -> scope.launch { assets.enrich(cat.apps) } }
        scope.launch {
            settings.settings.map { it.includePre }.distinctUntilChanged().collect { catalog.setIncludePre(it) }
        }
    }

    /**
     * One full check: refresh from GitHub, read new release APK manifests, recompute statuses.
     * Used by "Check now" and the periodic worker.
     */
    suspend fun checkForUpdates(): CheckResult {
        catalog.setIncludePre(settings.current().includePre)
        val err = catalog.refresh()
        if (err != null) return CheckResult.Failed(err)
        assets.enrich(catalog.state.value.catalog?.apps.orEmpty())
        settings.setLastCheck(System.currentTimeMillis())
        return CheckResult.Ok(catalog.updates().size)
    }
}

sealed class CheckResult {
    data class Ok(val updates: Int) : CheckResult()
    data class Failed(val error: GhError) : CheckResult()
}

class VitrinApp : Application(), ImageLoaderFactory {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        Notifications.createChannel(this)
        container.scope.launch {
            UpdateScheduler.apply(this@VitrinApp, container.settings.current().intervalHours)
        }
    }

    override fun newImageLoader(): ImageLoader = ImageLoader.Builder(this)
        // Same guarded client: images can only come from GitHub hosts.
        .okHttpClient { container.gh.http }
        .memoryCache { MemoryCache.Builder(this).maxSizePercent(0.2).build() }
        .diskCache { DiskCache.Builder().directory(cacheDir.resolve("images")).maxSizeBytes(80L * 1024 * 1024).build() }
        .respectCacheHeaders(false)
        .crossfade(180)
        .build()
}
