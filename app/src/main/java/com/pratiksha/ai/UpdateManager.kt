package com.pratiksha.ai

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** Check, auto-download, aur install. Install ke liye ek tap zaroori hai (Android ka rule). */
object UpdateManager {
    private const val API = "https://api.github.com/repos/SUCHIT91/Pratiksha/releases/latest"
    private val main = Handler(Looper.getMainLooper())
    private var checkedOnStart = false
    private var busy = false

    class Info(val tag: String, val code: Int, val apkUrl: String)

    var available by mutableStateOf<Info?>(null)
    var status by mutableStateOf("")
    var percent by mutableStateOf(-1)
    var readyApk by mutableStateOf<File?>(null)

    private fun toast(ctx: Context, msg: String) {
        main.post { Toast.makeText(ctx.applicationContext, msg, Toast.LENGTH_LONG).show() }
    }

    /** App khulne par ek baar chupchaap check. */
    fun checkOnStart(ctx: Context) {
        if (checkedOnStart) return
        checkedOnStart = true
        check(ctx, silent = true)
    }

    /** Menu / Settings ka button. */
    fun checkAndUpdate(ctx: Context) = check(ctx, silent = false)

    private fun check(ctx: Context, silent: Boolean) {
        if (busy) return
        busy = true
        if (!silent) toast(ctx, "Update check ho raha hai...")
        Thread {
            try {
                val conn = (URL(API).openConnection() as HttpURLConnection).apply {
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "Pratiksha/1.0")
                    connectTimeout = 15_000
                    readTimeout = 30_000
                }
                if (conn.responseCode !in 200..299) {
                    if (!silent) toast(ctx, "Update check nahi ho paaya (code ${conn.responseCode})")
                    return@Thread
                }
                val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                val tag = json.getString("tag_name")
                val code = tag.removePrefix("v").toIntOrNull() ?: 0
                val assets = json.getJSONArray("assets")
                var apk: String? = null
                for (i in 0 until assets.length()) {
                    val a = assets.getJSONObject(i)
                    if (a.getString("name").endsWith(".apk")) {
                        apk = a.getString("browser_download_url")
                        break
                    }
                }
                if (code <= BuildConfig.VERSION_CODE || apk == null) {
                    if (!silent) toast(ctx, "Aap already latest version par ho.")
                    return@Thread
                }
                val info = Info(tag, code, apk)
                main.post {
                    available = info
                    readyApk = null
                    status = ""
                }
                download(info)
            } catch (e: Exception) {
                if (!silent) toast(ctx, "Update fail: ${e.message}")
            } finally {
                busy = false
            }
        }.start()
    }

    private fun download(info: Info) {
        try {
            main.post {
                percent = 0
                status = "Naya version ${info.tag} download ho raha hai..."
            }
            val ctx = appContext ?: return
            val dir = File(ctx.cacheDir, "updates").apply { mkdirs() }
            val apk = File(dir, "Pratiksha-update.apk")
            val conn = (URL(info.apkUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 15_000
                readTimeout = 120_000
            }
            val total = conn.contentLengthLong
            var done = 0L
            var lastPct = -1
            conn.inputStream.use { inp ->
                apk.outputStream().use { out ->
                    val buf = ByteArray(16 * 1024)
                    while (true) {
                        val n = inp.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                        done += n
                        if (total > 0) {
                            val pct = (done * 100 / total).toInt()
                            if (pct != lastPct) {
                                lastPct = pct
                                main.post { percent = pct }
                            }
                        }
                    }
                }
            }
            main.post {
                percent = -1
                readyApk = apk
                status = "Download ho gaya. Install karne ke liye dabao."
            }
        } catch (e: Exception) {
            main.post {
                percent = -1
                status = "Download fail: ${e.message}"
            }
        }
    }

    /** Install. Pehli baar Android 'is app se install allow karo' poochhega. */
    fun install(ctx: Context) {
        val apk = readyApk ?: return
        if (!ctx.packageManager.canRequestPackageInstalls()) {
            ctx.startActivity(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${ctx.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            status = "Pehle 'Is app se install allow karo' on karo, phir Install dabao."
            return
        }
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", apk)
        ctx.startActivity(
            Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
    }

    fun dismiss() {
        available = null
        readyApk = null
        status = ""
        percent = -1
    }

    private var appContext: Context? = null
    fun attach(ctx: Context) {
        appContext = ctx.applicationContext
    }
}
