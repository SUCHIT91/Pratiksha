package com.pratiksha.ai

import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

private val SBgTop: Color get() = ThemeState.p.bgTop
private val SBgBottom: Color get() = ThemeState.p.bgBottom
private val SCardTop: Color get() = ThemeState.p.cardTop
private val SCardBottom: Color get() = ThemeState.p.cardBottom
private val SInk: Color get() = ThemeState.p.ink
private val SSub: Color get() = ThemeState.p.sub
private val SIcon: Color get() = ThemeState.p.icon
private val SLine: Color get() = ThemeState.p.line
private val SBtnTop: Color get() = ThemeState.p.accentTop
private val SBtnBottom: Color get() = ThemeState.p.accentBottom

private class SItem(val icon: String, val title: String, val sub: String, val action: () -> Unit)
private class SGroup(val title: String, val items: List<SItem>)

/** Settings: light 3D theme, screenshot jaisi sections. */
@Composable
fun SettingsScreen(voiceOn: Boolean, onVoice: (Boolean) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var showPersonal by remember { mutableStateOf(false) }
    var showVoice by remember { mutableStateOf(false) }
    var showAdvanced by remember { mutableStateOf(false) }
    var showLang by remember { mutableStateOf(false) }

    fun soon(name: String) = Toast.makeText(context, "$name jald aayega", Toast.LENGTH_SHORT).show()
    fun accessibility() {
        context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    val groups = listOf(
        SGroup("ACCOUNT", listOf(
            SItem("◉", "Personal", "Tumhara naam, Gemini aur YouTube keys") { showPersonal = true }
        )),
        SGroup("ASSISTANT", listOf(
            SItem("♪", "Paruu", "Persona, bhasha") { soon("Persona") },
            SItem("🔊", "Voice engine", "Awaaz on/off aur voice chuno") { showVoice = true },
            SItem("🌐", "Bhasha", "Hindi, English ya Marathi, ya Auto") { showLang = true },
            SItem("✪", "Skills", "Installed playbooks aur online skill store") { soon("Skills") },
            SItem("✦", "Sub-agents", "Coding models aur background agents") { soon("Sub-agents") }
        )),
        SGroup("KAAM AUR MESSAGES", listOf(
            SItem("✉", "Email", "Paruu tumhare address se mail bhej sake") { soon("Email") },
            SItem("💬", "Messages aur WhatsApp", "Message alerts, auto-reply, groups aur reports") { soon("Messages") },
            SItem("⇪", "Social media", "Handle, caption ka andaaz, daily story, scheduled posts") { soon("Social media") }
        )),
        SGroup("JUDE HUE ACCOUNTS", listOf(
            SItem("⬡", "Connectors", "GitHub, Notion, Telegram aur bhi") { soon("Connectors") }
        )),
        SGroup("PRIVACY", listOf(
            SItem("🔒", "App Lock & Privacy", "Paruu ko PIN ya fingerprint se lock karo") { soon("App Lock") }
        )),
        SGroup("YAADEIN AUR DATA", listOf(
            SItem("☁", "Backup", "Apni yaadein aur chats export aur restore karo") { soon("Backup") }
        )),
        SGroup("SYSTEM", listOf(
            SItem("⚙", "Advanced", "Behaviour, safety, permissions") { showAdvanced = true },
            SItem("⟳", "Update check karo", "GitHub se naya version dhoondho") { UpdateManager.checkAndUpdate(context) },
            SItem("🧩", "Optional", "Extra integrations, jaise Maps / Places") { soon("Optional") },
            SItem("⚡", "Battery saver", "Paruu chalte waqt battery kam kharch ho") { soon("Battery saver") }
        ))
    )

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(SBgTop, SBgBottom)))
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 10.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                SRoundBtn("←") { onDismiss() }
                Spacer(Modifier.width(16.dp))
                Text("Settings", color = SInk, fontSize = 34.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                SRoundBtn("🔔") { soon("Notifications") }
            }

            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp)
                    .shadow(6.dp, RoundedCornerShape(24.dp))
                    .clip(RoundedCornerShape(24.dp))
                    .background(SCardTop)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("⌕", color = SIcon, fontSize = 22.sp)
                Spacer(Modifier.width(10.dp))
                TextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    placeholder = { Text("Settings me dhundo", color = SSub) },
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        focusedTextColor = SInk,
                        unfocusedTextColor = SInk,
                        cursorColor = SIcon
                    ),
                    modifier = Modifier.weight(1f)
                )
            }

            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(top = 4.dp)
            ) {
                groups.forEach { g ->
                    val q = query.trim()
                    val shown = g.items.filter {
                        q.isBlank() || it.title.contains(q, ignoreCase = true) || it.sub.contains(q, ignoreCase = true)
                    }
                    if (shown.isNotEmpty()) {
                        Text(
                            g.title, color = SSub, fontSize = 13.sp, letterSpacing = 2.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 18.dp, bottom = 8.dp, start = 4.dp)
                        )
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .shadow(6.dp, RoundedCornerShape(26.dp))
                                .clip(RoundedCornerShape(26.dp))
                                .background(Brush.verticalGradient(listOf(SCardTop, SCardBottom)))
                        ) {
                            shown.forEachIndexed { i, item ->
                                SRow(item)
                                if (i < shown.size - 1) {
                                    Box(
                                        Modifier
                                            .fillMaxWidth()
                                            .padding(start = 76.dp)
                                            .height(1.dp)
                                            .background(SLine)
                                    )
                                }
                            }
                        }
                    }
                }
                Text(
                    "Paruu v${BuildConfig.VERSION_NAME}",
                    color = SSub, fontSize = 13.sp,
                    modifier = Modifier.padding(top = 22.dp, bottom = 24.dp, start = 4.dp)
                )
            }
        }
    }

    if (showPersonal) PersonalDialog(onDismiss = { showPersonal = false })
    if (showVoice) VoiceDialog(voiceOn = voiceOn, onVoice = onVoice, onDismiss = { showVoice = false })
    if (showAdvanced) AdvancedScreen(onDismiss = { showAdvanced = false })
    if (showLang) LanguageDialog(onDismiss = { showLang = false })
}

