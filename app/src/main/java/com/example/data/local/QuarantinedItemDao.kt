package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface QuarantinedItemDao {
    @Query("SELECT * FROM quarantined_items ORDER BY quarantinedAtMillis DESC")
    fun observeAll(): Flow<List<QuarantinedItemEntity>>

    @Insert
    suspend fun insert(item: QuarantinedItemEntity): Long

    @Delete
    suspend fun delete(item: QuarantinedItemEntity)

    @Query("DELETE FROM quarantined_items WHERE id = :id")
    suspend fun deleteById(id: Long)
}
