package com.hendri.callblocker.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A record of a call that was actually blocked, shown in the History screen.
 *
 * @param number    the caller number, or empty when it was an unknown/private call.
 * @param reason    a short, human readable explanation ("Prefix 0812", "Unknown caller"...).
 * @param simLabel  which SIM/phone account received the call (dual-SIM support).
 * @param timestamp epoch millis when the call was blocked.
 */
@Entity(tableName = "blocked_call_log")
data class BlockedCallLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val number: String,
    val reason: String,
    val simLabel: String = "",
    val timestamp: Long = System.currentTimeMillis(),
)