@Composable
private fun SRow(item: SItem) {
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
            Text(item.icon, color = SIcon, fontSize = 20.sp)
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(item.title, color = SInk, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            Text(item.sub, color = SSub, fontSize = 14.sp, lineHeight = 19.sp)
        }
        Text("›", color = SSub, fontSize = 24.sp)
    }
}

@Composable
private fun SRoundBtn(label: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(56.dp)
            .shadow(8.dp, CircleShape)
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(SCardTop, SCardBottom)))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = SInk, fontSize = 22.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun SDialogCard(
    title: String,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .shadow(12.dp, RoundedCornerShape(26.dp))
                .clip(RoundedCornerShape(26.dp))
                .background(Brush.verticalGradient(listOf(SCardTop, SCardBottom)))
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(title, color = SInk, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            content()
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(SCardBottom)
                        .clickable { onDismiss() }
                        .padding(horizontal = 18.dp, vertical = 12.dp)
                ) {
                    Text("Band karo", color = SSub, fontSize = 16.sp)
                }
                Spacer(Modifier.width(10.dp))
                Box(
                    Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(Brush.horizontalGradient(listOf(SBtnTop, SBtnBottom)))
                        .clickable { onSave() }
                        .padding(horizontal = 18.dp, vertical = 12.dp)
                ) {
                    Text("Save karo", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun PersonalDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(Prefs.get(context, "user_name")) }
    var groq by remember { mutableStateOf(Prefs.get(context, "groq_key")) }
    var gemini by remember { mutableStateOf(Prefs.get(context, "gemini_key")) }
    var youtube by remember { mutableStateOf(Prefs.get(context, "youtube_key")) }
    var ow by remember { mutableStateOf(Prefs.get(context, "openweather_key")) }
    var gcp by remember { mutableStateOf(Prefs.get(context, "gcp_key")) }

    SDialogCard(
        title = "Personal",
        onDismiss = onDismiss,
        onSave = {
            Prefs.set(context, "user_name", name)
            Prefs.set(context, "groq_key", groq)
            Prefs.set(context, "gemini_key", gemini)
            Prefs.set(context, "youtube_key", youtube)
            Prefs.set(context, "openweather_key", ow)
            Prefs.set(context, "gcp_key", gcp)
            onDismiss()
        }
    ) {
        OutlinedTextField(
            value = name, onValueChange = { name = it },
            label = { Text("Tumhara naam") }, singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = groq, onValueChange = { groq = it },
            label = { Text("Groq API key") }, singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = gemini, onValueChange = { gemini = it },
            label = { Text("Gemini API key") }, singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = gcp, onValueChange = { gcp = it },
            label = { Text("Google Cloud TTS key (natural awaaz ke liye)") }, singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = ow, onValueChange = { ow = it },
            label = { Text("OpenWeather key (Mausam ke liye)") }, singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = youtube, onValueChange = { youtube = it },
            label = { Text("YouTube API key (baad mein use hogi)") }, singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun VoiceDialog(voiceOn: Boolean, onVoice: (Boolean) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var voice by remember { mutableStateOf(Prefs.get(context, "gemini_voice").ifBlank { "Kore" }) }
    var speak by remember { mutableStateOf(voiceOn) }

    SDialogCard(
        title = "Voice engine",
        onDismiss = onDismiss,
        onSave = {
            Prefs.set(context, "gemini_voice", voice)
            onVoice(speak)
            onDismiss()
        }
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Awaaz on rakho", color = SInk, fontSize = 17.sp, modifier = Modifier.weight(1f))
            Switch(checked = speak, onCheckedChange = { speak = it })
        }
        OutlinedTextField(
            value = voice, onValueChange = { voice = it },
            label = { Text("Voice naam") }, singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Text("Options: Kore, Aoede, Puck, Charon, Zephyr, Leda", color = SSub, fontSize = 13.sp)
    }
}
