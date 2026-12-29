package com.leinegod.kjstore.data.settings

object MirrorUrlResolver {
    private val GITHUB_HOST_PREFIXES = listOf(
        "https://github.com/",
        "https://raw.githubusercontent.com/",
        "https://objects.githubusercontent.com/"
    )

    fun normalizePrefix(prefix: String): String {
        val trimmed = prefix.trim()
        if (trimmed.isEmpty()) return ""
        return if (trimmed.endsWith("/") || trimmed.endsWith("=") || trimmed.endsWith("?")) {
            trimmed
        } else {
            "$trimmed/"
        }
    }

    fun resolve(rawUrl: String, mirrorEnabled: Boolean, mirrorPrefix: String): String {
        val url = rawUrl.trim()
        if (!mirrorEnabled || url.isEmpty()) return url

        val normalizedPrefix = normalizePrefix(mirrorPrefix)
        if (normalizedPrefix.isEmpty()) return url

        if (url.startsWith(normalizedPrefix, ignoreCase = true)) {
            return url
        }

        val isGitHubUrl = GITHUB_HOST_PREFIXES.any { url.startsWith(it, ignoreCase = true) }
        return if (isGitHubUrl) {
            normalizedPrefix + url
        } else {
            url
        }
    }
}
