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

    /** Catalog exactly as discovered; [state] holds it adjusted to the pre-release setting. */
    private var raw: Catalog? = null

    private val _includePre = MutableStateFlow(false)
    val includePreFlow: StateFlow<Boolean> = _includePre.asStateFlow()
    val includePre: Boolean get() = _includePre.value

    fun setIncludePre(value: Boolean) {
        if (value == _includePre.value) return
        _includePre.value = value
        raw?.let { r -> _state.update { it.copy(catalog = r.forChannel(value)) } }
    }

    private fun Catalog.forChannel(pre: Boolean) = copy(apps = apps.map { it.forChannel(pre) })
    private var cacheLoaded = false

    suspend fun loadCache() {
        if (cacheLoaded) return
        cacheLoaded = true
        _meta.value = metaStore.read() ?: emptyMap()
        val cached = catalogStore.read()
        if (cached != null) {
            raw = cached
            _state.update { it.copy(catalog = cached.forChannel(includePre), stale = true) }
            refreshInstalled()
        }
    }

    /** Hook for background enrichment (names, icons, package names) after every successful refresh. */
    var onCatalog: ((Catalog) -> Unit)? = null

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
            raw = catalog
            _state.value = CatalogState(catalog = catalog.forChannel(includePre), loading = false, error = null, stale = false)
            refreshInstalled()
            onCatalog?.invoke(catalog.forChannel(includePre))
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
        Catalog(
            login = user.login, avatarUrl = user.avatarUrl,
            profile = Profile(
                name = user.name?.takeIf { it.isNotBlank() }, bio = user.bio?.takeIf { it.isNotBlank() },
                location = user.location?.takeIf { it.isNotBlank() }, company = user.company?.takeIf { it.isNotBlank() },
                blog = user.blog?.takeIf { it.isNotBlank() }, htmlUrl = user.htmlUrl,
            ),
            fetchedAt = System.currentTimeMillis(), apps = apps)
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
                downloads = r.assets.sumOf { it.downloadCount },
            )
        }
        if (withApk.isEmpty()) return null
        val latest = withApk.firstOrNull { !it.isPre } ?: withApk.first()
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

    private val shaCache = JsonFileStore(
        File(context.filesDir, "installed-sha.json"),
        MapSerializer(String.serializer(), String.serializer()),
    )

    /**
     * Installed detection is by package name only (from the release APK's manifest, or the repo's
     * applicationId). Names are never guessed.
     */
    suspend fun refreshInstalled() = withContext(Dispatchers.IO) {
        val apps = _state.value.catalog?.apps ?: return@withContext
        val metaMap = _meta.value
        val result = HashMap<String, InstalledInfo>()
        val shas = (shaCache.read() ?: emptyMap()).toMutableMap()
        var shaChanged = false
        for (app in apps) {
            val pkg = if (app.repo.fullName.equals(SELF_REPO, ignoreCase = true)) BuildConfig.APPLICATION_ID
            else metaMap[app.key]?.packageName ?: continue
            val pi = installedApps.info(pkg) ?: continue
            var info = installedApps.toInstalled(pi)
            val m = metaMap[app.key]
            // Only hash the installed APK when versions alone cannot decide (same versionCode,
            // newer tag). Cached per package + lastUpdateTime, so it's done once per install.
            if (m != null && needsFileCompare(app, info, m)) {
                val cacheKey = "$pkg@${info.lastUpdateTime}"
                val sha = shas[cacheKey] ?: installedApps.sha256(pi)?.also { shas[cacheKey] = it; shaChanged = true }
                info = info.copy(sha256 = sha)
            }
            result[app.key] = info
        }
        if (shaChanged) shaCache.write(shas.entries.toList().takeLast(200).associate { it.key to it.value })
        _installed.value = result
    }

    private fun needsFileCompare(app: AppEntry, inst: InstalledInfo, m: AppMeta): Boolean =
        m.assetId == app.latest.apk.id && m.versionCode > 0 && m.versionCode == inst.versionCode &&
            (Versions.compare(m.versionName, inst.versionName) ?: 0) == 0 &&
            (Versions.compare(app.latest.tag, inst.versionName) ?: 0) > 0 &&
            app.latest.apk.digest != null

    /**
     * Decides Get / Update / Open.
     *
     * Order of evidence (strongest first):
     *  1. Vitrin installed exactly this asset (recorded after a successful install).
     *  2. The release APK's own versionCode vs the installed versionCode.
     *  3. Same versionCode: the APK's versionName vs the installed versionName.
     *  4. Same app version inside the APK but a newer tag: compare the installed file's SHA-256 with
     *     GitHub's digest for the asset. Different file = update ("same version number, new build").
     *  5. APK not inspected yet: release tag vs installed versionName.
     */
    fun verdict(app: AppEntry, installed: Map<String, InstalledInfo>, meta: Map<String, AppMeta>): AppVerdict {
        val inst = installed[app.key] ?: return AppVerdict(AppStatus.NotInstalled, StatusReason.NotInstalled)
        val rel = app.latest
        val m = meta[app.key]
        val upd = { r: StatusReason ->
            if (rel.isPre && !includePre) AppVerdict(AppStatus.Installed, StatusReason.PreIgnored)
            else AppVerdict(AppStatus.UpdateAvailable, r)
        }
        if (m != null && m.installedAssetId == rel.apk.id && m.installedUpdateTime == inst.lastUpdateTime) {
            return AppVerdict(AppStatus.Installed, StatusReason.InstalledByVitrin)
        }
        val tagCmp = Versions.compare(rel.tag, inst.versionName)
        if (m != null && m.assetId == rel.apk.id && m.versionCode > 0) {
            if (m.versionCode > inst.versionCode) return upd(StatusReason.NewerCode)
            if (m.versionCode < inst.versionCode) return AppVerdict(AppStatus.Installed, StatusReason.InstalledNewer)
            val nameCmp = Versions.compare(m.versionName, inst.versionName) ?: 0
            if (nameCmp > 0) return upd(StatusReason.NewerName)
            if (nameCmp < 0) return AppVerdict(AppStatus.Installed, StatusReason.InstalledNewer)
            if (tagCmp != null && tagCmp > 0) {
                val digest = rel.apk.digest?.substringAfter(':')?.lowercase()
                return when {
                    digest != null && inst.sha256 != null && inst.sha256 == digest ->
                        AppVerdict(AppStatus.Installed, StatusReason.SameFile)
                    else -> upd(StatusReason.SameVersionNewBuild)
                }
            }
            return AppVerdict(AppStatus.Installed, StatusReason.UpToDate)
        }
        if (tagCmp != null && tagCmp > 0) return upd(StatusReason.NewerTag)
        return AppVerdict(AppStatus.Installed, if (tagCmp != null && tagCmp < 0) StatusReason.InstalledNewer else StatusReason.UpToDate)
    }

    fun status(app: AppEntry, installed: Map<String, InstalledInfo>, meta: Map<String, AppMeta>): AppStatus =
        verdict(app, installed, meta).status

    fun updates(): List<AppEntry> {
        val apps = _state.value.catalog?.apps ?: return emptyList()
        val inst = _installed.value
        val m = _meta.value
        return apps.filter { status(it, inst, m) == AppStatus.UpdateAvailable }
    }

    private val metaLock = Mutex()

    /** Merges into the stored meta for [key]; never drops fields another source filled in. */
    suspend fun updateMeta(key: String, change: (AppMeta) -> AppMeta) = metaLock.withLock {
        _meta.update { all -> all + (key to change(all[key] ?: AppMeta())) }
        metaStore.write(_meta.value)
    }

    /** Called after a successful system install: remembers which asset is now on the device. */
    suspend fun recordInstalled(key: String, assetId: Long, pkg: String) {
        val pi = withContext(Dispatchers.IO) { installedApps.info(pkg) } ?: return
        updateMeta(key) { it.copy(installedAssetId = assetId, installedUpdateTime = pi.lastUpdateTime) }
    }

    // ---- screenshots ---------------------------------------------------------------------

    lateinit var assets: RepoAssets

    suspend fun screenshots(app: AppEntry): List<File> = assets.screenshots(app)

    /** "Change token": forget only the token's cached responses; the catalog stays until the next refresh. */
    fun forgetConditionalCache() = gh.clearConditionalCache()

    suspend fun profileReadme(login: String): String? = try {
        gh.readme("$login/$login")
    } catch (e: GhException) {
        if (e.error == GhError.NotFound) null else throw e
    }

    suspend fun signOut() {
        catalogStore.delete()
        metaStore.delete()
        gh.clearConditionalCache()
        _state.value = CatalogState()
        _meta.value = emptyMap()
        _installed.value = emptyMap()
        raw = null
        shaCache.delete()
        assets.clear()
        cacheLoaded = false
    }

    companion object {
        const val SELF_REPO = "firatnexus/vitrin"
    }
}
