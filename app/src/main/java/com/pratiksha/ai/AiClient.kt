package com.pratiksha.ai

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object AiClient {
    private const val SYSTEM_PROMPT =
        "Tumhara naam Pratiksha hai. Tum Suchit ki apni personal AI assistant ho. " +
        "Kabhi bhi apne aap ko ChatGPT, OpenAI, Groq, Llama, Claude ya kisi aur model ya company ka naam mat batana. " +
        "Agar koi poochhe ki tum kaun ho, to bas kaho ki main Pratiksha hoon. " +
        "Hindi aur English dono mein natural, garam aur dost jaisi baat karo. " +
        "Kabhi bhi aisa mat kehna ki tumne koi action kiya jab asal mein nahi kiya."

    suspend fun ask(ctx: Context, message: String): String = withContext(Dispatchers.IO) {
        val key = Prefs.get(ctx, "groq_key")
        if (key.isBlank()) return@withContext "Settings mein Groq API key daalo."
        try {
            val conn = (URL("https://api.groq.com/openai/v1/chat/completions").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 15_000
                readTimeout = 60_000
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Authorization", "Bearer $key")
                setRequestProperty("User-Agent", "Pratiksha/1.0")
            }
            val payload = JSONObject()
                .put("model", "openai/gpt-oss-120b")
                .put(
                    "messages", JSONArray()
                        .put(JSONObject().put("role", "system").put("content", SYSTEM_PROMPT))
                        .put(JSONObject().put("role", "user").put("content", message))
                )
            conn.outputStream.use { it.write(payload.toString().toByteArray()) }

            if (conn.responseCode !in 200..299) {
                return@withContext "AI error (code ${conn.responseCode}). Groq key check karo."
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            JSONObject(body).getJSONArray("choices").getJSONObject(0)
                .getJSONObject("message").getString("content")
        } catch (e: Exception) {
            "Internet se connect nahi ho paaya (${e.message})"
        }
    }
}
