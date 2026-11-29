package com.pratiksha.ai

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.MediaStore
import android.provider.Settings
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class Msg(val mine: Boolean, val text: String)

private val BgTop: Color get() = ThemeState.p.bgTop
private val BgBottom: Color get() = ThemeState.p.bgBottom
private val Cyan: Color get() = ThemeState.p.highlight
private val Muted: Color get() = ThemeState.p.sub
private val CardBg: Color get() = ThemeState.p.cardBottom
private val Pink: Color get() = ThemeState.p.pink
private val Blue: Color get() = ThemeState.p.accentBottom
private val ChatMine: Color get() = ThemeState.p.accentTop
private val UserBubble: Color get() = ThemeState.p.accentTop
private val ChatTheirs: Color get() = ThemeState.p.cardTop
private const val GREETING = "Main Paruu hoon. Bolo, kaise help karun?"

private fun clockNow() = SimpleDateFormat("HH:mm", Locale.ENGLISH).format(Date())
private fun dateNow() = SimpleDateFormat("EEE, dd MMM", Locale.ENGLISH).format(Date()).uppercase(Locale.ENGLISH)

/** Yaadein: phone mein hi save hote hain. */
object Notes {
    fun load(ctx: Context): MutableList<String> {
        val arr = JSONArray(Prefs.get(ctx, "notes").ifBlank { "[]" })
        return MutableList(arr.length()) { arr.getString(it) }
    }

    fun save(ctx: Context, list: List<String>) {
        Prefs.set(ctx, "notes", JSONArray(list).toString())
    }
}

/** Bol kar likhwana (Hindi). Permission pehle se di hui honi chahiye. */
object VoiceInput {
    private var recognizer: SpeechRecognizer? = null

    fun listen(ctx: Context, onText: (String) -> Unit, onFail: (String) -> Unit) {
        if (!SpeechRecognizer.isRecognitionAvailable(ctx)) {
            onFail("Is phone par voice recognition available nahi hai.")
            return
        }
        recognizer?.destroy()
        val r = SpeechRecognizer.createSpeechRecognizer(ctx)
        recognizer = r
        r.setRecognitionListener(object : RecognitionListener {
            override fun onResults(results: Bundle?) {
                val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                r.destroy()
                recognizer = null
                if (text.isNotBlank()) onText(text) else onFail("Kuch sunai nahi diya.")
            }

            override fun onError(error: Int) {
                r.destroy()
                recognizer = null
                onFail("Voice error ($error). Dobara bolo.")
            }

            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Lang.micTag(ctx))
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
        }
        r.startListening(intent)
    }
}

