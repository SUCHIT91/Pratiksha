package com.pratiksha.ai

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@Composable
fun ThemeScreen(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val p = ThemeState.p
    fun soon(name: String) = Toast.makeText(context, "$name jald aayega", Toast.LENGTH_SHORT).show()

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(p.bgTop, p.bgBottom)))
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 10.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TRound("←", p) { onDismiss() }
                Spacer(Modifier.width(16.dp))
                Text("Theme", color = p.ink, fontSize = 34.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                TRound("🔔", p) { soon("Notifications") }
            }
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(top = 8.dp)
            ) {
                TCard(p) {
                    TCardHeader("✦", "Theme", "Har jagah turant lagti hai", p)
                    Themes.all.forEach { t ->
                        ThemeRow(t, selected = t.id == p.id, p = p) { ThemeState.select(context, t.id) }
                    }
                }

                TCard(p) {
                    TCardHeader("✎", "Text", "Font aur size", p)
                    TLabel("Font", p)
                    ChipRow {
                        TextPrefs.fonts.forEach { (id, label) ->
                            Chip(label, TextPrefs.font == id, p) { TextPrefs.saveFont(context, id) }
                        }
                    }
                    TNote("App ke andar. Gol aur mota, clay look ka font.", p)
                    TLabel("Size", p)
                    ChipRow {
                        TextPrefs.sizes.forEach { (id, label, _) ->
                            Chip(label, TextPrefs.size == id, p) { TextPrefs.saveSize(context, id) }
                        }
                    }
                    TNote("Tumhare phone ki apni font-size setting bhi iske upar lagti hai.", p)
                }

                TCard(p) {
                    TCardHeader("◎", "Surfaces", "Cards aur menus kaise dikhte hain", p)
                    TLabel("Style", p)
                    ChipRow {
                        SurfacePrefs.styles.forEach { (id, label) ->
                            Chip(label, SurfacePrefs.style == id, p) { SurfacePrefs.saveStyle(context, id) }
                        }
                    }
                    TNote(styleNote(SurfacePrefs.style), p)
                    TLabel("Corners", p)
                    ChipRow {
                        SurfacePrefs.corners.forEach { (id, label) ->
                            Chip(label, SurfacePrefs.corner == id, p) { SurfacePrefs.saveCorner(context, id) }
                        }
                    }
                    TNote(cornerNote(SurfacePrefs.corner), p)
                }

                TCard(p) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(14.dp).clip(CircleShape).background(p.dot))
                        Spacer(Modifier.width(12.dp))
                        Text(
                            "Orb ke apne colours Appearance mein hain. Yahan ki theme app ko rangti hai; orb wahi palette rakhta hai jiske liye uska style bana tha, jab tak tum wahan badal na do.",
                            color = p.ink, fontSize = 15.sp, lineHeight = 22.sp
                        )
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

private fun styleNote(id: String): String = when (id) {
    "flat" -> "Saaf aur sapat, halki shadow ke saath."
    "glass" -> "Halka paardarshi look, chamakdaar kinare."
    "soft" -> "Narm shadow, halka gol."
    else -> "Mota aur gol, gehri soft shadow ke saath. Sabse bold."
}

private fun cornerNote(id: String): String = when (id) {
    "nukeele" -> "Sidhe aur nukeele kone."
    "halke" -> "Halke gol kone."
    "takiye" -> "Takiye jaise, bahut gol kone."
    else -> "Gol kone, sabse santulit."
}

@Composable
private fun TCard(p: Palette, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .shadow(8.dp, RoundedCornerShape(28.dp))
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.verticalGradient(listOf(p.cardTop, p.cardBottom)))
            .padding(18.dp)
    ) {
        content()
    }
}

@Composable
private fun TCardHeader(icon: String, title: String, sub: String, p: Palette) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(46.dp)
                .shadow(6.dp, RoundedCornerShape(14.dp))
                .clip(RoundedCornerShape(14.dp))
                .background(Brush.verticalGradient(listOf(p.accentTop, p.accentBottom))),
            contentAlignment = Alignment.Center
        ) {
            Text(icon, color = Color.White, fontSize = 20.sp)
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, color = p.ink, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text(sub, color = p.sub, fontSize = 14.sp)
        }
    }
}

@Composable
private fun ThemeRow(t: Palette, selected: Boolean, p: Palette, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .clip(RoundedCornerShape(22.dp))
            .border(1.dp, if (selected) p.accentTop else p.line, RoundedCornerShape(22.dp))
            .background(if (selected) p.accentTop.copy(alpha = 0.12f) else p.cardTop)
            .clickable { onClick() }
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            Modifier
                .width(96.dp)
                .height(40.dp)
                .clip(RoundedCornerShape(50))
                .border(1.dp, p.line, RoundedCornerShape(50))
        ) {
            Box(Modifier.weight(1f).fillMaxHeight().background(t.bgTop))
            Box(Modifier.weight(1f).fillMaxHeight().background(t.cardTop))
            Box(Modifier.weight(1f).fillMaxHeight().background(t.accentTop))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(t.name, color = p.ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            Text(t.note, color = p.sub, fontSize = 14.sp, lineHeight = 19.sp)
        }
        if (selected) {
            Text("✓", color = p.accentTop, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ChipRow(content: @Composable RowScope.() -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

@Composable
private fun Chip(label: String, selected: Boolean, p: Palette, onClick: () -> Unit) {
    Box(
        Modifier
            .padding(end = 8.dp, bottom = 8.dp)
            .shadow(if (selected) 8.dp else 3.dp, RoundedCornerShape(50))
            .clip(RoundedCornerShape(50))
            .background(
                if (selected) Brush.verticalGradient(listOf(p.accentTop, p.accentBottom))
                else Brush.verticalGradient(listOf(p.cardTop, p.cardBottom))
            )
            .clickable { onClick() }
            .padding(horizontal = 18.dp, vertical = 10.dp)
    ) {
        Text(
            label,
            color = if (selected) Color.White else p.ink,
            fontSize = 15.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}

@Composable
private fun TLabel(label: String, p: Palette) {
    Text(
        label, color = p.sub, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 10.dp, bottom = 6.dp, start = 2.dp)
    )
}

@Composable
private fun TNote(text: String, p: Palette) {
    Text(
        text, color = p.sub, fontSize = 13.sp, lineHeight = 18.sp,
        modifier = Modifier.padding(top = 8.dp)
    )
}

@Composable
private fun TRound(label: String, p: Palette, onClick: () -> Unit) {
    Box(
        Modifier
            .size(56.dp)
            .shadow(8.dp, CircleShape)
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(p.cardTop, p.cardBottom)))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = p.ink, fontSize = 22.sp, fontWeight = FontWeight.Bold)
    }
}
