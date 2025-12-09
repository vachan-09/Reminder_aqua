package com.example.aquaguardservicereminder

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "session")
data class Session(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0, // changed to Long to match Task.sessionId
    val name: String,
    val startTime: Long,
    val endTime: Long? = null,
    val isStopped: Boolean = false
)