@Composable
fun HomeScreen() {
    UpdatePrompt()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val messages = remember { mutableStateListOf(Msg(false, GREETING)) }
    var input by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var tab by remember { mutableStateOf(0) } // 0 = Home, 3 = Chat
    var showArt by remember { mutableStateOf(true) }
    var fullscreen by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showNotes by remember { mutableStateOf(false) }
    var showGesture by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var voiceOn by remember { mutableStateOf(true) }
    var live by remember { mutableStateOf(false) }
    var userMood by remember { mutableStateOf("") }
    var clock by remember { mutableStateOf(clockNow()) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            clock = clockNow()
        }
    }

    fun toast(msg: String) = Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()

    fun clearChat() {
        messages.clear()
        messages.add(Msg(false, GREETING))
        userMood = ""
        Speaker.stop()
    }

    fun submit(raw: String) {
        val text = raw.trim()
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
            if (messages.isNotEmpty()) listState.animateScrollToItem(messages.size - 1)
        }
    }

    fun listenNow() {
        VoiceInput.listen(context, { text -> submit(text) }, { msg -> toast(msg) })
    }

    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) listenNow() else toast("Mic ki permission do, tabhi bol kar likh paungi")
    }

    fun startVoice() {
        val has = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (has) listenNow() else micLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }

    fun toggleLive() {
        if (live) {
            live = false
            toast("Live band ho gaya")
            return
        }
        val has = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (!has) {
            micLauncher.launch(Manifest.permission.RECORD_AUDIO)
            return
        }
        live = true
        toast("Live on. Ab bolo. 'band karo' bolkar rok sakte ho")
    }

    LaunchedEffect(live) {
        if (live) {
            LiveSession.run(
                ctx = context,
                voiceOn = { voiceOn },
                onUser = { t -> messages.add(Msg(true, t)); tab = 3 },
                onBot = { t -> messages.add(Msg(false, t)) },
                onMood = { m -> userMood = m },
                onStop = { live = false }
            )
        }
    }

    val fileLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) messages.add(Msg(true, "📎 File: ${uri.lastPathSegment ?: "file"}"))
    }

    fun openCamera() {
        val i = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
        if (i.resolveActivity(context.packageManager) != null) context.startActivity(i)
        else toast("Camera app nahi mila")
    }

    if (tab == 3) {
        ChatScreen(
            messages = messages,
            input = input,
            onInput = { input = it },
            onSend = { submit(input) },
            onMic = { toggleLive() },
            onAttach = { fileLauncher.launch("*/*") },
            onMenu = { showMenu = true },
            onBell = { toast("Abhi koi notification nahi hai") },
            onSpeak = { text -> scope.launch { Speaker.speak(context, text)?.let { toast(it) } } },
            onHome = { tab = 0 },
            onScan = { openCamera() },
            onYaadein = { showNotes = true }
        )
    } else {
    Column(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(BgTop, BgBottom)))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 8.dp)
    ) {
        if (!fullscreen) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "≡", color = Color.White, fontSize = 30.sp,
                    modifier = Modifier.clickable { showMenu = true }.padding(4.dp)
                )
                Spacer(Modifier.weight(1f))
                Text("Pratiksha", color = Color.White, fontSize = 22.sp)
                Spacer(Modifier.weight(1f))
                Text(
                    "🔔", fontSize = 22.sp,
                    modifier = Modifier.clickable { toast("Abhi koi notification nahi hai") }.padding(4.dp)
                )
                Spacer(Modifier.width(12.dp))
                Box(
                    Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF14516B), Color(0xFF1FB5C9))))
                        .clickable { },
                    contentAlignment = Alignment.Center
                ) {
                    Text("P", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                }
            }

            if (tab == 0) Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("PRATIKSHA", color = Cyan, fontSize = 24.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
                    Text("PERSONAL AI SYSTEM", color = Muted, fontSize = 11.sp, letterSpacing = 2.sp)
                }
                Text(clock, color = Color.White, fontSize = 28.sp)
                Spacer(Modifier.width(8.dp))
                SmallBtn("NEW") { clearChat() }
                Spacer(Modifier.width(8.dp))
            }
            if (tab == 0) Text(
                dateNow(), color = Muted, fontSize = 12.sp, letterSpacing = 3.sp,
                modifier = Modifier.padding(top = 4.dp)
            )
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                SmallBtn("⛶ EXIT") { fullscreen = false }
            }
        }

        // Beech ka hissa: sirf yahan scroll hota hai
        val artMode = tab == 0 && showArt
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(vertical = 8.dp)
                .background(Color.Transparent)
        ) {
            if (artMode) {
                ArtPanel(Modifier.fillMaxSize(), live)
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(messages) { m -> ChatBubble(m) }
                }
            }
        }

        if (!fullscreen && tab == 0) {
            if (!controlOn) {
                AccessBanner(onTap = { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) })
                Spacer(Modifier.height(8.dp))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PillBtn("♪", "Gaane", Modifier.weight(1f)) { toast("Gaane jald aayega") }
                PillBtn("▤", "Padhai", Modifier.weight(1f)) { toast("Padhai jald aayega") }
                PillBtn("✎", "Journal", Modifier.weight(1f)) { showNotes = true }
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                InfoCard("☀", "Mausam", "25°", "Clear", Modifier.weight(1f))
                InfoCard("▦", "Aaj", dayNum(), dayName(), Modifier.weight(1f))
                InfoCard("♥", "Mood", userMood.ifBlank { "Shaant" }, "Aap kaise ho?", Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .weight(1f)
                        .height(56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Brush.horizontalGradient(listOf(Color(0xFF0E7C8F), Color(0xFF1FD0DE))))
                        .clickable { tab = 3 },
                    contentAlignment = Alignment.Center
                ) {
                    Text("▶  START", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(10.dp))
                Box(
                    Modifier
                        .weight(1f)
                        .height(56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(CardBg)
                        .clickable { Speaker.stop(); live = false; tab = 0 },
                    contentAlignment = Alignment.Center
                ) {
                    Text("■  TERMINATE", color = Pink, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(10.dp))
                Box(
                    Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(CardBg)
                        .clickable { toggleLive() },
                    contentAlignment = Alignment.Center
                ) {
                    Text("🎙", fontSize = 22.sp)
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        InputBar(
            value = input,
            onChange = { input = it },
            onSend = { submit(input) },
            onMic = { toggleLive() },
            onAttach = { fileLauncher.launch("*/*") }
        )

        if (!fullscreen) {
            if (tab == 0) Row(
                Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    if (userMood.isBlank()) "MOOD: अपना मूड चुनें" else "MOOD: $userMood",
                    color = Muted, fontSize = 11.sp
                )
                Text("BARKU 💗", color = Cyan, fontSize = 11.sp)
                Text("PRATIKSHA AI", color = Muted, fontSize = 11.sp)
            }
            BottomNav(
                tab = tab,
                onHome = { tab = 0 },
                onChat = { tab = 3 },
                onScan = { openCamera() },
                onYaadein = { showNotes = true },
                onMic = { toggleLive() }
            )
        }
    }

    }

    if (showSettings) {
        SettingsScreen(voiceOn = voiceOn, onVoice = { voiceOn = it }, onDismiss = { showSettings = false })
    }
    if (showNotes) {
        YaadeinDialog(onDismiss = { showNotes = false })
    }
    if (showGesture) {
        GestureDialog(onDismiss = { showGesture = false })
    }
    if (showMenu) {
        MenuScreen(
            onDismiss = { showMenu = false },
            onHome = { tab = 0 },
            onSettings = { showSettings = true },
            onYaadein = { showNotes = true }
        )
    }
}

@Composable
private fun SmallBtn(label: String, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(CardBg)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = Cyan, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ArtPanel(modifier: Modifier, online: Boolean = true) {
    val p = ThemeState.p
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            Orb(style = OrbPrefs.style, modifier = Modifier.fillMaxHeight(0.92f).aspectRatio(1f))
        }
        Text(
            "PRATIKSHA", color = p.highlight, fontSize = 26.sp, fontWeight = FontWeight.Bold,
            letterSpacing = 10.sp
        )
        Text(
            if (online) "● SYSTEM ONLINE" else "● SYSTEM OFFLINE",
            color = p.sub, fontSize = 13.sp, letterSpacing = 3.sp,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}

@Composable
private fun MoodCard(mood: String, replies: Int) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(CardBg).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("◉", color = Cyan, fontSize = 18.sp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(fancy(if (AppState.listening) "LOVE IS LISTENING" else "LOVE IS SPEAKING"), color = Cyan, fontSize = 15.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
        }
        Text("⚡ $replies", color = Cyan, fontSize = 15.sp)
    }
}

@Composable
private fun Tile(icon: String, label: String, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier
            .height(72.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(CardBg)
            .clickable { onClick() },
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(icon, color = Cyan, fontSize = 20.sp)
        Text(label, color = Muted, fontSize = 10.sp, letterSpacing = 1.sp)
    }
}

@Composable
private fun InputBar(
    value: String,
    onChange: (String) -> Unit,
    onSend: () -> Unit,
    onMic: () -> Unit,
    onAttach: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(CardBg).padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("📎", fontSize = 18.sp, modifier = Modifier.clickable { onAttach() }.padding(10.dp))
        TextField(
            value = value,
            onValueChange = onChange,
            singleLine = true,
            placeholder = { Text("Talk to Paruu...", color = Muted) },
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
        Text("🎤", fontSize = 18.sp, modifier = Modifier.clickable { onMic() }.padding(10.dp))
        Text("➤", color = Pink, fontSize = 22.sp, modifier = Modifier.clickable { onSend() }.padding(10.dp))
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
            .padding(top = 10.dp)
            .clip(RoundedCornerShape(36.dp))
            .background(CardBg)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        NavItem("⌂", "Home", tab == 0, onHome)
        NavItem("⌖", "Scan", false, onScan)
        Box(
            Modifier
                .size(60.dp)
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
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(icon, color = c, fontSize = 20.sp)
        Text(label, color = c, fontSize = 12.sp)
    }
}

@Composable
private fun ChatBubble(m: Msg) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = if (m.mine) Alignment.End else Alignment.Start
    ) {
        Column(
            Modifier
                .widthIn(max = 300.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(if (m.mine) UserBubble else ChatTheirs)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Text(
                m.text,
                color = if (m.mine) Color(0xFF031A22) else Color.White,
                fontSize = 17.sp
            )
            if (!m.mine) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "🔊 सुनें",
                    color = Pink,
                    fontSize = 14.sp,
                    modifier = Modifier.clickable {
                        scope.launch {
                            Speaker.speak(context, m.text)?.let {
                                Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun YaadeinDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val notes = remember { mutableStateListOf<String>().apply { addAll(Notes.load(context)) } }
    var draft by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Yaadein") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (notes.isEmpty()) Text("Abhi koi yaad nahi hai.", color = Muted)
                Column(
                    Modifier.heightIn(max = 240.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    notes.forEachIndexed { i, n ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(n, modifier = Modifier.weight(1f), fontSize = 14.sp)
                            TextButton(onClick = {
                                notes.removeAt(i)
                                Notes.save(context, notes)
                            }) { Text("Hatao") }
                        }
                    }
                }
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    label = { Text("Nayi yaad likho") },
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        if (draft.isNotBlank()) {
                            notes.add(0, draft.trim())
                            Notes.save(context, notes)
                            draft = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Save karo") }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Band karo") } }
    )
}

@Composable
private fun GestureDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    fun doAction(action: (PratikshaAccessibilityService) -> Unit) {
        val svc = PratikshaControl.service
        if (svc == null) {
            Toast.makeText(context, "Pehle Phone control on karo", Toast.LENGTH_SHORT).show()
        } else {
            action(svc)
        }
        onDismiss()
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Gesture") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { doAction { it.goHome() } }, modifier = Modifier.fillMaxWidth()) { Text("Home") }
                Button(onClick = { doAction { it.goBack() } }, modifier = Modifier.fillMaxWidth()) { Text("Back") }
                Button(onClick = { doAction { it.openRecents() } }, modifier = Modifier.fillMaxWidth()) { Text("Recent apps") }
                Button(onClick = { doAction { it.openNotifications() } }, modifier = Modifier.fillMaxWidth()) { Text("Notifications") }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Band karo") } }
    )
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
                ) { Text("Phone control on karo") }
                Button(
                    onClick = { UpdateManager.checkAndUpdate(context) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Update check karo") }
            }
        },
        confirmButton = {
            Button(onClick = {
                Prefs.set(context, "groq_key", groqKey)
                Prefs.set(context, "gemini_key", geminiKey)
                Prefs.set(context, "gemini_voice", voice)
                onDismiss()
            }) { Text("Save karo") }
        }
    )
}


