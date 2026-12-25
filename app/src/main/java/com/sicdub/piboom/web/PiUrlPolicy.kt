package com.sicdub.piboom.web

import java.net.URI

object PiUrlPolicy {
    const val PONYISLAND_HOST = "ponyisland.net"

    fun isPonyIslandUrl(rawUrl: String?): Boolean {
        if (rawUrl.isNullOrBlank()) return false
        val uri = runCatching { URI(rawUrl.trim()) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase() ?: return false
        if (scheme != "https" && scheme != "http") return false
        val host = uri.host?.lowercase() ?: return false
        return host == PONYISLAND_HOST || host.endsWith(".$PONYISLAND_HOST")
    }

    /**
     * Accepts either a full ponyisland.net URL or a shorthand path like `#!/?src=forum` or `/forum`.
     */
    fun normalizePonyIslandUrl(input: String): String? {
        val trimmed = input.trim()
        if (trimmed.isBlank()) return null
        val candidate = when {
            trimmed.startsWith("https://", ignoreCase = true) ||
                trimmed.startsWith("http://", ignoreCase = true) -> trimmed
            trimmed.startsWith("#") || trimmed.startsWith("?") -> "https://$PONYISLAND_HOST/$trimmed"
            trimmed.startsWith("/") -> "https://$PONYISLAND_HOST$trimmed"
            trimmed.startsWith("ponyisland.net", ignoreCase = true) -> "https://$trimmed"
            else -> "https://$PONYISLAND_HOST/#!/?src=$trimmed"
        }
        return if (isPonyIslandUrl(candidate)) candidate else null
    }

    fun formatDisplayPath(rawUrl: String?): String {
        if (rawUrl.isNullOrBlank()) return PONYISLAND_HOST
        val uri = runCatching { URI(rawUrl) }.getOrNull() ?: return PONYISLAND_HOST
        val fragment = uri.rawFragment
        if (!fragment.isNullOrBlank()) {
            val subMatch = Regex("sub=([a-zA-Z0-9_-]+)").find(fragment)
            if (subMatch != null) {
                return "$PONYISLAND_HOST · ${subMatch.groupValues[1]}"
            }
            val srcMatch = Regex("src=([a-zA-Z0-9_-]+)").find(fragment)
            if (srcMatch != null) {
                return "$PONYISLAND_HOST · ${srcMatch.groupValues[1]}"
            }
        }
        val query = uri.rawQuery
        if (!query.isNullOrBlank()) {
            val srcMatch = Regex("src=([a-zA-Z0-9_-]+)").find(query)
            if (srcMatch != null) {
                return "$PONYISLAND_HOST · ${srcMatch.groupValues[1]}"
            }
        }
        val path = uri.path?.trim('/')
        return if (path.isNullOrBlank()) PONYISLAND_HOST else "$PONYISLAND_HOST/$path"
    }

    /**
     * Extracts `#!/?...` hash fragment when target is an in-SPA ponyisland.net route,
     * allowing instant hash navigation without reloading the SPA shell.
     */
    fun extractSpaHash(targetUrl: String): String? {
        if (!isPonyIslandUrl(targetUrl)) return null
        val hashIdx = targetUrl.indexOf('#')
        if (hashIdx < 0) return null
        val hash = targetUrl.substring(hashIdx)
        return if (hash.startsWith("#!")) hash else null
    }
}
