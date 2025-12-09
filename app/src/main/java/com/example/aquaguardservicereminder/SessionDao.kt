package com.example.aquaguardservicereminder

import androidx.room.*

@Dao
interface SessionDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: Session): Long

    @Query("SELECT * FROM Session ORDER BY startTime DESC")
    suspend fun getAllSessions(): List<Session>

    @Query("UPDATE Session SET isStopped = 1, endTime = :endTime WHERE id = :sessionId")
    suspend fun markSessionStopped(sessionId: Long, endTime: Long)

    // ✅ New function: fetch all sessions along with their related tasks
    @Transaction
    @Query("SELECT * FROM Session ORDER BY startTime DESC")
    suspend fun getAllSessionsWithTasks(): List<SessionWithTasks>

    // ✅ New function: rename a specific session
    @Query("UPDATE Session SET name = :newName WHERE id = :id")
    suspend fun updateSessionName(id: Long, newName: String)

    @Query("UPDATE Session SET isStopped = :stopped WHERE id = :sessionId")
    suspend fun updateStoppedStatus(sessionId: Long, stopped: Boolean)

}
