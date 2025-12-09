package com.example.aquaguardservicereminder

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface TaskDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(task: Task): Long

    @Query("SELECT * FROM Task WHERE sessionId = :sessionId ORDER BY timestampMillis ASC")
    suspend fun getTasksForSession(sessionId: Long): List<Task>
}
