package com.pratiksha.ai

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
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
    val messages = remember {
        mutableStateListOf(Msg(false, "Main Pratiksha hoon. Bolo, kaise help karun?"))
    }
    var input by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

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
            val reply = PratikshaActions.run(context, text) ?: AiClient.ask(text)
            messages.add(Msg(false, reply))
            busy = false
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0B1026), Color(0xFF2A1450))))
            .padding(16.dp)
    ) {
        Text(text = "$greeting, Suchit Bhai", color = Color(0xFFB0A8D6), fontSize = 14.sp)
        Text(
            text = "Pratiksha",
            color = Color(0xFFD1B3FF),
            fontSize = 32.sp,
            modifier = Modifier.padding(bottom = 8.dp)
        )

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
