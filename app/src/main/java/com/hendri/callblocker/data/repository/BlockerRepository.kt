package com.hendri.callblocker.data.repository

import com.hendri.callblocker.data.local.BlockedCallLogDao
import com.hendri.callblocker.data.local.BlockedNumberDao
import com.hendri.callblocker.data.model.BlockType
import com.hendri.callblocker.data.model.BlockedCallLog
import com.hendri.callblocker.data.model.BlockedNumber
import com.hendri.callblocker.util.PhoneNumberUtils
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject

/**
 * Single source of truth for blocking rules and the blocked-call history.
 * The rest of the app (ViewModels + CallScreeningService) only talks to this class.
 */
class BlockerRepository(
    private val numberDao: BlockedNumberDao,
    private val logDao: BlockedCallLogDao,
) {
    val blockedNumbers: Flow<List<BlockedNumber>> = numberDao.observeAll()
    val blockedCalls: Flow<List<BlockedCallLog>> = logDao.observeAll()

    suspend fun activeRules(): List<BlockedNumber> = numberDao.getActiveRules()

    /** Add a rule, normalising the number first. UNKNOWN rules carry no number. */
    suspend fun addRule(number: String, type: BlockType, label: String = ""): Long {
        val cleaned = if (type == BlockType.UNKNOWN) "" else number.trim()
        val entity = BlockedNumber(
            number = cleaned,
            normalized = PhoneNumberUtils.normalize(cleaned),
            type = type,
            label = label.trim(),
        )
        return numberDao.insert(entity)
    }

    suspend fun update(rule: BlockedNumber) = numberDao.update(rule)

    suspend fun toggle(rule: BlockedNumber, enabled: Boolean) =
        numberDao.update(rule.copy(enabled = enabled))

    suspend fun delete(rule: BlockedNumber) = numberDao.delete(rule)

    suspend fun logBlockedCall(number: String, reason: String, simLabel: String) {
        logDao.insert(BlockedCallLog(number = number, reason = reason, simLabel = simLabel))
    }

    suspend fun clearHistory() = logDao.clear()

    suspend fun latestBlocked(): BlockedCallLog? = logDao.latest()

    // --- Export / Import ------------------------------------------------------

    /** Serialise every rule to a JSON string the user can back up / share. */
    suspend fun exportToJson(): String {
        val array = JSONArray()
        numberDao.getAll().forEach { rule ->
            array.put(
                JSONObject().apply {
                    put("number", rule.number)
                    put("type", rule.type.name)
                    put("label", rule.label)
                    put("enabled", rule.enabled)
                }
            )
        }
        return JSONObject().apply {
            put("version", 1)
            put("rules", array)
        }.toString(2)
    }

    /** Import rules from a JSON string previously produced by [exportToJson]. */
    suspend fun importFromJson(json: String): Int {
        val root = JSONObject(json)
        val array = root.optJSONArray("rules") ?: JSONArray()
        val rules = ArrayList<BlockedNumber>(array.length())
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            val number = obj.optString("number")
            val type = BlockType.fromName(obj.optString("type"))
            rules.add(
                BlockedNumber(
                    number = number,
                    normalized = PhoneNumberUtils.normalize(number),
                    type = type,
                    label = obj.optString("label"),
                    enabled = obj.optBoolean("enabled", true),
                )
            )
        }
        numberDao.insertAll(rules)
        return rules.size
    }
}
