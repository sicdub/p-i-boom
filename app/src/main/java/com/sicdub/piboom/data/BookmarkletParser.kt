package com.sicdub.piboom.data

import java.net.URLDecoder
import java.nio.charset.StandardCharsets

data class ParsedBookmarklet(
    val cleanedCode: String,
    val wasUrlDecoded: Boolean,
    val warning: String?
)

object BookmarkletParser {

    /**
     * Normalizes user-pasted bookmarklet text:
     * - Trims surrounding whitespace
     * - Strips optional `javascript:` prefix
     * - Safely decodes percent-encoded bookmarklets when detected
     * - Checks basic syntax balance to warn early on truncated pastes
     */
    fun parse(rawInput: String): ParsedBookmarklet {
        var code = rawInput.trim()
        if (code.startsWith("javascript:", ignoreCase = true)) {
            code = code.substring("javascript:".length).trim()
        }

        var decoded = false
        if (looksPercentEncoded(code)) {
            val candidate = runCatching {
                URLDecoder.decode(code.replace("+", "%2B"), StandardCharsets.UTF_8.name())
            }.getOrNull()
            if (!candidate.isNullOrBlank()) {
                code = candidate.trim()
                decoded = true
            }
        }

        val warning = validateBasicBalance(code)
        return ParsedBookmarklet(
            cleanedCode = code,
            wasUrlDecoded = decoded,
            warning = warning
        )
    }

    /**
     * Wraps user-triggered bookmarklet JS in a safe IIFE returning JSON status for Snackbar feedback.
     * Executed strictly on explicit user tap.
     */
    fun wrapForWebViewExecution(rawCode: String): String {
        val parsed = parse(rawCode).cleanedCode
        return """
            (function() {
              try {
                $parsed
                return JSON.stringify({ ok: true });
              } catch (err) {
                return JSON.stringify({ ok: false, error: (err && err.message) ? String(err.message) : String(err) });
              }
            })();
        """.trimIndent()
    }

    private fun looksPercentEncoded(code: String): Boolean {
        val encodedTokens = listOf("%20", "%28", "%29", "%7B", "%7D", "%3B", "%22", "%27")
        val hits = encodedTokens.count { code.contains(it, ignoreCase = true) }
        return hits >= 2
    }

    private fun validateBasicBalance(code: String): String? {
        if (code.isBlank()) return "Bitte füge gültigen JavaScript-Code ein."

        var parenDepth = 0
        var braceDepth = 0
        var bracketDepth = 0
        var inSingle = false
        var inDouble = false
        var inTemplate = false
        var escaped = false

        for (ch in code) {
            if (escaped) {
                escaped = false
                continue
            }
            if (ch == '\\' && (inSingle || inDouble || inTemplate)) {
                escaped = true
                continue
            }
            when {
                inSingle -> if (ch == '\'') inSingle = false
                inDouble -> if (ch == '"') inDouble = false
                inTemplate -> if (ch == '`') inTemplate = false
                else -> when (ch) {
                    '\'' -> inSingle = true
                    '"' -> inDouble = true
                    '`' -> inTemplate = true
                    '(' -> parenDepth++
                    ')' -> parenDepth--
                    '{' -> braceDepth++
                    '}' -> braceDepth--
                    '[' -> bracketDepth++
                    ']' -> bracketDepth--
                }
            }
        }

        return when {
            inSingle || inDouble || inTemplate ->
                "Hinweis: Ein String-Anführungszeichen scheint nicht geschlossen zu sein (evtl. beim Kopieren abgeschnitten)."
            parenDepth != 0 || braceDepth != 0 || bracketDepth != 0 ->
                "Hinweis: Klammern wirken unausgeglichen ((), {}, []) — prüfe, ob der komplette Code kopiert wurde."
            else -> null
        }
    }
}
