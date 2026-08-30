package com.hendri.callblocker.data.model

/**
 * The kind of rule a [BlockedNumber] represents.
 *
 * - [EXACT]   : block a single, fully specified number (after normalisation).
 * - [PREFIX]  : block every number that starts with the given digits (e.g. "0812").
 * - [UNKNOWN] : block calls that carry no caller ID (private / withheld / unknown).
 */
enum class BlockType {
    EXACT,
    PREFIX,
    UNKNOWN;

    companion object {
        fun fromName(name: String?): BlockType =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: EXACT
    }
}
