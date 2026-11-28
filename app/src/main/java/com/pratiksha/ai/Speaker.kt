package com.pratiksha.ai

import android.content.Context
import android.media.MediaPlayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

object Speaker {
    private var player: MediaPlayer? = null

    /** null = sab theek, string = error message */
    suspend fun speak(ctx: Context, text: String): String? {
        val key = Prefs.get(ctx, "eleven_key")
        val voice = Prefs.get(ctx, "eleven_voice")
        if (key.isBlank() || voice.isBlank()) return "Settings mein ElevenLabs key aur Palak M ki Voice ID daalo."

        val result: Pair<File?, String?> = withContext(Dispatchers.IO) {
            try {
                val conn = (URL("https://api.elevenlabs.io/v1/text-to-speech/$voice").openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    doOutput = true
                    connectTimeout = 15_000
                    readTimeout = 60_000
                    setRequestProperty("xi-api-key", key)
                    setRequestProperty("Content-Type", "application/json")
                    setRequestProperty("Accept", "audio/mpeg")
                }
                val body = JSONObject()
                    .put("text", text)
                    .put("model_id", "eleven_multilingual_v2")
                conn.outputStream.use { it.write(body.toString().toByteArray()) }

                if (conn.responseCode !in 200..299) {
                    return@withContext Pair(null, "Awaaz error (code ${conn.responseCode}). Key ya Voice ID check karo.")
                }
                val file = File(ctx.cacheDir, "pratiksha.mp3")
                conn.inputStream.use { inp -> file.outputStream().use { inp.copyTo(it) } }
                Pair(file, null)
            } catch (e: Exception) {
                Pair(null, "Awaaz connect nahi hui (${e.message})")
            }
        }

        val error = result.second
        if (error != null) return error
        withContext(Dispatchers.Main) { play(result.first!!.absolutePath) }
        return null
    }

    private fun play(path: String) {
        try {
            player?.release()
            player = MediaPlayer().apply {
                setDataSource(path)
                prepare()
                start()
            }
        } catch (_: Exception) {
        }
    }
}
