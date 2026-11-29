package com.pratiksha.ai

import android.content.Context
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/** Google Cloud Text-to-Speech: natural Neural2/WaveNet voices. */
object CloudVoice {
    private const val ENDPOINT = "https://texttospeech.googleapis.com/v1/text:synthesize"

    fun available(ctx: Context): Boolean = Prefs.get(ctx, "gcp_key").isNotBlank()

    private fun voiceFor(ctx: Context, text: String): Pair<String, String> {
        val lang = Lang.get(ctx).let { if (it == Lang.AUTO) Lang.guess(text) else it }
        return when (lang) {
            "en" -> "en-IN" to "en-IN-Neural2-A"
            "mr" -> "mr-IN" to "mr-IN-Wavenet-A"
            else -> "hi-IN" to "hi-IN-Neural2-A"
        }
    }

    private fun cacheFile(ctx: Context, key: String): File {
        val dir = File(ctx.cacheDir, "cloud").apply { mkdirs() }
        val hash = MessageDigest.getInstance("SHA-256").digest(key.toByteArray())
            .joinToString("") { "%02x".format(it) }.take(32)
        return File(dir, "$hash.mp3")
    }

    /** null = chal gaya, string = error (tab Speaker purana rasta chalata hai). */
    suspend fun speak(ctx: Context, text: String): String? = withContext(Dispatchers.IO) {
        try {
            val (langCode, voiceName) = voiceFor(ctx, text)
            val file = cacheFile(ctx, "$voiceName|$text")
            if (!file.exists() || file.length() < 100) {
                val conn = (URL(ENDPOINT).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    doOutput = true
                    connectTimeout = 15_000
                    readTimeout = 60_000
                    setRequestProperty("Content-Type", "application/json")
                    setRequestProperty("x-goog-api-key", Prefs.get(ctx, "gcp_key"))
                }
                val body = JSONObject()
                    .put("input", JSONObject().put("text", text))
                    .put("voice", JSONObject().put("languageCode", langCode).put("name", voiceName))
                    .put("audioConfig", JSONObject().put("audioEncoding", "MP3").put("speakingRate", 1.0).put("pitch", 0.0))
                conn.outputStream.use { it.write(body.toString().toByteArray()) }
                if (conn.responseCode !in 200..299) {
                    return@withContext "Google awaaz error (code ${conn.responseCode})"
                }
                val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                file.writeBytes(Base64.decode(json.getString("audioContent"), Base64.DEFAULT))
            }
            withContext(Dispatchers.Main) { Speaker.play(file.absolutePath) }
            null
        } catch (e: Exception) {
            "Google awaaz connect nahi hui (${e.message})"
        }
    }
}
