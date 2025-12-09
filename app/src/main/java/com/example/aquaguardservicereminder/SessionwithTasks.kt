package com.example.aquaguardservicereminder

import androidx.room.Embedded
import androidx.room.Relation

data class SessionWithTasks(
    @Embedded val session: Session,
    @Relation(
        parentColumn = "id",
        entityColumn = "sessionId"
    )
    val tasks: List<Task>
)
