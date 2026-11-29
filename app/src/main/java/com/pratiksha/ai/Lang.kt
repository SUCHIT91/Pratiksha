package com.pratiksha.ai

import android.content.Context
import java.util.Locale

/** Bhasha: Auto, Hindi, English ya Marathi. Phone mein save hoti hai. */
object Lang {
    const val AUTO = "auto"

    val options: List<Pair<String, String>> = listOf(
        AUTO to "Auto (jo bolo usi bhasha mein)",
        "hi" to "Hindi",
        "en" to "English",
        "mr" to "Marathi"
    )

    fun get(ctx: Context): String = Prefs.get(ctx, "lang").ifBlank { AUTO }

    fun set(ctx: Context, v: String) = Prefs.set(ctx, "lang", v)

    /** AI ke system prompt mein jodne wali bhasha ki hidayat. */
    fun rule(ctx: Context): String = when (get(ctx)) {
        "hi" -> "\n\nIMPORTANT: Hamesha sirf Hindi (Devanagari) mein jawab do, chahe user kisi bhi bhasha mein likhe."
        "en" -> "\n\nIMPORTANT: Hamesha sirf English mein jawab do, chahe user kisi bhi bhasha mein likhe."
        "mr" -> "\n\nIMPORTANT: Hamesha sirf Marathi (Devanagari) mein jawab do, chahe user kisi bhi bhasha mein likhe."
        else -> "\n\nIMPORTANT: User jis bhasha mein likhe (Hindi, English ya Marathi), usi bhasha mein jawab do. " +
            "Hindi aur Marathi dono Devanagari mein hoti hain, to user ke shabdon se pehchano. " +
            "Agar mix ho to user ki zyada wali bhasha chuno."
    }

    /** Speech recognition (mic) ka language tag. */
    fun micTag(ctx: Context): String = when (get(ctx)) {
        "en" -> "en-IN"
        "mr" -> "mr-IN"
        else -> "hi-IN"
    }

    /** Android awaaz ke liye locale. */
    fun ttsLocale(ctx: Context, text: String): Locale {
        val lang = get(ctx).let { if (it == AUTO) guess(text) else it }
        return when (lang) {
            "en" -> Locale("en", "IN")
            "mr" -> Locale("mr", "IN")
            else -> Locale("hi", "IN")
        }
    }

    private val marathiMarkers = listOf(
        "आहे", "आहेत", "आहात", "आहेस", "आहोत", "तुम्ही", "मला", "माझ", "तुझ", "सांग", "नाहीये"
    )

    /** Text se bhasha ka andaaza. Latin script ho to English, Devanagari ho to Marathi ya Hindi. */
    fun guess(text: String): String {
        val devanagari = text.any { it in '\u0900'..'\u097F' }
        if (!devanagari) return "en"
        return if (marathiMarkers.any { text.contains(it) }) "mr" else "hi"
    }
}
