package com.yizhizuo.app

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface CatMetaDao {

    @Query("SELECT * FROM cat_meta WHERE kind = :kind ORDER BY sortOrder ASC")
    suspend fun list(kind: String): List<CatMetaEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(meta: CatMetaEntity)

    @Query("DELETE FROM cat_meta WHERE kind = :kind AND catId = :catId")
    suspend fun delete(kind: String, catId: String)

    @Query("UPDATE cat_meta SET sortOrder = :order WHERE kind = :kind AND catId = :catId")
    suspend fun updateOrder(kind: String, catId: String, order: Int)
}