@Composable
private fun AccessBanner(onTap: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFE6EEF9))))
            .clickable { onTap() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("⚠", color = Color(0xFFE08A1C), fontSize = 20.sp)
        Spacer(Modifier.width(10.dp))
        Text(
            "Accessibility band hai, phone control nahi chalega. Chalu karne ke liye tap karo.",
            color = Color(0xFF14233F), fontSize = 14.sp, modifier = Modifier.weight(1f)
        )
        Text("›", color = Color(0xFF55688A), fontSize = 22.sp)
    }
}

@Composable
private fun PillBtn(icon: String, label: String, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier
            .height(52.dp)
            .shadow(6.dp, RoundedCornerShape(26.dp))
            .clip(RoundedCornerShape(26.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFFFBFCFF), Color(0xFFEBF1FA))))
            .clickable { onClick() },
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(icon, color = Color(0xFF2D63C8), fontSize = 16.sp)
        Spacer(Modifier.width(6.dp))
        Text(label, color = Color(0xFF14233F), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun InfoCard(icon: String, title: String, value: String, sub: String, modifier: Modifier) {
    Column(
        modifier
            .height(120.dp)
            .shadow(6.dp, RoundedCornerShape(22.dp))
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFFFBFCFF), Color(0xFFEBF1FA))))
            .padding(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(icon, color = Color(0xFF2D63C8), fontSize = 14.sp)
            Spacer(Modifier.width(4.dp))
            Text(title, color = Color(0xFF55688A), fontSize = 13.sp)
        }
        Spacer(Modifier.weight(1f))
        Text(value, color = Color(0xFF14233F), fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text(sub, color = Color(0xFF55688A), fontSize = 12.sp)
    }
}

