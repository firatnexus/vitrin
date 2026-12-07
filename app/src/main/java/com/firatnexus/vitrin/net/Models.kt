package com.firatnexus.vitrin.net

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class GhUser(
    val login: String,
    val id: Long,
    @SerialName("avatar_url") val avatarUrl: String? = null,
    val name: String? = null,
    val bio: String? = null,
    val location: String? = null,
    val company: String? = null,
    val blog: String? = null,
    @SerialName("html_url") val htmlUrl: String? = null,
)

@Serializable
data class GhOwner(val login: String, val id: Long)

@Serializable
data class GhRepo(
    val id: Long,
    val name: String,
    @SerialName("full_name") val fullName: String,
    val owner: GhOwner,
    val private: Boolean = false,
    val description: String? = null,
    @SerialName("default_branch") val defaultBranch: String = "main",
    @SerialName("html_url") val htmlUrl: String,
    val archived: Boolean = false,
    val fork: Boolean = false,
)

@Serializable
data class GhAsset(
    val id: Long,
    val name: String,
    val size: Long,
    @SerialName("content_type") val contentType: String? = null,
    @SerialName("browser_download_url") val browserDownloadUrl: String,
    @SerialName("download_count") val downloadCount: Long = 0,
    /** e.g. "sha256:abcd…" — present on assets uploaded after GitHub started exposing digests. */
    val digest: String? = null,
)

@Serializable
data class GhRelease(
    val id: Long,
    @SerialName("tag_name") val tagName: String,
    val name: String? = null,
    val body: String? = null,
    val draft: Boolean = false,
    val prerelease: Boolean = false,
    @SerialName("published_at") val publishedAt: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("html_url") val htmlUrl: String,
    val assets: List<GhAsset> = emptyList(),
)

@Serializable
data class GhTreeItem(val path: String, val type: String, val sha: String, val size: Long? = null)

@Serializable
data class GhTree(val sha: String, val tree: List<GhTreeItem> = emptyList(), val truncated: Boolean = false)
