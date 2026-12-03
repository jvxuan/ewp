package com.yizhizuo.app

import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class ItemRepository(private val dao: ItemDao) {

    fun observe(kind: String): Flow<List<ItemEntity>> = dao.observeByKind(kind)

    suspend fun save(
        existing: ItemEntity?,
        kind: String,
        title: String,
        body: String,
        category: String,
        pinned: Boolean
    ): ItemEntity {
        val now = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(Date())
        val base = existing ?: ItemEntity(
            id = UUID.randomUUID().toString(),
            kind = kind,
            title = title,
            body = body,
            category = category,
            createdAt = now,
            updatedAt = now
        )
        val updated = base.copy(
            title = title,
            body = body,
            category = category,
            pinned = pinned,
            updatedAt = now
        )
        dao.upsert(updated)
        return updated
    }

    suspend fun softDelete(id: String) = dao.softDelete(id)

    suspend fun findById(id: String): ItemEntity? = dao.findById(id)
}