private fun dayNum(): String = SimpleDateFormat("dd", Locale.ENGLISH).format(Date())
private fun dayName(): String = SimpleDateFormat("EEE, MMM", Locale.ENGLISH).format(Date())


@Composable
private fun AccessBanner(onTap: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFE6EEF9))))
            .clickable { onTap() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("⚠", color = Color(0xFFE08A1C), fontSize = 20.sp)
        Spacer(Modifier.width(10.dp))
        Text(
            "Accessibility band hai, phone control nahi chalega. Chalu karne ke liye tap karo.",
            color = Color(0xFF14233F), fontSize = 14.sp, modifier = Modifier.weight(1f)
        )
        Text("›", color = Color(0xFF55688A), fontSize = 22.sp)
    }
}

@Composable
private fun PillBtn(icon: String, label: String, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier
            .height(52.dp)
            .shadow(6.dp, RoundedCornerShape(26.dp))
            .clip(RoundedCornerShape(26.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFFFBFCFF), Color(0xFFEBF1FA))))
            .clickable { onClick() },
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(icon, color = Color(0xFF2D63C8), fontSize = 16.sp)
        Spacer(Modifier.width(6.dp))
        Text(label, color = Color(0xFF14233F), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun InfoCard(icon: String, title: String, value: String, sub: String, modifier: Modifier) {
    Column(
        modifier
            .height(120.dp)
            .shadow(6.dp, RoundedCornerShape(22.dp))
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFFFBFCFF), Color(0xFFEBF1FA))))
            .padding(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(icon, color = Color(0xFF2D63C8), fontSize = 14.sp)
            Spacer(Modifier.width(4.dp))
            Text(title, color = Color(0xFF55688A), fontSize = 13.sp)
        }
        Spacer(Modifier.weight(1f))
        Text(value, color = Color(0xFF14233F), fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text(sub, color = Color(0xFF55688A), fontSize = 12.sp)
    }
}

private fun dayNum(): String = SimpleDateFormat("dd", Locale.ENGLISH).format(Date())
private fun dayName(): String = SimpleDateFormat("EEE, MMM", Locale.ENGLISH).format(Date())
