package com.example.spendtracker.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.spendtracker.data.local.entity.TagEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TagDao {
    @Query("SELECT * FROM tags")
    fun getAllTags(): Flow<List<TagEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTag(tag: TagEntity): Long

    @Update
    suspend fun updateTag(tag: TagEntity)

    @Delete
    suspend fun deleteTag(tag: TagEntity)
    
    // Get tags with transaction counts for current month
    @Query("""
        SELECT t.name as tagName, COUNT(DISTINCT ttc.transactionId) as count
        FROM tags t
        LEFT JOIN transaction_tag_cross_ref ttc ON t.id = ttc.tagId
        LEFT JOIN transactions tr ON ttc.transactionId = tr.id
        WHERE tr.status = 'CONFIRMED'
        AND strftime('%Y-%m', tr.timestamp/1000, 'unixepoch', 'localtime') = :month
        GROUP BY t.id, t.name
        HAVING count > 0
        ORDER BY count DESC
    """)
    fun getMonthlyTagsWithCount(month: String): Flow<List<TagWithCount>>
}

data class TagWithCount(
    val tagName: String,
    val count: Int
)
