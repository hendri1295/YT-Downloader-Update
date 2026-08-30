package com.hendri.callblocker.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.hendri.callblocker.data.model.BlockedNumber
import kotlinx.coroutines.flow.Flow

@Dao
interface BlockedNumberDao {

    @Query("SELECT * FROM blocked_numbers ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<BlockedNumber>>

    /**
     * Synchronous read of the currently active rules. Used by the CallScreeningService,
     * which runs off the main thread and needs an immediate answer.
     */
    @Query("SELECT * FROM blocked_numbers WHERE enabled = 1")
    suspend fun getActiveRules(): List<BlockedNumber>

    @Query("SELECT * FROM blocked_numbers")
    suspend fun getAll(): List<BlockedNumber>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(number: BlockedNumber): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(numbers: List<BlockedNumber>)

    @Update
    suspend fun update(number: BlockedNumber)

    @Delete
    suspend fun delete(number: BlockedNumber)

    @Query("DELETE FROM blocked_numbers")
    suspend fun clear()
}
