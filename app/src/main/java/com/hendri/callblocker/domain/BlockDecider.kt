package com.hendri.callblocker.domain

import com.hendri.callblocker.data.model.BlockType
import com.hendri.callblocker.data.model.BlockedNumber
import com.hendri.callblocker.util.PhoneNumberUtils

/** The outcome of evaluating an incoming call against the user's rules. */
data class BlockDecision(
    val blocked: Boolean,
    val reason: String = "",
)

/**
 * Pure, side-effect-free blocking logic. Kept separate from Android APIs so it can be
 * unit-tested on the JVM (see BlockDeciderTest) and reused by the CallScreeningService.
 */
class BlockDecider {

    /**
     * @param incomingRaw  the raw incoming number (may be null/blank => unknown caller).
     * @param rules        the currently enabled blocking rules.
     * @param blockUnknown master toggle: block callers with no caller ID.
     */
    fun decide(
        incomingRaw: String?,
        rules: List<BlockedNumber>,
        blockUnknown: Boolean,
    ): BlockDecision {
        val incoming = PhoneNumberUtils.normalize(incomingRaw)
        val isUnknown = incoming.isEmpty()

        if (isUnknown) {
            val hasUnknownRule = rules.any { it.type == BlockType.UNKNOWN }
            return if (blockUnknown || hasUnknownRule) {
                BlockDecision(true, "Unknown / private number")
            } else {
                BlockDecision(false)
            }
        }

        for (rule in rules) {
            when (rule.type) {
                BlockType.EXACT ->
                    if (PhoneNumberUtils.matchesExact(rule.normalized, incoming)) {
                        return BlockDecision(true, "Blocked number ${rule.number}")
                    }

                BlockType.PREFIX ->
                    if (PhoneNumberUtils.matchesPrefix(rule.normalized, incoming)) {
                        return BlockDecision(true, "Prefix ${rule.number}")
                    }

                BlockType.UNKNOWN -> Unit // only relevant for unknown callers, handled above
            }
        }
        return BlockDecision(false)
    }
}
