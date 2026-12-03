package com.yizhizuo.app

import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/** 完成记录保留期：勾选满 30 天后自动移入回收站。 */
const val DONE_RETENTION_DAYS = 30L
private const val TS_PATTERN = "yyyy-MM-dd'T'HH:mm:ss"

class ItemRepository(private val dao: ItemDao, private val metaDao: CatMetaDao) {

    fun observeActive(kind: String): Flow<List<ItemEntity>> = dao.observeActive(kind)

    fun observeTrash(kind: String): Flow<List<ItemEntity>> = dao.observeTrash(kind)

    private fun now(): String =
        SimpleDateFormat(TS_PATTERN, Locale.US).format(Date())

    private fun parse(ts: String?): Date? {
        if (ts.isNullOrBlank()) return null
        return runCatching { SimpleDateFormat(TS_PATTERN, Locale.US).parse(ts) }.getOrNull()
    }

    companion object {
        const val KIND_TODO = "todo"
        const val KIND_NOTE = "note"
        const val KIND_WORK = "work"

        /** 各表标配分类 ID。 */
        fun presetCats(kind: String): List<String> = when (kind) {
            KIND_NOTE -> listOf("personal", "family")
            KIND_WORK -> listOf("personal", "company")
            else -> listOf("life", "family", "work", "finance")
        }
    }

    suspend fun save(
        existing: ItemEntity?,
        kind: String,
        title: String,
        body: String,
        category: String,
        pinned: Boolean
    ): ItemEntity {
        val now = now()
        val cat = category.ifBlank { presetCats(kind).firstOrNull() ?: "" }
        val base = existing ?: ItemEntity(
            id = UUID.randomUUID().toString(),
            kind = kind,
            title = title,
            body = body,
            category = cat,
            createdAt = now,
            updatedAt = now
        )

        val isNew = existing == null
        val all = dao.allActive()
        val hasPin = all.any { it.kind == kind && it.category == cat && it.pinned && !it.done }
        val resolvedPin = if (isNew) (!hasPin || pinned) else pinned

        val updated = base.copy(
            title = title,
            body = body,
            category = cat,
            pinned = resolvedPin,
            updatedAt = now
        )
        dao.upsert(updated)

        // 置顶唯一：同分类仅保留当前条目置顶。
        if (resolvedPin) {
            all.filter { it.kind == kind && it.category == cat && it.id != updated.id }
                .forEach { dao.upsert(it.copy(pinned = false)) }
        }
        return updated
    }

    /** 勾选/取消完成。勾选时记录完成时间；若原本置顶则移交同分类下一个未完成条目。 */
    suspend fun toggleDone(item: ItemEntity, checked: Boolean) {
        val now = now()
        if (checked) {
            val updated = item.copy(done = true, doneAt = now, updatedAt = now)
            dao.upsert(updated)
            if (item.pinned) handoffPin(item)
        } else {
            dao.upsert(item.copy(done = false, doneAt = null, updatedAt = now))
        }
    }

    private suspend fun handoffPin(item: ItemEntity) {
        dao.upsert(item.copy(pinned = false))
        val next = dao.allActive()
            .firstOrNull { it.kind == item.kind && it.category == item.category && !it.done && it.id != item.id }
        next?.let { dao.upsert(it.copy(pinned = true)) }
    }

    /** 完成满 30 天的记录自动移入回收站。 */
    suspend fun pruneExpiredDone() {
        val now = System.currentTimeMillis()
        val cutoff = DONE_RETENTION_DAYS * 24 * 60 * 60 * 1000L
        dao.allActive().forEach { it ->
            if (it.done) {
                val t = parse(it.doneAt)?.time ?: return@forEach
                if (now - t >= cutoff) dao.softDelete(it.id, now())
            }
        }
    }

    suspend fun softDelete(id: String) = dao.softDelete(id, now())

