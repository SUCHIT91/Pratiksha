package com.pratiksha.ai

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

private val MenuPink = Color(0xFFFF5C8A)
private val MenuCard = Color(0xFF0A1420)
private val MenuMuted = Color(0xFF7E95A3)

/** ≡ menu: Pratiksha ke sab sections ki list. */
@Composable
fun MenuScreen(
    onDismiss: () -> Unit,
    onHome: () -> Unit,
    onSettings: () -> Unit,
    onYaadein: () -> Unit
) {
    val context = LocalContext.current
    fun soon(name: String) = Toast.makeText(context, "$name jald aayega", Toast.LENGTH_SHORT).show()
    fun openUrl(url: String) {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
    fun openAccessibility() {
        context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier
                .fillMaxSize()
                .background(Color.Black)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Text(
                    "✕", color = Color.White, fontSize = 22.sp,
                    modifier = Modifier.clickable { onDismiss() }.padding(8.dp)
                )
            }
            Row(
                Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFFE066B8), Color(0xFF1FD0DE)))),
                    contentAlignment = Alignment.Center
                ) {
                    Text("P", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(14.dp))
                Column {
                    Text("Pratiksha AI", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                    Text("Personal AI Assistant", color = MenuMuted, fontSize = 15.sp)
                }
            }

            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                MenuSection("HOME")
                MenuRow("⌂", "Home") { onHome(); onDismiss() }
                MenuRow("›", "Pratiksha Home") { onHome(); onDismiss() }

                MenuSection("KAAM-KAAJ")
                MenuRow("›", "Markets") { soon("Markets") }
                MenuRow("›", "Marketing") { soon("Marketing") }
                MenuRow("›", "Documents") { soon("Documents") }
                MenuRow("›", "Meri photos") { soon("Meri photos") }
                MenuRow("›", "Website / Coding") { soon("Website / Coding") }
                MenuRow("◎", "Browser") { openUrl("https://www.google.com") }
                MenuRow("›", "Accessibility") { openAccessibility() }

                MenuSection("ASSISTANT")
                MenuRow("✦", "Sub-agents") { soon("Sub-agents") }
                MenuRow("›", "Skills") { soon("Skills") }
                MenuRow("⚙", "Settings") { onDismiss(); onSettings() }
                MenuRow("▣", "Yaadein") { onDismiss(); onYaadein() }

                Text(
                    "Pratiksha AI • Pink Neon Edition",
                    color = MenuMuted, fontSize = 13.sp,
                    modifier = Modifier.padding(top = 24.dp, bottom = 12.dp)
                )
            }
        }
    }
}

@Composable
private fun MenuSection(title: String) {
    Text(
        title, color = MenuMuted, fontSize = 13.sp, letterSpacing = 2.sp,
        modifier = Modifier.padding(top = 18.dp, bottom = 8.dp, start = 4.dp)
    )
}

@Composable
private fun MenuRow(icon: String, label: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(MenuCard)
            .clickable { onClick() }
            .padding(horizontal = 18.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(icon, color = MenuPink, fontSize = 18.sp, modifier = Modifier.width(34.dp))
        Text(label, color = Color.White, fontSize = 18.sp)
    }
}
