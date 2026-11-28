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
import androidx.compose.runtime.*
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

private val AdvBgTop: Color get() = ThemeState.p.bgTop
private val AdvBgBottom: Color get() = ThemeState.p.bgBottom
private val AdvCardTop: Color get() = ThemeState.p.cardTop
private val AdvCardBottom: Color get() = ThemeState.p.cardBottom
private val AdvInk: Color get() = ThemeState.p.ink
private val AdvSub: Color get() = ThemeState.p.sub
private val AdvIcon: Color get() = ThemeState.p.icon
private val AdvLine: Color get() = ThemeState.p.line

private class AdvItem(val icon: String, val title: String, val sub: String, val action: () -> Unit)
private class AdvGroup(val title: String, val items: List<AdvItem>)

/** Advanced: Settings ke andar. Jo features abhi nahi bane, unpar "jald aayega" dikhega. */
@Composable
fun AdvancedScreen(onDismiss: () -> Unit) {
    var showAppearance by remember { mutableStateOf(false) }
    var showTheme by remember { mutableStateOf(false) }
    val context = LocalContext.current
    fun soon(name: String) = Toast.makeText(context, "$name jald aayega", Toast.LENGTH_SHORT).show()
    fun appInfo() {
        context.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + context.packageName))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    val groups = listOf(
        AdvGroup("LOOK AUR FEEL", listOf(
            AdvItem("✦", "Theme", "Colours, font, text size aur corners") { showTheme = true },
            AdvItem("♥", "Appearance", "Orb style, colour aur size") { showAppearance = true },
            AdvItem("✧", "Behaviour", "Floating orb, echo guard, boot pe start") { soon("Behaviour") },
            AdvItem("✎", "Typing", "Editors mein insaan jaisi speed se typing") { soon("Typing") }
        )),
        AdvGroup("SAFETY AUR ACCESS", listOf(
            AdvItem("⛨", "Voice Guardian", "Sirf tumhari awaaz ka jawab de") { soon("Voice Guardian") },
            AdvItem("☺", "Chehre", "Chehra pehchanne ka feature abhi band hai, privacy ke liye") { soon("Chehre") },
            AdvItem("!", "Emergency SOS", "Contacts, siren aur kya bheja jaata hai") { soon("Emergency SOS") },
            AdvItem("✋", "Touch Guard", "Tum door ho tab phone pe nazar rakhe") { soon("Touch Guard") },
            AdvItem("🔒", "Screen lock", "Phone lock karna, unlock nahi") { soon("Screen lock") },
            AdvItem("⛨", "Permissions", "Paruu ke features ke liye zaroori access do") { appInfo() }
        )),
        AdvGroup("SYSTEM", listOf(
            AdvItem("📣", "Event triggers", "Wo khud se kya batati hai") { soon("Event triggers") }
        ))
    )

    if (showTheme) ThemeScreen(onDismiss = { showTheme = false })
    if (showAppearance) AppearanceScreen(onDismiss = { showAppearance = false })

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(AdvBgTop, AdvBgBottom)))
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 10.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                AdvRoundBtn("←") { onDismiss() }
                Spacer(Modifier.width(16.dp))
                Text("Advanced", color = AdvInk, fontSize = 34.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                AdvRoundBtn("🔔") { soon("Notifications") }
            }
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(top = 4.dp)
            ) {
                groups.forEach { g ->
                    Text(
                        g.title, color = AdvSub, fontSize = 13.sp, letterSpacing = 2.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 18.dp, bottom = 8.dp, start = 4.dp)
                    )
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .shadow(6.dp, RoundedCornerShape(26.dp))
                            .clip(RoundedCornerShape(26.dp))
                            .background(Brush.verticalGradient(listOf(AdvCardTop, AdvCardBottom)))
                    ) {
                        g.items.forEachIndexed { i, item ->
                            AdvRow(item)
                            if (i < g.items.size - 1) {
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(start = 76.dp)
                                        .height(1.dp)
                                        .background(AdvLine)
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun AdvRow(item: AdvItem) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 14.dp)
            .clickable { item.action() },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(46.dp)
                .shadow(3.dp, RoundedCornerShape(14.dp))
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White),
            contentAlignment = Alignment.Center
        ) {
            Text(item.icon, color = AdvIcon, fontSize = 20.sp)
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(item.title, color = AdvInk, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            Text(item.sub, color = AdvSub, fontSize = 14.sp, lineHeight = 19.sp)
        }
        Text("›", color = AdvSub, fontSize = 24.sp)
    }
}

@Composable
private fun AdvRoundBtn(label: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(56.dp)
            .shadow(8.dp, CircleShape)
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(AdvCardTop, AdvCardBottom)))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = AdvInk, fontSize = 22.sp, fontWeight = FontWeight.Bold)
    }
}
