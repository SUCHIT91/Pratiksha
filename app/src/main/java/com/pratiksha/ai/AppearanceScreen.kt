package com.pratiksha.ai

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/** Appearance: themes, orb style aur text size. */
@Composable
fun AppearanceScreen(onDismiss: () -> Unit) {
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
                ApRound("←", p) { onDismiss() }
                Spacer(Modifier.width(16.dp))
                Text("Appearance", color = p.ink, fontSize = 34.sp, fontWeight = FontWeight.Bold)
            }
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(top = 4.dp)
            ) {
                ApSection("THEME", p)
                Themes.all.forEach { t ->
                    ThemeCard(t, selected = t.id == p.id) { ThemeState.select(context, t.id) }
                }

                ApSection("ORB STYLE", p)
                OrbStyles.forEach { (id, info) ->
                    OrbCard(id, info.first, info.second, selected = OrbPrefs.style == id) {
                        OrbPrefs.select(context, id)
                    }
                }

                ApSection("AUR", p)
                ApItem("Text size", "Chat ka font size, jald aayega", p) { soon("Text size") }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun ThemeCard(t: Palette, selected: Boolean, onClick: () -> Unit) {
    val p = ThemeState.p
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .shadow(if (selected) 10.dp else 5.dp, RoundedCornerShape(24.dp))
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.verticalGradient(listOf(p.cardTop, p.cardBottom)))
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(62.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Brush.verticalGradient(listOf(t.bgTop, t.bgBottom))),
            contentAlignment = Alignment.Center
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(Modifier.size(14.dp).clip(CircleShape).background(t.accentTop))
                Box(Modifier.size(14.dp).clip(CircleShape).background(t.accentBottom))
                Box(Modifier.size(14.dp).clip(CircleShape).background(t.pink))
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(t.name, color = p.ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            Text(t.note, color = p.sub, fontSize = 14.sp, lineHeight = 19.sp)
        }
        if (selected) {
            Text("✓", color = p.highlight, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun OrbCard(id: String, name: String, note: String, selected: Boolean, onClick: () -> Unit) {
    val p = ThemeState.p
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .shadow(if (selected) 10.dp else 5.dp, RoundedCornerShape(24.dp))
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.verticalGradient(listOf(p.cardTop, p.cardBottom)))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(p.bgTop, p.bgBottom))),
            contentAlignment = Alignment.Center
        ) {
            Orb(style = id, modifier = Modifier.size(64.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(name, color = p.ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            Text(note, color = p.sub, fontSize = 14.sp, lineHeight = 19.sp)
        }
        if (selected) {
            Text("✓", color = p.highlight, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ApItem(title: String, sub: String, p: Palette, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .shadow(5.dp, RoundedCornerShape(24.dp))
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.verticalGradient(listOf(p.cardTop, p.cardBottom)))
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = p.ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            Text(sub, color = p.sub, fontSize = 14.sp)
        }
        Text("›", color = p.sub, fontSize = 24.sp)
    }
}

@Composable
private fun ApSection(title: String, p: Palette) {
    Text(
        title, color = p.sub, fontSize = 13.sp, letterSpacing = 2.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 18.dp, bottom = 8.dp, start = 4.dp)
    )
}

@Composable
private fun ApRound(label: String, p: Palette, onClick: () -> Unit) {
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
