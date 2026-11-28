package com.pratiksha.ai

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily

data class Palette(
    val id: String,
    val name: String,
    val note: String,
    val bgTop: Color,
    val bgBottom: Color,
    val cardTop: Color,
    val cardBottom: Color,
    val ink: Color,
    val sub: Color,
    val icon: Color,
    val highlight: Color,
    val accentTop: Color,
    val accentBottom: Color,
    val pink: Color,
    val line: Color,
    val dot: Color
)

private fun pal(
    id: String, name: String, note: String,
    bgTop: Long, bgBottom: Long, cardTop: Long, cardBottom: Long,
    ink: Long, sub: Long, accentTop: Long, accentBottom: Long, pink: Long, line: Long
): Palette {
    val acc = Color(accentTop)
    return Palette(
        id, name, note,
        Color(bgTop), Color(bgBottom), Color(cardTop), Color(cardBottom),
        Color(ink), Color(sub), acc, acc, acc, Color(accentBottom), Color(pink), Color(line), Color(pink)
    )
}

object Themes {
    val all: List<Palette> = listOf(
        pal("claynavy", "Clay Navy", "Gehra navy, neon neela, phoole hue 3D clay tiles.",
            0xFF161E3D, 0xFF0E1430, 0xFF1E2850, 0xFF18214A, 0xFFEEF2FF, 0xFF9AA6C8,
            0xFF3D9BFF, 0xFF2F6FE0, 0xFFFF6FA8, 0x1FFFFFFFL),
        pal("clayday", "Clay Day", "Halka neela-safed, neele items, phoole hue 3D clay tiles.",
            0xFFE6EEF9, 0xFFD8E4F5, 0xFFFFFFFF, 0xFFEEF3FB, 0xFF14233F, 0xFF55688A,
            0xFF6BBBFF, 0xFF3D86F2, 0xFFD9457A, 0x1F14233FL),
        pal("midnight", "Midnight", "Original wala. Shaant, lagbhag kaala neela, ek saaf accent.",
            0xFF0B1020, 0xFF070A16, 0xFF151D35, 0xFF111830, 0xFFE8EEFF, 0xFF8C98BC,
            0xFF5B8CFF, 0xFF4A7BFF, 0xFFFF5C8A, 0x1FFFFFFFL),
        pal("obsidian", "Obsidian", "Neutral grey, ek thanda accent. Sabse simple option.",
            0xFF0C0C0E, 0xFF070708, 0xFF1A1A1F, 0xFF141418, 0xFFEDEDF0, 0xFF8E8E99,
            0xFF8C8CFF, 0xFF6F6FF0, 0xFFFF6B9D, 0x1FFFFFFFL),
        pal("nocturne", "Nocturne", "Gehra indigo aur violet accent. Thoda warm, phir bhi shaant.",
            0xFF120E22, 0xFF0A0716, 0xFF1E1838, 0xFF171230, 0xFFF0EBFF, 0xFFA59AC9,
            0xFFA46BFF, 0xFF7C4DFF, 0xFFFF6BC1, 0x1FFFFFFFL),
        pal("ember", "Ember", "Garam carbon aur amber. High contrast, raat me padhne me aasaan.",
            0xFF120D0A, 0xFF0A0706, 0xFF221A14, 0xFF1B1410, 0xFFFFF3E6, 0xFFB3998A,
            0xFFFFA44A, 0xFFFF8A2B, 0xFFFF6B6B, 0x1FFFFFFFL),
        pal("abyss", "Abyss", "Gehra teal aur cyan. Thanda, clinical, bahut dark.",
            0xFF06100F, 0xFF030A0A, 0xFF0F1F20, 0xFF0B1819, 0xFFE6FFFA, 0xFF7FA6A0,
            0xFF2DD4BF, 0xFF14B8A6, 0xFFFF6F91, 0x1FFFFFFFL),
        pal("rosewood", "Rosewood", "Garam plum aur rose. Dark themes me sabse soft.",
            0xFF1A0D12, 0xFF0E070A, 0xFF2A161D, 0xFF211118, 0xFFFFEEF2, 0xFFC49AA6,
            0xFFFF6F87, 0xFFFF5770, 0xFFFF8FA3, 0x1FFFFFFFL),
        pal("daylight", "Daylight", "Light background. Saari screens dark ke liye bani thi, to kahin kahin kami dikh sakti hai.",
            0xFFF8FAFC, 0xFFEEF2F7, 0xFFFFFFFF, 0xFFF5F7FB, 0xFF0F172A, 0xFF64748B,
            0xFF2563EB, 0xFF1D4ED8, 0xFFDB2777, 0x1F0F172AL)
    )

    fun byId(id: String): Palette = all.firstOrNull { it.id == id } ?: all[1]
}

object ThemeState {
    var id by mutableStateOf("clayday")
    val p: Palette get() = Themes.byId(id)

    fun select(ctx: Context, newId: String) {
        id = newId
        Prefs.set(ctx, "theme", newId)
    }
}

object TextPrefs {
    val fonts = listOf(
        "nunito" to "Nunito", "inter" to "Inter", "system" to "System",
        "serif" to "Serif", "mono" to "Monospace", "hand" to "Handwritten"
    )
    val sizes = listOf(
        Triple("chhota", "Chhota", 0.85f),
        Triple("default", "Default", 1f),
        Triple("bada", "Bada", 1.15f),
        Triple("aurbada", "Aur bada", 1.3f)
    )
    var font by mutableStateOf("nunito")
    var size by mutableStateOf("default")

    val family: FontFamily
        get() = when (font) {
            "serif" -> FontFamily.Serif
            "mono" -> FontFamily.Monospace
            "hand" -> FontFamily.Cursive
            "system" -> FontFamily.Default
            else -> FontFamily.SansSerif
        }

    val scale: Float get() = sizes.firstOrNull { it.first == size }?.third ?: 1f

    fun load(ctx: Context) {
        font = Prefs.get(ctx, "text_font").ifBlank { "nunito" }
        size = Prefs.get(ctx, "text_size").ifBlank { "default" }
    }

    fun saveFont(ctx: Context, v: String) {
        font = v
        Prefs.set(ctx, "text_font", v)
    }

    fun saveSize(ctx: Context, v: String) {
        size = v
        Prefs.set(ctx, "text_size", v)
    }
}

object SurfacePrefs {
    val styles = listOf("flat" to "Flat", "glass" to "Glass", "soft" to "Soft", "clay" to "Clay")
    val corners = listOf("nukeele" to "Nukeele", "halke" to "Halke gol", "gol" to "Gol", "takiye" to "Takiye jaise")
    var style by mutableStateOf("clay")
    var corner by mutableStateOf("gol")

    fun load(ctx: Context) {
        style = Prefs.get(ctx, "surface_style").ifBlank { "clay" }
        corner = Prefs.get(ctx, "surface_corner").ifBlank { "gol" }
    }

    fun saveStyle(ctx: Context, v: String) {
        style = v
        Prefs.set(ctx, "surface_style", v)
    }

    fun saveCorner(ctx: Context, v: String) {
        corner = v
        Prefs.set(ctx, "surface_corner", v)
    }
}
