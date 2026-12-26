package com.alisa.mealplan.data

import org.json.JSONObject
import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.security.MessageDigest

/**
 * Локальное меню + синхронизация из GitHub без переустановки приложения.
 * Приоритет: filesDir/menu_data.json (обновлённый) -> assets/menu_data.json.
 */
object MenuRepository {
    // TODO: замените OWNER и REPO на ваши логин и имя репозитория
    const val RAW_URL =
        "https://raw.githubusercontent.com/OWNER/REPO/main/app/src/main/assets/menu_data.json"

    private const val LOCAL_FILE = "menu_data.json"
    private const val KEY_MENU_HASH = "menu_hash"

    fun loadAll(context: Context): List<DayMenu> {
        val updated = context.filesDir.resolve(LOCAL_FILE)
        val text = if (updated.exists()) updated.readText()
        else context.assets.open("menu_data.json").bufferedReader().use { it.readText() }
        return MenuParser.parse(text)
    }

    fun currentVersion(context: Context): Int =
        Prefs.get(context).getInt("menu_version", 1)

    /** Скачивает свежее меню из репозитория. Возвращает true, если оно новое. */
    suspend fun syncFromGithub(context: Context): Boolean = withContext(Dispatchers.IO) {
        try {
            val client = OkHttpClient()
            val request = Request.Builder().url(RAW_URL).build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext false
                val body = response.body?.string() ?: return@withContext false
                if (MenuParser.parse(body).isEmpty()) return@withContext false
                val hash = sha256(body)
                val prefs = Prefs.get(context)
                if (hash == prefs.getString(KEY_MENU_HASH, null)) return@withContext false
                context.filesDir.resolve(LOCAL_FILE).writeText(body)
                prefs.edit().putString(KEY_MENU_HASH, hash)
                    .putInt("menu_version", JSONObject(body).optInt("version", 1)).commit()
                true
            }
        } catch (e: Exception) {
            false
        }
    }

    private fun sha256(text: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(text.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }
}