    suspend fun restore(item: ItemEntity) {
        // 恢复时若仍为完成，刷新完成时间重新计保留期。
        dao.restore(item.id, if (item.done) now() else null, now())
    }

    suspend fun hardDelete(item: ItemEntity) = dao.hardDelete(item)

    suspend fun emptyTrash(kind: String) = dao.emptyTrash(kind)

    suspend fun findById(id: String): ItemEntity? = dao.findById(id)

    /** 当前表下已使用过的分类 ID（含自定义），用于编辑器分类选择。 */
    suspend fun existingCategories(kind: String): List<String> =
        dao.allActive().filter { it.kind == kind }.map { it.category }.distinct()

    /** 分类改名：同步当前表内所有记录的分类归属。 */
    suspend fun renameCategory(kind: String, from: String, to: String) {
        dao.allActive().filter { it.kind == kind && it.category == from }
            .forEach { dao.upsert(it.copy(category = to)) }
    }

    /** 删除分类：当前表内记录归入兜底分类。 */
    suspend fun deleteCategory(kind: String, cat: String, fallback: String) {
        dao.allActive().filter { it.kind == kind && it.category == cat }
            .forEach { dao.upsert(it.copy(category = fallback)) }
    }

    /** 分类池（按手动顺序）：元数据未退役项 ∪ 标配 ∪ 记录中已出现的自定义。 */
    suspend fun orderedCatPool(kind: String): List<String> {
        val preset = presetCats(kind)
        val existing = dao.allActive().filter { it.kind == kind }
            .map { it.category }.filter { it.isNotBlank() }.distinct()
        val metas = metaDao.list(kind).filter { !it.retired }
        val ordered = LinkedHashSet<String>()
        metas.sortedBy { it.sortOrder }.forEach { ordered.add(it.catId) }
        preset.forEach { ordered.add(it) }
        existing.forEach { ordered.add(it) }
        return ordered.toList()
    }

    /** 新增自定义分类并落库。 */
    suspend fun addCustomCat(kind: String, name: String) {
        val maxOrder = metaDao.list(kind).maxByOrNull { it.sortOrder }?.sortOrder ?: 0
        metaDao.upsert(CatMetaEntity(kind = kind, catId = name, custom = true, sortOrder = maxOrder + 1))
    }

    /** 分类改名：同步元数据 ID。 */
    suspend fun renameCatMeta(kind: String, from: String, to: String) {
        val meta = metaDao.list(kind).firstOrNull { it.catId == from }
        metaDao.delete(kind, from)
        metaDao.upsert(
            CatMetaEntity(kind = kind, catId = to, custom = meta?.custom ?: false,
                retired = false, sortOrder = meta?.sortOrder ?: 0)
        )
    }

    /** 删除分类元数据；标配退役标记，自定义直接移除。 */
    suspend fun deleteCatMeta(kind: String, cat: String, preset: List<String>) {
        if (cat in preset) {
            metaDao.upsert(CatMetaEntity(kind = kind, catId = cat, custom = false, retired = true))
        } else {
            metaDao.delete(kind, cat)
        }
    }

    /** 分类顺序落库：按传入列表顺序写入 sortOrder。 */
    suspend fun persistCatOrder(kind: String, cats: List<String>) {
        cats.forEachIndexed { i, c -> metaDao.updateOrder(kind, c, i) }
    }

    /** 排序模式：交换相邻两条记录的次序。 */
    suspend fun swapOrder(a: ItemEntity, b: ItemEntity) {
        dao.upsert(a.copy(sortOrder = b.sortOrder))
        dao.upsert(b.copy(sortOrder = a.sortOrder))
    }

    /** 取消排序：按进入前的快照回滚次序。 */
    suspend fun restoreOrder(snapshot: Map<String, Int?>) {
        dao.allActive().forEach { e ->
            if (e.id in snapshot) dao.upsert(e.copy(sortOrder = snapshot[e.id] ?: 0))
        }
    }

    suspend fun trashCount(): Int = dao.trashCount()
}
