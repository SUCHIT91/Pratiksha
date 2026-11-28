package com.pratiksha.ai

import android.content.Context
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Orb ka chuna hua style. Phone mein save hota hai. */
object OrbPrefs {
    var style by mutableStateOf("glass")

    fun select(ctx: Context, id: String) {
        style = id
        Prefs.set(ctx, "orb", id)
    }
}

/** id to (naam to tafseel) */
val OrbStyles: List<Pair<String, Pair<String, String>>> = listOf(
    "glass" to ("3D Glass" to "Chamakdaar 3D sphere, glow ke saath"),
    "plasma" to ("Plasma" to "Ghoomta hua rang ka pravah"),
    "liquid" to ("Liquid" to "Behta hua blob, awaaz par lehrata hai"),
    "neon" to ("Neon Rings" to "Glowing rings jo pulse karte hain"),
    "crystal" to ("Crystal" to "Facets wala premium crystal"),
    "aurora" to ("Aurora" to "Rangon ki roshni jo orb ke andar ghoomti hai")
)

private fun DrawScope.glint(c: Offset, r: Float) {
    val hl = c + Offset(-r * 0.35f, -r * 0.4f)
    drawCircle(
        brush = Brush.radialGradient(listOf(Color.White.copy(alpha = 0.85f), Color.Transparent), center = hl, radius = r * 0.5f),
        radius = r * 0.5f,
        center = hl
    )
}

/** Live orb: Paruu sun rahi ho to tez dhadkega, bol rahi ho to aur zyada. */
@Composable
fun Orb(style: String, modifier: Modifier = Modifier) {
    val p = ThemeState.p
    val inf = rememberInfiniteTransition(label = "orb")
    val t by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(6000, easing = LinearEasing), RepeatMode.Restart),
        label = "t"
    )
    val speaking = AppState.speaking
    val listening = AppState.listening
    val amp = if (speaking) 0.07f else if (listening) 0.035f else 0.012f
    val rate = if (speaking) 4f else if (listening) 2f else 1f

    Canvas(modifier) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val ph = t * 2f * PI.toFloat()
        val beat = sin(ph * rate)
        val r = size.minDimension / 2f * 0.72f * (1f + amp * beat)

        drawCircle(
            brush = Brush.radialGradient(listOf(p.accentTop.copy(alpha = 0.45f), Color.Transparent), center = c, radius = r * 1.5f),
            radius = r * 1.5f,
            center = c
        )

        when (style) {
            "plasma" -> {
                rotate(degrees = t * 360f, pivot = c) {
                    drawCircle(
                        brush = Brush.sweepGradient(listOf(p.accentTop, p.pink, p.highlight, p.accentTop), center = c),
                        radius = r,
                        center = c
                    )
                }
                glint(c, r)
            }
            "liquid" -> {
                val path = Path()
                val steps = 72
                for (i in 0..steps) {
                    val a = 2f * PI.toFloat() * i / steps
                    val rad = r * (1f + 0.06f * sin(3f * a + ph) + 0.04f * cos(5f * a - ph * 2f))
                    val x = c.x + cos(a) * rad
                    val y = c.y + sin(a) * rad
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
                drawPath(
                    path,
                    brush = Brush.linearGradient(
                        listOf(p.accentTop, p.pink),
                        start = Offset(c.x - r, c.y - r),
                        end = Offset(c.x + r, c.y + r)
                    )
                )
                glint(c, r)
            }
            "neon" -> {
                drawCircle(
                    brush = Brush.radialGradient(listOf(p.accentTop, p.accentBottom, Color(0xFF020710)), center = c, radius = r * 0.4f),
                    radius = r * 0.4f,
                    center = c
                )
                for (k in 0..2) {
                    val rr = r * (0.6f + 0.2f * k) * (1f + 0.03f * sin(ph + k))
                    val col = if (k == 1) p.pink else p.accentTop
                    drawCircle(
                        color = col.copy(alpha = 0.95f - 0.25f * k),
                        radius = rr,
                        center = c,
                        style = Stroke(width = r * 0.06f)
                    )
                }
            }
            "crystal" -> {
                for (i in 0 until 6) {
                    val a1 = ph * 0.2f + i * PI.toFloat() / 3f
                    val a2 = a1 + PI.toFloat() / 3f
                    val tri = Path().apply {
                        moveTo(c.x, c.y)
                        lineTo(c.x + cos(a1) * r, c.y + sin(a1) * r)
                        lineTo(c.x + cos(a2) * r, c.y + sin(a2) * r)
                        close()
                    }
                    val col = if (i % 2 == 0) p.accentTop else p.pink
                    drawPath(tri, color = col.copy(alpha = 0.35f + 0.3f * abs(sin(ph + i))))
                }
                glint(c, r)
            }
            "aurora" -> {
                clipPath(Path().apply { addOval(Rect(c - Offset(r, r), Size(r * 2f, r * 2f))) }) {
                    drawCircle(color = p.bgBottom, radius = r, center = c)
                    val cols = listOf(p.accentTop, p.pink, p.highlight)
                    for (k in 0..2) {
                        val ang = ph + k * 2f * PI.toFloat() / 3f
                        val cc = c + Offset(cos(ang) * r * 0.4f, sin(ang) * r * 0.4f)
                        drawCircle(
                            brush = Brush.radialGradient(listOf(cols[k].copy(alpha = 0.95f), Color.Transparent), center = cc, radius = r * 0.95f),
                            radius = r * 0.95f,
                            center = cc
                        )
                    }
                }
            }
            else -> {
                drawCircle(
                    brush = Brush.radialGradient(listOf(p.highlight, p.accentBottom, Color(0xFF020710)), center = c, radius = r),
                    radius = r,
                    center = c
                )
                glint(c, r)
            }
        }
    }
}
