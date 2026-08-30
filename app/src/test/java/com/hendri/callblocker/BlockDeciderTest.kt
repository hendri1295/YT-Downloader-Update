package com.hendri.callblocker

import com.hendri.callblocker.data.model.BlockType
import com.hendri.callblocker.data.model.BlockedNumber
import com.hendri.callblocker.domain.BlockDecider
import com.hendri.callblocker.util.PhoneNumberUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BlockDeciderTest {

    private val decider = BlockDecider()

    private fun rule(number: String, type: BlockType) = BlockedNumber(
        number = number,
        normalized = PhoneNumberUtils.normalize(number),
        type = type,
    )

    @Test
    fun exactNumberIsBlocked() {
        val rules = listOf(rule("081234567890", BlockType.EXACT))
        assertTrue(decider.decide("0812-3456-7890", rules, blockUnknown = false).blocked)
    }

    @Test
    fun nationalMatchesInternationalForm() {
        val rules = listOf(rule("081234567890", BlockType.EXACT))
        assertTrue(decider.decide("+6281234567890", rules, blockUnknown = false).blocked)
    }

    @Test
    fun prefixIsBlocked() {
        val rules = listOf(rule("0812", BlockType.PREFIX))
        assertTrue(decider.decide("081299998888", rules, blockUnknown = false).blocked)
        assertFalse(decider.decide("082199998888", rules, blockUnknown = false).blocked)
    }

    @Test
    fun unknownBlockedOnlyWhenEnabled() {
        assertFalse(decider.decide(null, emptyList(), blockUnknown = false).blocked)
        assertTrue(decider.decide(null, emptyList(), blockUnknown = true).blocked)
        assertTrue(decider.decide("", listOf(rule("", BlockType.UNKNOWN)), blockUnknown = false).blocked)
    }

    @Test
    fun allowedNumberPassesThrough() {
        val rules = listOf(rule("081234567890", BlockType.EXACT))
        val decision = decider.decide("085700001111", rules, blockUnknown = false)
        assertFalse(decision.blocked)
        assertEquals("", decision.reason)
    }
}
