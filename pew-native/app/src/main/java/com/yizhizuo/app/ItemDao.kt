package com.yizhizuo.app

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ItemDao {

    @Query("SELECT * FROM items WHERE deleted = 0 AND kind = :kind ORDER BY pinned DESC, sortOrder ASC, updatedAt DESC")
    fun observeByKind(kind: String): Flow<List<ItemEntity>>

    @Query("SELECT * FROM items WHERE id = :id LIMIT 1")
    suspend fun findById(id: String): ItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: ItemEntity)

    @Query("UPDATE items SET deleted = 1 WHERE id = :id")
    suspend fun softDelete(id: String)

    @Delete
    suspend fun hardDelete(item: ItemEntity)
}
