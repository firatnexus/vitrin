package com.firatnexus.vitrin

import android.app.Application
import android.content.Context
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.firatnexus.vitrin.data.CatalogRepository
import com.firatnexus.vitrin.data.InstalledApps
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
