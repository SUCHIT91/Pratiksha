package com.pratiksha.ai

import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.core.content.FileProvider
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** GitHub ki latest release se naya APK download karke installer kholta hai. */
object UpdateManager {
    private const val API = "https://api.github.com/repos/SUCHIT91/Pratiksha/releases/latest"
    private val main = Handler(Looper.getMainLooper())

    private fun toast(ctx: Context, msg: String) {
        main.post { Toast.makeText(ctx.applicationContext, msg, Toast.LENGTH_LONG).show() }
    }

    fun checkAndUpdate(ctx: Context) {
        toast(ctx, "Update check ho raha hai...")
        Thread {
            try {
                val conn = (URL(API).openConnection() as HttpURLConnection).apply {
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "Pratiksha/1.0")
                    connectTimeout = 15_000
                    readTimeout = 30_000
                }
                if (conn.responseCode !in 200..299) {
                    toast(ctx, "Update check nahi ho paaya (code ${conn.responseCode})")
                    return@Thread
                }
                val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                val tag = json.getString("tag_name")
                val latest = tag.removePrefix("v").toIntOrNull() ?: 0
                if (latest <= BuildConfig.VERSION_CODE) {
                    toast(ctx, "Aap already latest version par ho.")
                    return@Thread
                }
                val assets = json.getJSONArray("assets")
                if (assets.length() == 0) {
                    toast(ctx, "Naye version ki APK file nahi mili.")
                    return@Thread
                }
                val url = assets.getJSONObject(0).getString("browser_download_url")
                toast(ctx, "Naya version $tag mil gaya, download ho raha hai...")

                val dir = File(ctx.cacheDir, "updates").apply { mkdirs() }
                val apk = File(dir, "Pratiksha-update.apk")
                val dl = (URL(url).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = true
                    connectTimeout = 15_000
                    readTimeout = 120_000
                }
                dl.inputStream.use { inp -> apk.outputStream().use { inp.copyTo(it) } }
                main.post { install(ctx, apk) }
            } catch (e: Exception) {
                toast(ctx, "Update fail: ${e.message}")
            }
        }.start()
    }

    private fun install(ctx: Context, apk: File) {
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", apk)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        ctx.startActivity(intent)
    }
}
