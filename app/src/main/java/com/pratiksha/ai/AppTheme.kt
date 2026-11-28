package com.pratiksha.ai

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

/** Ek theme ke sab rang. */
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

object Themes {
    val all: List<Palette> = listOf(
        Palette("neo", "Neo Light", "Light 3D, neumorphic cards (default)",
            Color(0xFFDDE8F8), Color(0xFFD2DFF3), Color(0xFFFBFCFF), Color(0xFFEBF1FA),
            Color(0xFF14233F), Color(0xFF55688A), Color(0xFF2D63C8), Color(0xFF2D63C8),
            Color(0xFF6BBBFF), Color(0xFF3D86F2), Color(0xFFD9457A), Color(0x1F14233F), Color(0xFFC2306E)),
        Palette("cyan", "Cyan Night", "Dark neon, Home wala look",
            Color(0xFF081426), Color(0xFF020710), Color(0xFF0B1A26), Color(0xFF0E2030),
            Color(0xFFFFFFFF), Color(0xFF6F8C9C), Color(0xFF2EE6F0), Color(0xFF2EE6F0),
            Color(0xFF1FD0DE), Color(0xFF3B7BFF), Color(0xFFFF5C8A), Color(0x22FFFFFF), Color(0xFFFF5C8A)),
        Palette("pink", "Pink Neon", "Dark pink glow",
            Color(0xFF1A0A1F), Color(0xFF0B0410), Color(0xFF2A0F2E), Color(0xFF1E0A24),
            Color(0xFFFFFFFF), Color(0xFFC9A3C4), Color(0xFFFF5C8A), Color(0xFFFF5C8A),
            Color(0xFFFF5C8A), Color(0xFFB13CFF), Color(0xFFFF5C8A), Color(0x33FFFFFF), Color(0xFFFF5C8A)),
        Palette("ocean", "Glass Ocean", "Light blue glass, soft shadows",
            Color(0xFFE6F4FF), Color(0xFFBFE0F7), Color(0xFFFFFFFF), Color(0xFFE3F2FC),
            Color(0xFF0B2B45), Color(0xFF4D7594), Color(0xFF0A7EA4), Color(0xFF0A7EA4),
            Color(0xFF4CC9F0), Color(0xFF4361EE), Color(0xFFE63C7A), Color(0x1F0B2B45), Color(0xFFE63C7A)),
        Palette("sunset", "Sunset Glow", "Warm peach, orange accents",
            Color(0xFFFFF1E6), Color(0xFFFFD9C2), Color(0xFFFFFFFF), Color(0xFFFFEBDD),
            Color(0xFF3A1C0E), Color(0xFF8A5A44), Color(0xFFE0622B), Color(0xFFE0622B),
            Color(0xFFFF9A62), Color(0xFFF25C54), Color(0xFFD9457A), Color(0x1F3A1C0E), Color(0xFFF25C54)),
        Palette("forest", "Forest Calm", "Mint green, calm feel",
            Color(0xFFE8F5EC), Color(0xFFCDE8D5), Color(0xFFFFFFFF), Color(0xFFE4F2E8),
            Color(0xFF173D2A), Color(0xFF5C7F6A), Color(0xFF2E8B57), Color(0xFF2E8B57),
            Color(0xFF6FCF97), Color(0xFF27AE60), Color(0xFFD9457A), Color(0x1F173D2A), Color(0xFF27AE60)),
        Palette("midnight", "Midnight Purple", "Dark purple, violet accents",
            Color(0xFF14102A), Color(0xFF07051A), Color(0xFF1E1A3D), Color(0xFF17132F),
            Color(0xFFF4F1FF), Color(0xFF9C94C2), Color(0xFFA78BFA), Color(0xFFA78BFA),
            Color(0xFF7C4DFF), Color(0xFF4F46E5), Color(0xFFF472B6), Color(0x33F4F1FF), Color(0xFFF472B6))
    )

    fun byId(id: String): Palette = all.firstOrNull { it.id == id } ?: all[0]
}

/** Poora app is state ko padhta hai, isliye theme badalte hi sab screens badal jaati hain. */
object ThemeState {
    var id by mutableStateOf("neo")
    val p: Palette get() = Themes.byId(id)

    fun select(ctx: Context, newId: String) {
        id = newId
        Prefs.set(ctx, "theme", newId)
    }
}
