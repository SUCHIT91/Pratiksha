package com.pratiksha.ai

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.util.Calendar

data class Msg(val mine: Boolean, val text: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(0xFFB388FF),
                    background = Color(0xFF0B1026),
                    surface = Color(0xFF161B3A)
                )
            ) {
                PratikshaScreen()
            }
        }
    }
}

@Composable
fun PratikshaScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val messages = remember { mutableStateListOf(Msg(false, "Main Pratiksha hoon. Bolo, kaise help karun?")) }
    var input by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var voiceOn by remember { mutableStateOf(true) }
    var userMood by remember { mutableStateOf("") }

    var groqKey by remember { mutableStateOf(Prefs.get(context, "groq_key")) }
    var geminiKey by remember { mutableStateOf(Prefs.get(context, "gemini_key")) }
    var geminiVoice by remember { mutableStateOf(Prefs.get(context, "gemini_voice").ifBlank { "Kore" }) }
    var geminiStyle by remember { mutableStateOf(Prefs.get(context, "gemini_style")) }

    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    val greeting = when (hour) {
        in 5..11 -> "Suprabhat"
        in 12..16 -> "Namaskar"
        in 17..20 -> "Shubh sandhya"
        else -> "Shubh ratri"
    }
    val controlOn = PratikshaControl.service != null

    fun send() {
        val text = input.trim()
        if (text.isEmpty() || busy) return
        input = ""
        messages.add(Msg(true, text))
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0B1026), Color(0xFF2A1450))))
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "$greeting, Suchit Bhai", color = Color(0xFFB0A8D6), fontSize = 14.sp)
                Text(text = "Pratiksha", color = Color(0xFFD1B3FF), fontSize = 32.sp)
                if (userMood.isNotBlank()) {
                    Text(
                        "Aapka mood: $userMood (andaaza hai)",
                        color = Color(0xFFB0A8D6),
                        fontSize = 13.sp
                    )
                }
            }
            Button(onClick = { voiceOn = !voiceOn }) {
                Text(if (voiceOn) "Awaaz ON" else "Awaaz OFF")
            }
            Spacer(Modifier.width(8.dp))
            Button(onClick = { showSettings = !showSettings }) {
                Text("Settings")
            }
        }

        if (showSettings) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = groqKey,
                    onValueChange = { groqKey = it },
                    label = { Text("Groq API key (jawab ke liye)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = geminiKey,
                    onValueChange = { geminiKey = it },
                    label = { Text("Gemini API key (awaaz ke liye)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = geminiVoice,
                    onValueChange = { geminiVoice = it },
                    label = { Text("Voice naam") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "Options: Kore, Aoede, Puck, Charon, Zephyr, Leda",
                    color = Color(0xFFB0A8D6),
                    fontSize = 12.sp
                )
                OutlinedTextField(
                    value = geminiStyle,
                    onValueChange = { geminiStyle = it },
                    label = { Text("Emotion style (khaali chhodo to default)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        Prefs.set(context, "groq_key", groqKey)
                        Prefs.set(context, "gemini_key", geminiKey)
                        Prefs.set(context, "gemini_voice", geminiVoice)
                        Prefs.set(context, "gemini_style", geminiStyle)
                        showSettings = false
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Save karo")
                }
            }
        }

        if (!controlOn) {
            Button(
                onClick = { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Phone control on karo (Accessibility)")
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(messages) { m -> Bubble(m) }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("Kuch bhi poocho ya bolo...") },
                modifier = Modifier.weight(1f),
                singleLine = true
            )
            Button(onClick = { send() }, enabled = !busy, modifier = Modifier.padding(start = 8.dp)) {
                Text("Bhejo")
            }
        }
    }
}

@Composable
fun Bubble(m: Msg) {
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = if (m.mine) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Text(
            text = m.text,
            color = Color.White,
            modifier = Modifier
                .widthIn(max = 280.dp)
                .background(
                    if (m.mine) Color(0xFF7C4DFF) else Color(0xFF1E2550),
                    RoundedCornerShape(16.dp)
                )
                .padding(12.dp)
        )
    }
}
