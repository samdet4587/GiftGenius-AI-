package com.example.data.database

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface GiftDao {
    @Query("SELECT * FROM saved_gifts ORDER BY timestamp DESC")
    fun getAllSavedGifts(): Flow<List<SavedGift>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGift(gift: SavedGift)

    @Delete
    suspend fun deleteGift(gift: SavedGift)

    @Query("DELETE FROM saved_gifts WHERE id = :id")
    suspend fun deleteGiftById(id: Long)

    @Query("SELECT EXISTS(SELECT 1 FROM saved_gifts WHERE title = :title LIMIT 1)")
    fun isGiftSaved(title: String): Flow<Boolean>
}

@Dao
interface ReminderDao {
    @Query("SELECT * FROM gift_reminders ORDER BY dateString ASC")
    fun getAllReminders(): Flow<List<GiftReminder>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReminder(reminder: GiftReminder)

    @Delete
    suspend fun deleteReminder(reminder: GiftReminder)

    @Query("DELETE FROM gift_reminders WHERE id = :id")
    suspend fun deleteReminderById(id: Long)
}
