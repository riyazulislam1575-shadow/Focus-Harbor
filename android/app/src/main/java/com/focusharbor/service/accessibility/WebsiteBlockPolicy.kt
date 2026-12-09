package com.focusharbor.service.accessibility

import com.focusharbor.data.repository.PrototypeDefaults

sealed interface RedirectUrlValidation {
    data class Valid(val normalizedUrl: String) : RedirectUrlValidation
    data object Invalid : RedirectUrlValidation
}

data class BrowserUrlNodeCandidate(
    val index: Int,
    val className: String?,
    val text: String?,
    val boundsTop: Int,
    val isVisibleToUser: Boolean = true,
)

/**
 * Pure JVM-testable Website Blocker domain matching, redirect URL validation,
 * and browser URL-bar node selection (`02_AppFlow.md` §6, `05_Schema.md` §2.2a).
 */
object WebsiteBlockPolicy {

    private val HOST_REGEX = Regex("^[a-z0-9.-]+\\.[a-z]{2,}$")
    private val PORT_DIGITS_REGEX = Regex("^\\d{1,5}$")

    fun extractHost(urlOrHost: String): String? {
        val trimmed = urlOrHost.trim().lowercase()
        if (trimmed.isEmpty() || trimmed.any { it.isWhitespace() }) return null

        val withoutScheme = if ("://" in trimmed) {
            val scheme = trimmed.substringBefore("://")
            if (scheme != "http" && scheme != "https") return null
            trimmed.substringAfter("://")
        } else {
            val beforeDelimiter = trimmed.substringBefore('/').substringBefore('?').substringBefore('#')
            if (':' in beforeDelimiter) {
                val afterColon = beforeDelimiter.substringAfter(':')
                val hostOrScheme = beforeDelimiter.substringBefore(':')
                if ('@' !in beforeDelimiter && !PORT_DIGITS_REGEX.matches(afterColon) && hostOrScheme.all { it.isLetterOrDigit() || it == '+' || it == '-' || it == '.' }) {
                    // Reject non-HTTP inline schemes such as about:blank, javascript:..., data:...
                    return null
                }
            }
            trimmed
        }

        val authority = withoutScheme
            .substringBefore('/')
            .substringBefore('?')
            .substringBefore('#')
            .substringAfterLast('@')

        val host = if (':' in authority) {
            val portPart = authority.substringAfter(':')
            if (portPart.isNotEmpty() && !PORT_DIGITS_REGEX.matches(portPart)) return null
            authority.substringBefore(':')
        } else {
            authority
        }.trimEnd('.')

        if (host.isEmpty() || !HOST_REGEX.matches(host)) return null
        if (host.startsWith('.') || host.startsWith('-') || ".." in host) return null
        return host
    }

    fun isBlocked(
        urlOrHost: String,
        blockedDomains: Collection<String>,
    ): Boolean {
        if (blockedDomains.isEmpty()) return false
        val host = extractHost(urlOrHost) ?: return false
        for (rawBlocked in blockedDomains) {
            val blocked = extractHost(rawBlocked) ?: continue
            if (host == blocked || host.endsWith(".$blocked")) {
                return true
            }
        }
        return false
    }

    fun validateRedirectUrl(rawInput: String): RedirectUrlValidation {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty() || trimmed.any { it.isWhitespace() }) {
            return RedirectUrlValidation.Invalid
        }
        val lower = trimmed.lowercase()
        val canonical = when {
            lower.startsWith("https://") -> "https://" + trimmed.substring(8)
            lower.startsWith("http://") -> "http://" + trimmed.substring(7)
            else -> return RedirectUrlValidation.Invalid
        }
        val host = extractHost(canonical) ?: return RedirectUrlValidation.Invalid
        if (host.isEmpty()) return RedirectUrlValidation.Invalid
        return RedirectUrlValidation.Valid(canonical)
    }

    fun resolveRedirectUrl(storedUrl: String?): String {
        if (storedUrl.isNullOrBlank()) return PrototypeDefaults.WEBSITE_BLOCKER_REDIRECT_URL
        return when (val result = validateRedirectUrl(storedUrl)) {
            is RedirectUrlValidation.Valid -> result.normalizedUrl
            RedirectUrlValidation.Invalid -> PrototypeDefaults.WEBSITE_BLOCKER_REDIRECT_URL
        }
    }

    /**
     * Selects the URL bar node candidate per Task 2.5 spec:
     * 1. An `EditText` in the top part of the window whose text contains a dot and no space.
     * 2. Fallback: the first visible node whose text starts with `http` or `www` and has no space.
     */
    fun findUrlBarCandidateIndex(
        candidates: List<BrowserUrlNodeCandidate>,
        windowTop: Int,
        windowHeight: Int,
    ): Int? {
        val maxTop = if (windowHeight > 0) {
            windowTop + (windowHeight * 0.35f).toInt()
        } else {
            Int.MAX_VALUE
        }

        val editTextMatch = candidates.firstOrNull { candidate ->
            if (!candidate.isVisibleToUser) return@firstOrNull false
            val cls = candidate.className ?: return@firstOrNull false
            if (!cls.contains("EditText")) return@firstOrNull false
            if (candidate.boundsTop > maxTop) return@firstOrNull false
            val text = candidate.text?.trim() ?: return@firstOrNull false
            text.isNotEmpty() && '.' in text && text.none { it.isWhitespace() }
        }
        if (editTextMatch != null) return editTextMatch.index

        val prefixFallback = candidates.firstOrNull { candidate ->
            if (!candidate.isVisibleToUser) return@firstOrNull false
            val text = candidate.text?.trim() ?: return@firstOrNull false
            if (text.isEmpty() || text.any { it.isWhitespace() }) return@firstOrNull false
            val lower = text.lowercase()
            (lower.startsWith("http://") || lower.startsWith("https://") || lower.startsWith("www.")) &&
                '.' in lower
        }
        return prefixFallback?.index
    }
}
