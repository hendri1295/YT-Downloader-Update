package com.hendri.callblocker.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.hendri.callblocker.data.model.BlockedCallLog
import kotlinx.coroutines.flow.Flow

@Dao
interface BlockedCallLogDao {

    @Query("SELECT * FROM blocked_call_log ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<BlockedCallLog>>

    @Insert
    suspend fun insert(log: BlockedCallLog)

    @Query("DELETE FROM blocked_call_log")
    suspend fun clear()

    @Query("SELECT * FROM blocked_call_log ORDER BY timestamp DESC LIMIT 1")
    suspend fun latest(): BlockedCallLog?
}
