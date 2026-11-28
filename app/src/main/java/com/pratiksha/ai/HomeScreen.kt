package com.pratiksha.ai

import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class Msg(val mine: Boolean, val text: String)

private val BgTop = Color(0xFF081426)
private val BgBottom = Color(0xFF020710)
private val Cyan = Color(0xFF2EE6F0)
private val Muted = Color(0xFF6F8C9C)
private val CardBg = Color(0xFF0B1A26)
private val Pink = Color(0xFFFF5C8A)
private val Blue = Color(0xFF3B7BFF)
private val ChatMine = Color(0xFF7C4DFF)
private val ChatTheirs = Color(0xFF13233A)
private const val GREETING = "Main Paruu hoon. Bolo, kaise help karun?"

private fun clockNow() = SimpleDateFormat("HH:mm", Locale.ENGLISH).format(Date())
private fun dateNow() = SimpleDateFormat("EEE, dd MMM", Locale.ENGLISH).format(Date()).uppercase(Locale.ENGLISH)

@Composable
fun HomeScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val messages = remember { mutableStateListOf(Msg(false, GREETING)) }
    var input by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var tab by remember { mutableStateOf(0) } // 0 = Home, 3 = Chat
    var showSettings by remember { mutableStateOf(false) }
    var voiceOn by remember { mutableStateOf(true) }
    var userMood by remember { mutableStateOf("") }
    var clock by remember { mutableStateOf(clockNow()) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            clock = clockNow()
        }
    }

    val soon: (String) -> Unit = { name ->
        Toast.makeText(context, "$name jald aayega", Toast.LENGTH_SHORT).show()
    }

    fun clearChat() {
        messages.clear()
        messages.add(Msg(false, GREETING))
        userMood = ""
    }

    fun send() {
        val text = input.trim()
        if (text.isEmpty() || busy) return
        input = ""
        messages.add(Msg(true, text))
        tab = 3
        busy = true
        scope.launch {
            val cmd = PratikshaActions.run(context, text)
            if (cmd != null) {
                messages.add(Msg(false, cmd))
            } else {
                val (reply, mood) = AiClient.ask(context, text)
                messages.add(Msg(false, reply))
                if (mood.isNotBlank()) userMood = AiClient.moodLabel(mood)
                if (voiceOn && mood.isNotBlank()) {
                    Speaker.speak(context, reply, AiClient.styleFor(mood))?.let { messages.add(Msg(false, it)) }
                }
            }
            busy = false
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(BgTop, BgBottom)))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
    ) {
        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("≡", color = Color.White, fontSize = 30.sp, modifier = Modifier.clickable { soon("Menu") })
            Spacer(Modifier.weight(1f))
            Text("Pratiksha", color = Color.White, fontSize = 22.sp)
            Spacer(Modifier.weight(1f))
            Text("🔔", fontSize = 22.sp)
            Spacer(Modifier.width(14.dp))
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF14516B), Color(0xFF1FB5C9))))
                    .clickable { showSettings = true },
                contentAlignment = Alignment.Center
            ) {
                Text("P", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            }
        }

        if (tab == 0) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("PRATIKSHA", color = Cyan, fontSize = 24.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
                        Text("PERSONAL AI SYSTEM", color = Muted, fontSize = 12.sp, letterSpacing = 3.sp)
                    }
                    Text(clock, color = Color.White, fontSize = 30.sp)
                    Spacer(Modifier.width(10.dp))
                    SmallBtn("NEW") { clearChat() }
                    Spacer(Modifier.width(8.dp))
                    SmallBtn("⚙") { showSettings = true }
                }
                Text(
                    dateNow(), color = Muted, fontSize = 13.sp, letterSpacing = 3.sp,
                    modifier = Modifier.padding(top = 6.dp)
                )
                Spacer(Modifier.height(16.dp))
                ArtPanel()
                Spacer(Modifier.height(16.dp))
                MoodCard(userMood, messages.size - 1)
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .weight(1f)
                            .height(60.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Brush.horizontalGradient(listOf(Color(0xFF0E7C8F), Color(0xFF1FD0DE))))
                            .clickable { tab = 3 },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("▶  START", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.width(10.dp))
                    Box(
                        Modifier
                            .weight(1f)
                            .height(60.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(CardBg)
                            .clickable { clearChat() },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("■  TERMINATE", color = Pink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.width(10.dp))
                    Box(
                        Modifier
                            .size(60.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(CardBg)
                            .clickable { soon("Voice input") },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("🎙", fontSize = 22.sp)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Tile("◎", "VISUAL HUB", Modifier.weight(1f)) { soon("Visual hub") }
                    Tile("◇", "GESTURE", Modifier.weight(1f)) { soon("Gesture") }
                    Tile("⛶", "FULLSCREEN", Modifier.weight(1f)) { soon("Fullscreen") }
                }
                Spacer(Modifier.height(12.dp))
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(messages) { m -> ChatBubble(m) }
            }
        }

        InputBar(
            value = input,
            onChange = { input = it },
            onSend = { send() },
            onMic = { soon("Voice input") }
        )
        Row(
            Modifier.fillMaxWidth().padding(top = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                if (userMood.isBlank()) "MOOD: अपना मूड चुनें" else "MOOD: $userMood",
                color = Muted, fontSize = 12.sp
            )
            Text("BARKU 💗", color = Cyan, fontSize = 12.sp)
            Text("PRATIKSHA AI", color = Muted, fontSize = 12.sp)
        }
        BottomNav(
            tab = tab,
            onHome = { tab = 0 },
            onChat = { tab = 3 },
            onScan = { soon("Scan") },
            onYaadein = { soon("Yaadein") },
            onMic = { soon("Voice input") }
        )
    }

    if (showSettings) {
        SettingsDialog(voiceOn = voiceOn, onVoice = { voiceOn = it }, onDismiss = { showSettings = false })
    }
}

