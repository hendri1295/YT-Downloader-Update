package com.hendri.callblocker.util

/**
 * Small, dependency-free helpers for normalising phone numbers so that
 * "+62 812-3456-7890", "0812 3456 7890" and "081234567890" can be compared sensibly.
 */
object PhoneNumberUtils {

    /**
     * Strip everything except digits, keeping a single leading '+' if present.
     * Returns an empty string for null/blank input (an "unknown" caller).
     */
    fun normalize(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        val trimmed = raw.trim()
        val hasPlus = trimmed.startsWith("+")
        val digits = trimmed.filter { it.isDigit() }
        return if (hasPlus) "+$digits" else digits
    }

    /**
     * Compare two numbers ignoring formatting. As a convenience we also treat numbers
     * that share the same trailing digits as equal (so a stored "081234567890" still
     * matches an incoming "+6281234567890"), which covers the common Indonesian
     * national-vs-international format difference.
     */
    fun matchesExact(storedNormalized: String, incomingNormalized: String): Boolean {
        if (storedNormalized.isEmpty() || incomingNormalized.isEmpty()) return false
        if (storedNormalized == incomingNormalized) return true

        val a = storedNormalized.trimStart('+')
        val b = incomingNormalized.trimStart('+')
        if (a == b) return true

        // Match on the last significant digits to bridge national/international forms.
        val shorter = if (a.length <= b.length) a else b
        val longer = if (a.length <= b.length) b else a
        return shorter.length >= 7 && longer.endsWith(shorter)
    }

    /** True when [incomingNormalized] starts with [prefixNormalized]. */
    fun matchesPrefix(prefixNormalized: String, incomingNormalized: String): Boolean {
        if (prefixNormalized.isEmpty() || incomingNormalized.isEmpty()) return false
        val prefix = prefixNormalized.trimStart('+')
        val incoming = incomingNormalized.trimStart('+')
        return incoming.startsWith(prefix)
    }
}
