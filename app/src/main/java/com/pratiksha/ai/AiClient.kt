package com.pratiksha.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** API key APK mein nahi hai. Ye sirf apne backend se baat karta hai. */
object AiClient {
    suspend fun ask(message: String): String = withContext(Dispatchers.IO) {
        try {
            val conn = (URL(BuildConfig.AI_BACKEND_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 15_000
                readTimeout = 60_000
                setRequestProperty("Content-Type", "application/json")
            }
            conn.outputStream.use { it.write(JSONObject().put("message", message).toString().toByteArray()) }

            if (conn.responseCode !in 200..299) {
                return@withContext "Server ne error diya (code ${conn.responseCode})."
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            JSONObject(body).optString("reply").ifBlank { "Server se khaali jawab aaya." }
        } catch (e: Exception) {
            "Server se connect nahi ho paaya. Check karo backend chal raha hai ya nahi. (${e.message})"
        }
    }
}
