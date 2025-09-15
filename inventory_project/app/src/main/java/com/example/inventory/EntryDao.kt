package com.example.inventory

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface EntryDao {
    @Insert
    suspend fun insert(entry: Entry): Long

    @Query("SELECT * FROM entries ORDER BY timestamp DESC")
    fun allEntries(): Flow<List<Entry>>

    @Query("SELECT * FROM entries WHERE timestamp BETWEEN :start AND :end ORDER BY timestamp ASC")
    suspend fun entriesBetween(start: Long, end: Long): List<Entry>
}
