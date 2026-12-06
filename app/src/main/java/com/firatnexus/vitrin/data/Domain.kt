package com.firatnexus.vitrin.data

import kotlinx.serialization.Serializable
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
    val prerelease: Boolean = false,
    val htmlUrl: String,
    val apk: ApkAsset,
) {
    val publishedInstant: Instant? get() = publishedAt?.let { runCatching { Instant.parse(it) }.getOrNull() }
}

@Serializable
data class AppEntry(
    val repo: RepoInfo,
    val latest: ReleaseInfo,
    /** Every release that ships an APK, newest first (includes [latest]). */
    val releases: List<ReleaseInfo>,
) {
    val key: String get() = repo.fullName
}

@Serializable
data class Catalog(
    val login: String,
    val avatarUrl: String? = null,
    val fetchedAt: Long,
    val apps: List<AppEntry>,
)

/** What Vitrin learned from an APK it downloaded. Persisted per repo. */
@Serializable
data class AppMeta(
    val packageName: String,
    val versionName: String? = null,
    val versionCode: Long = 0,
    val assetId: Long = 0,
    val iconPath: String? = null,
    val accent: Int? = null,
)

data class InstalledInfo(val packageName: String, val versionName: String?, val versionCode: Long, val guessed: Boolean)

enum class AppStatus { NotInstalled, UpdateAvailable, Installed }
