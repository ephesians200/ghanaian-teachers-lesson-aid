package com.prince.ghanaianteacherslessonaid.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
abstract class RecentDao {
    @Query("SELECT * FROM recents ORDER BY lastOpenedAt DESC LIMIT 20")
    abstract fun getRecents(): Flow<List<RecentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertRecent(recent: RecentEntity)

    /** Keeps the table from growing forever: only the 50 most recent documents are kept. */
    @Query("DELETE FROM recents WHERE id NOT IN (SELECT id FROM recents ORDER BY lastOpenedAt DESC LIMIT 50)")
    abstract suspend fun prune()

    @Query("DELETE FROM recents WHERE id = :id")
    abstract suspend fun delete(id: String)

    @Transaction
    open suspend fun touch(id: String) {
        insertRecent(RecentEntity(id = id))
        prune()
    }
}
