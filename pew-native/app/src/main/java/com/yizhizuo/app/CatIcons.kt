package com.yizhizuo.app

object CatIcons {
    fun res(category: String?): Int = when (category) {
        "life" -> R.drawable.ic_cat_life
        "family" -> R.drawable.ic_cat_family
        "work" -> R.drawable.ic_cat_work
        "finance" -> R.drawable.ic_cat_finance
        "personal" -> R.drawable.ic_cat_personal
        "company" -> R.drawable.ic_cat_company
        else -> R.drawable.ic_cat_custom
    }
}
