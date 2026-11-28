package com.pratiksha.ai

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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

private val PanelTop: Color get() = ThemeState.p.bgTop
private val PanelBottom: Color get() = ThemeState.p.bgBottom
private val CardTop: Color get() = ThemeState.p.cardTop
private val CardBottom: Color get() = ThemeState.p.cardBottom
private val Ink: Color get() = ThemeState.p.ink
private val Sub: Color get() = ThemeState.p.sub
private val IconBlue: Color get() = ThemeState.p.icon
private val SelTop: Color get() = ThemeState.p.accentTop
private val SelBottom: Color get() = ThemeState.p.accentBottom
private val DotOrange: Color get() = ThemeState.p.dot

private class MenuEntry(
    val icon: String,
    val label: String,
    val selected: Boolean = false,
    val dot: Boolean = false,
    val action: () -> Unit
)

/** ≡ menu: light 3D panel, Paruu ke sections aur items. */
@Composable
fun MenuScreen(
    onDismiss: () -> Unit,
    onHome: () -> Unit,
    onSettings: () -> Unit,
    onYaadein: () -> Unit
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    val accessibilityOff = PratikshaControl.service == null

    fun soon(name: String) = Toast.makeText(context, "$name jald aayega", Toast.LENGTH_SHORT).show()
    fun openUrl(url: String) {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
    fun openAccessibility() {
        context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    val sections = listOf(
        "HOME" to listOf(
            MenuEntry("⌂", "Home", selected = true) { onHome(); onDismiss() },
            MenuEntry("⌂", "Paruu Home") { onHome(); onDismiss() }
        ),
        "KAAM-KAAJ" to listOf(
            MenuEntry("↗", "Markets") { soon("Markets") },
            MenuEntry("▦", "Marketing") { soon("Marketing") },
            MenuEntry("▤", "Documents") { soon("Documents") },
            MenuEntry("▧", "Meri photos") { soon("Meri photos") },
            MenuEntry("‹›", "Website / Coding") { soon("Website / Coding") },
            MenuEntry("▣", "Terminal") { soon("Terminal") },
            MenuEntry("◈", "Games with Paruu") { soon("Games") },
            MenuEntry("◎", "Browser") { openUrl("https://www.google.com") },
            MenuEntry("⚑", "Accessibility", dot = accessibilityOff) { openAccessibility() }
        ),
        "SYSTEM" to listOf(
            MenuEntry("⚙", "Settings") { onDismiss(); onSettings() },
            MenuEntry("⛨", "Paruu ke rules") { soon("Paruu ke rules") },
            MenuEntry("⇄", "PC ⇄ Phone") { soon("PC ⇄ Phone") }
        ),
        "AUR" to listOf(
            MenuEntry("⊡", "Privacy Policy") { soon("Privacy Policy") },
            MenuEntry("ⓘ", "About") { soon("About") },
            MenuEntry("★", "Upgrade") { soon("Upgrade") },
            MenuEntry("🔔", "Notifications", dot = true) { soon("Notifications") }
        )
    )

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Row(Modifier.fillMaxSize().background(Color(0x66000000))) {
            Column(
                Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(0.80f)
                    .shadow(18.dp, RoundedCornerShape(topEnd = 32.dp, bottomEnd = 32.dp))
                    .clip(RoundedCornerShape(topEnd = 32.dp, bottomEnd = 32.dp))
                    .background(Brush.verticalGradient(listOf(PanelTop, PanelBottom)))
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(58.dp)
                            .shadow(6.dp, RoundedCornerShape(16.dp))
                            .clip(RoundedCornerShape(16.dp))
                            .background(Brush.linearGradient(listOf(Color(0xFFE066B8), Color(0xFF1FD0DE)))),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("P", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text("Paruu", color = Ink, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        Text("by Barku AI", color = Sub, fontSize = 14.sp)
                    }
                }

                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .shadow(4.dp, RoundedCornerShape(18.dp))
                        .clip(RoundedCornerShape(18.dp))
                        .background(CardTop)
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("⌕", color = IconBlue, fontSize = 22.sp)
                    Spacer(Modifier.width(10.dp))
                    TextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        placeholder = { Text("Settings me dhundo", color = Sub) },
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            focusedTextColor = Ink,
                            unfocusedTextColor = Ink,
                            cursorColor = IconBlue
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }

                Column(
                    Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp)
                ) {
                    sections.forEach { (title, entries) ->
                        val shown = entries.filter {
                            query.isBlank() || it.label.contains(query.trim(), ignoreCase = true)
                        }
                        if (shown.isNotEmpty()) {
                            Text(
                                title, color = Sub, fontSize = 13.sp, letterSpacing = 2.sp,
                                modifier = Modifier.padding(top = 18.dp, bottom = 8.dp, start = 4.dp)
                            )
                            shown.forEach { entry ->
                                MenuRow(entry)
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }

                Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0x22000000)))
                Text(
                    "v5.2.67  ·  by Barku AI",
                    color = Sub,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
                )
            }
            Box(Modifier.weight(1f).fillMaxHeight().clickable { onDismiss() })
        }
    }
}

@Composable
private fun MenuRow(entry: MenuEntry) {
    val sel = entry.selected
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
            .shadow(if (sel) 10.dp else 4.dp, RoundedCornerShape(20.dp))
            .clip(RoundedCornerShape(20.dp))
            .background(
                if (sel) Brush.horizontalGradient(listOf(SelTop, SelBottom))
                else Brush.verticalGradient(listOf(CardTop, CardBottom))
            )
            .clickable { entry.action() }
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            entry.icon,
            color = if (sel) Color.White else IconBlue,
            fontSize = 19.sp,
            modifier = Modifier.width(34.dp)
        )
        Text(
            entry.label,
            color = if (sel) Color.White else Ink,
            fontSize = 17.sp,
            fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal,
            modifier = Modifier.weight(1f)
        )
        if (entry.dot) {
            Box(
                Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(DotOrange)
            )
        }
    }
}
