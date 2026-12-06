package com.firatnexus.vitrin.data

import android.content.Context
import com.firatnexus.vitrin.BuildConfig
import com.firatnexus.vitrin.net.GhError
import com.firatnexus.vitrin.net.GhException
import com.firatnexus.vitrin.net.GhRelease
import com.firatnexus.vitrin.net.GitHubClient
import com.firatnexus.vitrin.util.Versions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import java.io.File

data class CatalogState(
    val catalog: Catalog? = null,
    val loading: Boolean = false,
    val error: GhError? = null,
    /** true when [catalog] comes from disk and the latest refresh failed or has not finished. */
    val stale: Boolean = false,
)

class CatalogRepository(
    private val context: Context,
    private val gh: GitHubClient,
    private val installedApps: InstalledApps,
    private val scope: CoroutineScope,
) {
    private val catalogStore = JsonFileStore(File(context.filesDir, "catalog.json"), Catalog.serializer())
    private val metaStore = JsonFileStore(
        File(context.filesDir, "meta.json"),
        MapSerializer(String.serializer(), AppMeta.serializer()),
    )

    private val _state = MutableStateFlow(CatalogState())
    val state: StateFlow<CatalogState> = _state.asStateFlow()

    private val _meta = MutableStateFlow<Map<String, AppMeta>>(emptyMap())
    val meta: StateFlow<Map<String, AppMeta>> = _meta.asStateFlow()

    private val _installed = MutableStateFlow<Map<String, InstalledInfo>>(emptyMap())
    val installed: StateFlow<Map<String, InstalledInfo>> = _installed.asStateFlow()

    private val refreshMutex = Mutex()
    private var cacheLoaded = false

    suspend fun loadCache() {
        if (cacheLoaded) return
        cacheLoaded = true
        _meta.value = metaStore.read() ?: emptyMap()
        val cached = catalogStore.read()
        if (cached != null) {
            _state.update { it.copy(catalog = cached, stale = true) }
            refreshInstalled()
        }
    }

    fun refreshAsync() {
        scope.launch { refresh() }
    }

    /** Full discovery. Returns the error (if any) so the worker can decide to retry. */
    suspend fun refresh(): GhError? = refreshMutex.withLock {
        loadCache()
        _state.update { it.copy(loading = true, error = null) }
        try {
            val catalog = discover()
            catalogStore.write(catalog)
            _state.value = CatalogState(catalog = catalog, loading = false, error = null, stale = false)
            refreshInstalled()
            null
        } catch (e: GhException) {
            _state.update { it.copy(loading = false, error = e.error, stale = it.catalog != null) }
            refreshInstalled()
            e.error
        }
    }

    private suspend fun discover(): Catalog = coroutineScope {
        val user = gh.user()
        val repos = gh.ownedRepos().filter {
            // Only repositories that belong to the signed-in account. Never anyone else's.
            it.owner.login.equals(user.login, ignoreCase = true)
        }
        val gate = Semaphore(6)
        val apps = repos.map { repo ->
            async(Dispatchers.IO) {
                gate.withPermit {
                    val releases = try {
                        gh.releases(repo.fullName)
                    } catch (e: GhException) {
                        when (e.error) {
                            // Token may not cover this repo's contents; skip quietly.
                            GhError.NotFound, GhError.Forbidden -> emptyList()
                            else -> throw e
                        }
                    }
                    toEntry(
                        RepoInfo(
                            owner = repo.owner.login,
                            name = repo.name,
                            fullName = repo.fullName,
                            description = repo.description,
                            defaultBranch = repo.defaultBranch,
                            htmlUrl = repo.htmlUrl,
                            isPrivate = repo.private,
                        ),
                        releases,
                    )
                }
            }
        }.awaitAll().filterNotNull()
            .sortedByDescending { it.latest.publishedAt ?: "" }
        Catalog(login = user.login, avatarUrl = user.avatarUrl, fetchedAt = System.currentTimeMillis(), apps = apps)
    }

    private fun toEntry(repo: RepoInfo, releases: List<GhRelease>): AppEntry? {
        val withApk = releases.filter { !it.draft }.mapNotNull { r ->
            val apk = pickApk(r) ?: return@mapNotNull null
            ReleaseInfo(
                id = r.id,
                tag = r.tagName,
                title = r.name?.takeIf { it.isNotBlank() },
                body = r.body,
                publishedAt = r.publishedAt ?: r.createdAt,
                prerelease = r.prerelease,
                htmlUrl = r.htmlUrl,
                apk = ApkAsset(apk.id, apk.name, apk.size, apk.digest),
            )
        }
        if (withApk.isEmpty()) return null
        val latest = withApk.firstOrNull { !it.prerelease } ?: withApk.first()
        return AppEntry(repo, latest, withApk)
    }

    private fun pickApk(r: GhRelease) = r.assets
        .filter { it.name.endsWith(".apk", ignoreCase = true) }
        .let { list ->
            list.firstOrNull { it.name.contains("universal", true) }
                ?: list.firstOrNull { it.name.contains("arm64", true) }
                ?: list.firstOrNull { !it.name.contains("x86", true) && !it.name.contains("armeabi", true) }
                ?: list.firstOrNull()
        }

    // ---- installed state -------------------------------------------------------------------

    suspend fun refreshInstalled() = withContext(Dispatchers.IO) {
        val apps = _state.value.catalog?.apps ?: return@withContext
        val metaMap = _meta.value
        val userPkgs by lazy { installedApps.userPackages() }
        val result = HashMap<String, InstalledInfo>()
        for (app in apps) {
            val known = when {
                app.repo.fullName.equals(SELF_REPO, ignoreCase = true) -> BuildConfig.APPLICATION_ID
                else -> metaMap[app.key]?.packageName
            }
            if (known != null) {
                installedApps.info(known)?.let { result[app.key] = installedApps.toInstalled(it, guessed = false) }
            } else {
                userPkgs.firstOrNull { InstalledApps.guessMatches(app.repo.name, it.packageName) }
                    ?.let { result[app.key] = installedApps.toInstalled(it, guessed = true) }
            }
        }
        _installed.value = result
    }

    fun status(app: AppEntry, installed: Map<String, InstalledInfo>, meta: Map<String, AppMeta>): AppStatus {
        val inst = installed[app.key] ?: return AppStatus.NotInstalled
        val m = meta[app.key]
        // Most reliable: we have read the versionCode of exactly this release's APK.
        if (m != null && m.assetId == app.latest.apk.id && m.versionCode > 0 && m.packageName == inst.packageName) {
            return if (m.versionCode > inst.versionCode) AppStatus.UpdateAvailable else AppStatus.Installed
        }
        val cmp = inst.versionName?.let { Versions.compare(app.latest.tag, it) }
        return if (cmp != null && cmp > 0) AppStatus.UpdateAvailable else AppStatus.Installed
    }

    fun updates(): List<AppEntry> {
        val apps = _state.value.catalog?.apps ?: return emptyList()
        val inst = _installed.value
        val m = _meta.value
        return apps.filter { status(it, inst, m) == AppStatus.UpdateAvailable }
    }

    suspend fun putMeta(key: String, value: AppMeta) {
        _meta.update { it + (key to value) }
        metaStore.write(_meta.value)
    }

    // ---- README screenshots ----------------------------------------------------------------

    suspend fun screenshots(app: AppEntry): List<String> = withContext(Dispatchers.Default) {
        val md = try {
            gh.readme(app.repo.fullName)
        } catch (e: GhException) {
            return@withContext emptyList()
        }
        ReadmeImages.extract(md, app.repo)
    }

    suspend fun signOut() {
        catalogStore.delete()
        metaStore.delete()
        gh.clearConditionalCache()
        _state.value = CatalogState()
        _meta.value = emptyMap()
        _installed.value = emptyMap()
        cacheLoaded = false
    }

    companion object {
        const val SELF_REPO = "firatnexus/vitrin"
    }
}
