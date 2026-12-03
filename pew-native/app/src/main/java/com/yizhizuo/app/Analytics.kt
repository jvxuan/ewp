package com.yizhizuo.app

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.UUID

/** 匿名使用统计：仅上报 did/event/app_version/os/browser/screen/lang，不含任何条目文字。 */
object Analytics {

    private const val STATS_URL = "https://shldimmblqotgiluyhex.supabase.co"
    private const val STATS_KEY = "sb_publishable__QN_48AMvnZsUk8DJZ9U6A_mtl9pUgB"

    fun track(context: Context, event: String) {
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                if (PrefsStore.analyticsOptedOut(context)) return@runCatching
                val did = PrefsStore.analyticsDid(context)
                val env = JSONObject().apply {
                    put("os", "Android")
                    put("browser", "native")
                    val dm = context.resources.displayMetrics
                    put("screen", "${dm.widthPixels}x${dm.heightPixels}")
                    put("lang", Locale.getDefault().language)
                }
                val row = JSONObject().apply {
                    put("did", did)
                    put("event", event)
                    put("app_version", App.versionName(context))
                    put("os", env.getString("os"))
                    put("browser", env.getString("browser"))
                    put("screen", env.getString("screen"))
                    put("lang", env.getString("lang"))
                }
                post(row)
            }
        }
    }

    private suspend fun post(row: JSONObject) = withContext(Dispatchers.IO) {
        val conn = (URL("$STATS_URL/rest/v1/pew_events").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            setRequestProperty("apikey", STATS_KEY)
            setRequestProperty("Authorization", "Bearer $STATS_KEY")
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Prefer", "return=minimal")
            doOutput = true
            connectTimeout = 8000
            readTimeout = 8000
        }
        conn.outputStream.use { it.write(row.toString().toByteArray()) }
        conn.responseCode
        conn.disconnect()
    }
}
