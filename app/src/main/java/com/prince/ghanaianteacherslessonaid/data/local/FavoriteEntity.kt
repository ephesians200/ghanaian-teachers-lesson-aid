package com.prince.ghanaianteacherslessonaid.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey
    val id: String,
    val addedAt: Long = System.currentTimeMillis()
)
