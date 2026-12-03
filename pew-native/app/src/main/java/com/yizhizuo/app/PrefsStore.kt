package com.yizhizuo.app

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

private val Context.dataStore by preferencesDataStore("pew_prefs")
private val LANG_KEY = stringPreferencesKey("app_lang")
private val NAV_ORDER_KEY = stringPreferencesKey("nav_order")

object PrefsStore {

    const val DEFAULT_NAV_ORDER = "todo,note,work"

    suspend fun saveLang(context: Context, lang: String) {
        context.dataStore.edit { it[LANG_KEY] = lang }
    }

    suspend fun loadLang(context: Context): String {
        val prefs = context.dataStore.data.first()
        return prefs[LANG_KEY] ?: LangPrefs.KEY_SYSTEM
    }

    suspend fun saveNavOrder(context: Context, order: List<String>) {
        context.dataStore.edit { it[NAV_ORDER_KEY] = order.joinToString(",") }
    }

    suspend fun loadNavOrder(context: Context): List<String> {
        val prefs = context.dataStore.data.first()
        val raw = prefs[NAV_ORDER_KEY] ?: DEFAULT_NAV_ORDER
        return raw.split(",").filter { it in listOf("todo", "note", "work") }
    }
}
