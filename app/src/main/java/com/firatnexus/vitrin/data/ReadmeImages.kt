package com.firatnexus.vitrin.data

import java.net.URI
import java.net.URLEncoder

/**
 * Picks screenshot-like images from a README. Only images hosted inside the repo itself
 * (relative paths / raw.githubusercontent / github.com blob|raw links) or GitHub user-attachments
 * are used; external hosts (shields.io, etc.) and SVG badges are ignored. Nothing is invented:
 * if nothing qualifies the gallery shows an empty state.
 */
object ReadmeImages {
    private val mdImage = Regex("""!\[([^\]]*)]\(\s*<?([^)\s>]+)>?(?:\s+"[^"]*")?\s*\)""")
    private val htmlImg = Regex("""<img\b[^>]*?\bsrc\s*=\s*["']([^"']+)["'][^>]*>""", RegexOption.IGNORE_CASE)
    private val htmlAlt = Regex("""\balt\s*=\s*["']([^"']*)["']""", RegexOption.IGNORE_CASE)
    private val rasterExt = setOf("png", "jpg", "jpeg", "webp", "gif")
    private val skipWords = listOf("badge", "shield", "logo", "icon", "banner", "avatar", "sponsor", "button")

    fun extract(markdown: String, repo: RepoInfo): List<String> {
        val found = mutableListOf<Pair<String, String>>() // url, alt
        mdImage.findAll(markdown).forEach { found += it.groupValues[2] to it.groupValues[1] }
        htmlImg.findAll(markdown).forEach { m ->
            val alt = htmlAlt.find(m.value)?.groupValues?.get(1).orEmpty()
            found += m.groupValues[1] to alt
        }
        return found.asSequence()
            .filter { (url, alt) ->
                val hay = (url + " " + alt).lowercase()
                skipWords.none { hay.contains(it) }
            }
            .mapNotNull { (url, _) -> resolve(url.trim(), repo) }
            .distinct()
            .take(12)
            .toList()
    }

    private fun ext(path: String) = path.substringBefore('?').substringAfterLast('.', "").lowercase()

    private fun contentsUrl(repo: RepoInfo, path: String, ref: String): String {
        val clean = path.trimStart('/').split('/').joinToString("/") {
            URLEncoder.encode(java.net.URLDecoder.decode(it, "UTF-8"), "UTF-8").replace("+", "%20")
        }
        return "https://api.github.com/repos/${repo.fullName}/contents/$clean?ref=${URLEncoder.encode(ref, "UTF-8")}"
    }

    fun resolve(url: String, repo: RepoInfo): String? {
        if (url.startsWith("data:")) return null
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            // Relative path inside the repo -> authenticated contents API (works for private repos).
            val path = url.removePrefix("./").substringBefore('#')
            if (ext(path) !in rasterExt) return null
            return contentsUrl(repo, path.substringBefore('?'), repo.defaultBranch)
        }
        val uri = runCatching { URI(url) }.getOrNull() ?: return null
        val host = uri.host?.lowercase() ?: return null
        val segs = uri.path.trim('/').split('/')
        return when {
            host == "raw.githubusercontent.com" && segs.size >= 4 -> {
                val full = "${segs[0]}/${segs[1]}"
                if (!full.equals(repo.fullName, true) || ext(uri.path) !in rasterExt) null
                else contentsUrl(repo, segs.drop(3).joinToString("/"), segs[2])
            }
            host == "github.com" && segs.size >= 5 && (segs[2] == "blob" || segs[2] == "raw") -> {
                val full = "${segs[0]}/${segs[1]}"
                if (!full.equals(repo.fullName, true) || ext(uri.path) !in rasterExt) null
                else contentsUrl(repo, segs.drop(4).joinToString("/"), segs[3])
            }
            // Images pasted into GitHub's editor (no extension in the URL).
            host == "github.com" && uri.path.startsWith("/user-attachments/assets/") -> url.replace("http://", "https://")
            host.endsWith("githubusercontent.com") && ext(uri.path) in rasterExt -> url.replace("http://", "https://")
            else -> null
        }
    }
}
