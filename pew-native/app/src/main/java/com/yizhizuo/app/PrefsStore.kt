package com.yizhizuo.app

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import java.util.UUID

private val Context.dataStore by preferencesDataStore("pew_prefs")
private val LANG_KEY = stringPreferencesKey("app_lang")
private val NAV_ORDER_KEY = stringPreferencesKey("nav_order")
private val CONSENT_KEY = stringPreferencesKey("consent")
private val ANALYTICS_KEY = stringPreferencesKey("analytics")
private val DID_KEY = stringPreferencesKey("analytics_did")
private val INSTALLED_KEY = stringPreferencesKey("installed")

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

    suspend fun setConsentAgreed(context: Context, agreed: Boolean) {
        context.dataStore.edit { it[CONSENT_KEY] = if (agreed) "agreed" else "" }
    }

    suspend fun hasConsent(context: Context): Boolean {
        return context.dataStore.data.first()[CONSENT_KEY] == "agreed"
    }

    suspend fun setAnalyticsOptedOut(context: Context, off: Boolean) {
        context.dataStore.edit { it[ANALYTICS_KEY] = if (off) "off" else "on" }
    }

    suspend fun analyticsOptedOut(context: Context): Boolean {
        return context.dataStore.data.first()[ANALYTICS_KEY] == "off"
    }

    suspend fun analyticsDid(context: Context): String {
        val prefs = context.dataStore.data.first()
        return prefs[DID_KEY] ?: run {
            val id = "d-" + UUID.randomUUID().toString()
            context.dataStore.edit { it[DID_KEY] = id }
            id
        }
    }

    suspend fun markInstalled(context: Context) {
        context.dataStore.edit { it[INSTALLED_KEY] = "1" }
    }

    suspend fun isInstalled(context: Context): Boolean {
        return context.dataStore.data.first()[INSTALLED_KEY] == "1"
    }
}
