package com.hendri.callblocker.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A single blocking rule stored in the local Room database.
 *
 * @param number     the raw number / prefix the user typed. Empty for [BlockType.UNKNOWN].
 * @param normalized  digits-only form used for fast matching (see PhoneNumberUtils).
 * @param type        what kind of match this rule performs.
 * @param label       optional human friendly note ("Spam telemarketing", etc.).
 * @param enabled     lets the user keep a rule but temporarily switch it off.
 * @param createdAt   epoch millis, used for sorting.
 */
@Entity(tableName = "blocked_numbers")
data class BlockedNumber(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val number: String,
    val normalized: String,
    val type: BlockType,
    val label: String = "",
    val enabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
)
