package com.prince.ghanaianteacherslessonaid.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "recents")
data class RecentEntity(
    @PrimaryKey
    val id: String,
    val lastOpenedAt: Long = System.currentTimeMillis()
)
