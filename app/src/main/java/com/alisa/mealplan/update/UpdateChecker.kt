package com.alisa.mealplan.update

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.alisa.mealplan.BuildConfig
import com.alisa.mealplan.notif.NotifHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File

data class ReleaseInfo(val versionCode: Int, val versionName: String, val apkUrl: String?)

/**
 * Проверка обновлений через GitHub Releases: сравнивает versionCode,
 * скачивает APK и открывает установку поверх (данные Room сохраняются).
 */
object UpdateChecker {
    // TODO: замените OWNER и REPO на ваши логин и имя репозитория
    const val REPO_URL = "https://api.github.com/repos/OWNER/REPO/releases/latest"

    suspend fun check(context: Context): ReleaseInfo? = withContext(Dispatchers.IO) {
        try {
            val client = OkHttpClient()
            val request = Request.Builder().url(REPO_URL).build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext null
                val body = response.body?.string() ?: return@withContext null
                val release = JSONObject(body)
                val tag = release.optString("tag_name", "")
                val versionName = tag.removePrefix("v")
                val versionCode = versionName.filter { it.isDigit() }.toIntOrNull() ?: 0
                if (versionCode <= BuildConfig.VERSION_CODE) return@withContext null
                var apkUrl: String? = null
                val assets = release.optJSONArray("assets")
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val asset = assets.getJSONObject(i)
                        val name = asset.optString("name", "")
                        if (name.endsWith(".apk")) {
                            apkUrl = asset.optString("browser_download_url")
                            break
                        }
                    }
                }
                ReleaseInfo(versionCode, versionName, apkUrl)
            }
        } catch (e: Exception) {
            null
        }
    }

    suspend fun download(context: Context, url: String, versionName: String): File? =
        withContext(Dispatchers.IO) {
            try {
                val dir = File(context.filesDir, "updates").apply { mkdirs() }
                val target = File(dir, "mealplan-$versionName.apk")
                val client = OkHttpClient()
                val request = Request.Builder().url(url).build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@withContext null
                    response.body?.byteStream()?.use { input ->
                        target.outputStream().use { output -> input.copyTo(output) }
                    } ?: return@withContext null
                }
                target
            } catch (e: Exception) {
                null
            }
        }

    fun install(context: Context, apk: File) {
        val uri = FileProvider.getUriForFile(
            context, "com.alisa.mealplan.fileprovider", apk
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
