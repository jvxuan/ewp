package com.yizhizuo.app

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 统一条目实体：todos / notes / workNotes 三表在原生端合并为一张 items 表，
 * 用 [kind] 区分：todo（支付/待办）、note（执行/笔记）、work（工作记录）。
 */
@Entity(tableName = "items")
data class ItemEntity(
    @PrimaryKey val id: String,
    val kind: String,
    val title: String,
    val body: String,
    val category: String,
    val done: Boolean = false,
    val pinned: Boolean = false,
    val sortOrder: Int = 0,
    val createdAt: String,
    val updatedAt: String,
    val deleted: Boolean = false
)
