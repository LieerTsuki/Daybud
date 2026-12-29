package com.example.lifemanager.data.local

import androidx.room.*

@Entity(tableName = "growth_tools")
data class GrowthEntity(@PrimaryKey val id: Int = 1, val content: String)

@Dao
interface GrowthDao {
    @Query("SELECT content FROM growth_tools WHERE id=1")
    suspend fun read(): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(value: GrowthEntity)

    @Query("DELETE FROM growth_tools")
    suspend fun clear()
}
