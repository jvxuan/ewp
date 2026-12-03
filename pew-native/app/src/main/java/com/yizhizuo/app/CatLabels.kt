package com.yizhizuo.app

import android.content.Context
import java.util.Locale

/** 标配分类 ID -> 三语显示名；自定义分类（非标配 ID）原样返回。 */
object CatLabels {

    private val LABELS = mapOf(
        "zh" to mapOf(
            "life" to "生活", "family" to "家庭", "work" to "工作",
            "finance" to "理财", "personal" to "个人", "company" to "公司"
        ),
        "zhTW" to mapOf(
            "life" to "生活", "family" to "家庭", "work" to "工作",
            "finance" to "理財", "personal" to "個人", "company" to "公司"
        ),
        "en" to mapOf(
            "life" to "Life", "family" to "Family", "work" to "Work",
            "finance" to "Finance", "personal" to "Personal", "company" to "Company"
        )
    )

    private fun langKey(context: Context): String {
        val locale: Locale = context.resources.configuration.locale
        if (locale.language == "en") return "en"
        val country = locale.country?.uppercase() ?: ""
        val script = locale.script?.lowercase() ?: ""
        return if (country == "TW" || country == "HK" || country == "MO" || script == "hant") "zhTW" else "zh"
    }

    fun label(context: Context, category: String?): String {
        if (category.isNullOrBlank()) return context.getString(R.string.cat_uncat)
        val map = LABELS[langKey(context)] ?: LABELS["zh"]!!
        return map[category] ?: category
    }
}
