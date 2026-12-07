package com.firatnexus.vitrin.data

import kotlinx.serialization.Serializable
import com.firatnexus.vitrin.util.Versions
import java.time.Instant

@Serializable
data class RepoInfo(
    val owner: String,
    val name: String,
    val fullName: String,
    val description: String? = null,
    val defaultBranch: String = "main",
    val htmlUrl: String,
    val isPrivate: Boolean = false,
)

@Serializable
data class ApkAsset(
    val id: Long,
    val name: String,
    val size: Long,
    /** "sha256:<hex>" when GitHub exposes it, else null. */
    val digest: String? = null,
)

@Serializable
data class ReleaseInfo(
    val id: Long,
    val tag: String,
    val title: String? = null,
    val body: String? = null,
    val publishedAt: String? = null,
    /** GitHub's "pre-release" checkbox. See [isPre] for the effective value. */
    val prerelease: Boolean = false,
    val htmlUrl: String,
    val apk: ApkAsset,
    /** Sum of download_count over all assets of this release. */
    val downloads: Long = 0,
) {
    val publishedInstant: Instant? get() = publishedAt?.let { runCatching { Instant.parse(it) }.getOrNull() }

    /** Pre-release if GitHub says so OR the tag looks like one (rc, beta, alpha, preview, dev…). */
    val isPre: Boolean get() = prerelease || Versions.isPreTag(tag)
}

@Serializable
data class AppEntry(
    val repo: RepoInfo,
    /** Release Vitrin offers. Newest stable one unless pre-releases are enabled in Settings. */
    val latest: ReleaseInfo,
    /** Every release that ships an APK, newest first (includes [latest]). */
    val releases: List<ReleaseInfo>,
) {
    val key: String get() = repo.fullName

    /** [latest] for the chosen channel. Only-pre-release repos still show their newest pre-release. */
    fun forChannel(includePre: Boolean): AppEntry {
        val pick = if (includePre) releases.first() else releases.firstOrNull { !it.isPre } ?: releases.first()
        return if (pick.id == latest.id) this else copy(latest = pick)
    }
}

@Serializable
data class Catalog(
    val login: String,
    val avatarUrl: String? = null,
    val profile: Profile? = null,
    val fetchedAt: Long,
    val apps: List<AppEntry>,
)

/** Public profile fields from GET /user (shown on the Profile page). */
@Serializable
data class Profile(
    val name: String? = null,
    val bio: String? = null,
    val location: String? = null,
    val company: String? = null,
    val blog: String? = null,
    val htmlUrl: String? = null,
)

/**
 * Everything Vitrin learned about one repository's app. Persisted per repo and only ever merged
 * (never replaced wholesale) so one source can't wipe what another found.
 */
@Serializable
data class AppMeta(
    /** Android package name. From the APK manifest (exact) or the repo's applicationId (fallback). */
    val packageName: String? = null,
    /** "apk" | "gradle" */
    val packageSource: String? = null,
    /** Release asset whose manifest gave [versionName]/[versionCode]. */
    val assetId: Long = 0,
    val versionName: String? = null,
    val versionCode: Long = 0,
    /** android:label of the APK (launcher name) for [assetId]. */
    val apkLabel: String? = null,
    /** First heading of the README. */
    val readmeTitle: String? = null,
    val iconPath: String? = null,
    /** "installed" | "repo" | "apk" */
    val iconSource: String? = null,
    /** What the icon was made from (installed lastUpdateTime, blob sha or asset id) to know when to redo it. */
    val iconStamp: String? = null,
    /** True when the bitmap is a full-bleed square (adaptive icon layers) that Vitrin may clip. */
    val iconFullBleed: Boolean = false,
    val accent: Int? = null,
    /** Asset installed through Vitrin and the package's lastUpdateTime right after that install. */
    val installedAssetId: Long = 0,
    val installedUpdateTime: Long = 0,
)

data class InstalledInfo(
    val packageName: String,
    val versionName: String?,
    val versionCode: Long,
    val label: String?,
    val lastUpdateTime: Long,
    /** SHA-256 of the installed base.apk; only computed when versions alone can't decide. */
    val sha256: String? = null,
)

enum class AppStatus { NotInstalled, UpdateAvailable, Installed }

/** Why Vitrin decided what it decided; shown on the detail screen. */
enum class StatusReason {
    NotInstalled,
    /** Release APK has a higher versionCode. */
    NewerCode,
    /** Same versionCode, but the APK declares a newer versionName. */
    NewerName,
    /** Same app version inside, newer tag and a different file than the installed one. */
    SameVersionNewBuild,
    /** APK not inspected yet; the release tag is newer than the installed versionName. */
    NewerTag,
    /** Installed file is byte-identical to the release asset (SHA-256). */
    SameFile,
    /** Vitrin installed exactly this asset. */
    InstalledByVitrin,
    UpToDate,
    /** Installed version is newer than the release. */
    InstalledNewer,
    /** A newer pre-release exists but pre-releases are not counted. */
    PreIgnored,
}

data class AppVerdict(val status: AppStatus, val reason: StatusReason)

/** Name shown in the UI: installed launcher label → APK label → README title → prettified repo name. */
fun displayName(app: AppEntry, meta: AppMeta?, installed: InstalledInfo?): String =
    installed?.label?.takeIf { it.isNotBlank() && it != installed.packageName }
        ?: meta?.apkLabel?.takeIf { it.isNotBlank() }
        ?: meta?.readmeTitle?.takeIf { it.isNotBlank() }
        ?: prettyRepoName(app.repo.name)

fun prettyRepoName(name: String): String =
    name.replace('-', ' ').replace('_', ' ').trim()
        .replace(Regex("\\s+"), " ")
        .replaceFirstChar { it.titlecase(java.util.Locale.ROOT) }
