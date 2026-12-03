package com.yizhizuo.app

import androidx.room.Entity

/**
 * 分类元数据：对齐 H5 的 customCats / retired / catOrder 三套独立状态。
 * [custom] true 表示用户自定义分类；[retired] true 表示标配分类被退役隐藏；
 * [sortOrder] 为分类在侧栏/管理列表内的手动顺序。
 */
@Entity(tableName = "cat_meta", primaryKeys = ["kind", "catId"])
data class CatMetaEntity(
    val kind: String,
    val catId: String,
    val custom: Boolean = false,
    val retired: Boolean = false,
    val sortOrder: Int = 0
)