@Composable
private fun SmallBtn(label: String, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(CardBg)
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = Cyan, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ArtPanel() {
    Column {
        Box(
            Modifier
                .fillMaxWidth()
                .height(330.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Brush.radialGradient(listOf(Color(0xFF1FB5C9), Color(0xFF0B3B6E), Color(0xFF030A18)))),
            contentAlignment = Alignment.BottomCenter
        ) {
            Text(
                "PRATIKSHA", color = Cyan, fontSize = 26.sp, fontWeight = FontWeight.Bold,
                letterSpacing = 10.sp, modifier = Modifier.padding(bottom = 18.dp)
            )
        }
        Text(
            "● SYSTEM ONLINE", color = Muted, fontSize = 13.sp, letterSpacing = 3.sp,
            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
        )
    }
}

@Composable
private fun MoodCard(mood: String, replies: Int) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(CardBg).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("◉", color = Cyan, fontSize = 18.sp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("LOVE IS SPEAKING", color = Cyan, fontSize = 16.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
            Text(
                if (mood.isBlank()) "Your AI companion is ready" else "Aapka mood: $mood (andaaza)",
                color = Muted, fontSize = 14.sp
            )
        }
        Text("⚡ $replies", color = Cyan, fontSize = 16.sp)
    }
}

@Composable
private fun Tile(icon: String, label: String, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier
            .height(96.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(CardBg)
            .clickable { onClick() },
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(icon, color = Cyan, fontSize = 22.sp)
        Spacer(Modifier.height(6.dp))
        Text(label, color = Muted, fontSize = 12.sp, letterSpacing = 2.sp)
    }
}

@Composable
private fun InputBar(value: String, onChange: (String) -> Unit, onSend: () -> Unit, onMic: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(CardBg).padding(start = 14.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("📎", fontSize = 18.sp)
        TextField(
            value = value,
            onValueChange = onChange,
            singleLine = true,
            placeholder = { Text("Talk to Pratiksha...", color = Muted) },
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                cursorColor = Cyan
            ),
            modifier = Modifier.weight(1f)
        )
        Text("🎤", fontSize = 18.sp, modifier = Modifier.clickable { onMic() }.padding(8.dp))
        Text("➤", color = Pink, fontSize = 22.sp, modifier = Modifier.clickable { onSend() }.padding(8.dp))
    }
}

@Composable
private fun BottomNav(
    tab: Int,
    onHome: () -> Unit,
    onChat: () -> Unit,
    onScan: () -> Unit,
    onYaadein: () -> Unit,
    onMic: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 8.dp)
            .clip(RoundedCornerShape(36.dp))
            .background(CardBg)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        NavItem("⌂", "Home", tab == 0, onHome)
        NavItem("⌖", "Scan", false, onScan)
        Box(
            Modifier
                .size(62.dp)
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(Blue, Color(0xFF1A4FC8))))
                .clickable { onMic() },
            contentAlignment = Alignment.Center
        ) {
            Text("🎙", fontSize = 24.sp)
        }
        NavItem("❖", "Yaadein", false, onYaadein)
        NavItem("▣", "Chat", tab == 3, onChat)
    }
}

@Composable
private fun NavItem(icon: String, label: String, selected: Boolean, onClick: () -> Unit) {
    val c = if (selected) Color.White else Muted
    Column(
        Modifier
            .clip(RoundedCornerShape(24.dp))
            .background(if (selected) Blue else Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(icon, color = c, fontSize = 20.sp)
        Text(label, color = c, fontSize = 12.sp)
    }
}

@Composable
private fun ChatBubble(m: Msg) {
    Box(
        Modifier.fillMaxWidth(),
        contentAlignment = if (m.mine) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Text(
            m.text,
            color = Color.White,
            modifier = Modifier
                .widthIn(max = 280.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(if (m.mine) ChatMine else ChatTheirs)
                .padding(12.dp)
        )
    }
}

@Composable
private fun SettingsDialog(voiceOn: Boolean, onVoice: (Boolean) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var groqKey by remember { mutableStateOf(Prefs.get(context, "groq_key")) }
    var geminiKey by remember { mutableStateOf(Prefs.get(context, "gemini_key")) }
    var voice by remember { mutableStateOf(Prefs.get(context, "gemini_voice").ifBlank { "Kore" }) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Settings") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = groqKey,
                    onValueChange = { groqKey = it },
                    label = { Text("Groq API key") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = geminiKey,
                    onValueChange = { geminiKey = it },
                    label = { Text("Gemini API key") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = voice,
                    onValueChange = { voice = it },
                    label = { Text("Voice naam (Kore, Aoede, Puck...)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Awaaz", modifier = Modifier.weight(1f))
                    Switch(checked = voiceOn, onCheckedChange = onVoice)
                }
                Button(
                    onClick = { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Phone control on karo")
                }
                Button(
                    onClick = { UpdateManager.checkAndUpdate(context) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Update check karo")
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                Prefs.set(context, "groq_key", groqKey)
                Prefs.set(context, "gemini_key", geminiKey)
                Prefs.set(context, "gemini_voice", voice)
                onDismiss()
            }) {
                Text("Save karo")
            }
        }
    )
}
