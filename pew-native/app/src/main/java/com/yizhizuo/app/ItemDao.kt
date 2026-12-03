package com.yizhizuo.app

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ItemDao {

    /** 未删除列表，排序：完成沉底 -> 置顶优先 -> 手动序号 -> 更新时间倒序。 */
    @Query("SELECT * FROM items WHERE deleted = 0 AND kind = :kind ORDER BY done ASC, pinned DESC, sortOrder ASC, updatedAt DESC")
    fun observeActive(kind: String): Flow<List<ItemEntity>>

    /** 回收站（已软删除），按更新时间倒序。 */
    @Query("SELECT * FROM items WHERE deleted = 1 AND kind = :kind ORDER BY updatedAt DESC")
    fun observeTrash(kind: String): Flow<List<ItemEntity>>

    @Query("SELECT * FROM items WHERE id = :id LIMIT 1")
    suspend fun findById(id: String): ItemEntity?

    @Query("SELECT * FROM items WHERE deleted = 0")
    suspend fun allActive(): List<ItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: ItemEntity)

    @Query("UPDATE items SET deleted = 1, updatedAt = :now WHERE id = :id")
    suspend fun softDelete(id: String, now: String)

    @Query("UPDATE items SET deleted = 0, doneAt = :doneAt, updatedAt = :now WHERE id = :id")
    suspend fun restore(id: String, doneAt: String?, now: String)

    @Delete
    suspend fun hardDelete(item: ItemEntity)

    @Query("DELETE FROM items WHERE deleted = 1 AND kind = :kind")
    suspend fun emptyTrash(kind: String)

    @Query("SELECT COUNT(*) FROM items WHERE deleted = 1")
    suspend fun trashCount(): Int

    @Query("SELECT * FROM items")
    suspend fun all(): List<ItemEntity>

    @Query("DELETE FROM items")
    suspend fun clearAll()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<ItemEntity>)
}
