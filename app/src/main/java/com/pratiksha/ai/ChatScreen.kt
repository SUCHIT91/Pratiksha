package com.pratiksha.ai

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val LtTop: Color get() = ThemeState.p.bgTop
private val LtBottom: Color get() = ThemeState.p.bgBottom
private val LtChipTop: Color get() = ThemeState.p.cardTop
private val LtChipBottom: Color get() = ThemeState.p.cardBottom
private val LtInk: Color get() = ThemeState.p.ink
private val LtSoft: Color get() = ThemeState.p.sub
private val LtFaint: Color get() = ThemeState.p.sub
private val LtBlueTop: Color get() = ThemeState.p.accentTop
private val LtBlueBot: Color get() = ThemeState.p.accentBottom
private val LtIcon: Color get() = ThemeState.p.icon
private val LtDot: Color get() = ThemeState.p.dot
private val LtPink: Color get() = ThemeState.p.pink

/** Chat screen: light neumorphic theme, screenshot jaisa layout. */
@Composable
fun ChatScreen(
    messages: List<Msg>,
    input: String,
    onInput: (String) -> Unit,
    onSend: () -> Unit,
    onMic: () -> Unit,
    onAttach: () -> Unit,
    onMenu: () -> Unit,
    onBell: () -> Unit,
    onSpeak: (String) -> Unit,
    onHome: () -> Unit,
    onScan: () -> Unit,
    onYaadein: () -> Unit
) {
    val listState = rememberLazyListState()
    LaunchedEffect(messages.size) {
        if (messages.size > 1) listState.animateScrollToItem(messages.size - 1)
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(LtTop, LtBottom)))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 10.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            RoundBtn("menu", onMenu)
            Spacer(Modifier.width(18.dp))
            Text("Chat", color = LtInk, fontSize = 34.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            RoundBtn("bell", onBell, dot = true)
        }
        Text(
            "Paruu",
            color = LtSoft,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(top = 10.dp, start = 4.dp)
        )

        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (messages.size <= 1) {
                Column(
                    Modifier.align(Alignment.Center).padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Ico("chat", LtSoft.copy(alpha = 0.45f), 48)
                    Spacer(Modifier.height(14.dp))
                    Text(
                        "Paruu se kuchh bhi poochho —\ntext likho, ya image / PDF / .md file bhejo.",
                        color = LtSoft,
                        fontSize = 16.sp,
                        textAlign = TextAlign.Center,
                        lineHeight = 26.sp
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(messages) { m -> LightBubble(m, onSpeak) }
                }
            }
        }

        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
                .shadow(8.dp, RoundedCornerShape(30.dp))
                .clip(RoundedCornerShape(30.dp))
                .background(Brush.verticalGradient(listOf(LtChipTop, LtChipBottom)))
                .padding(start = 14.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.clickable { onAttach() }.padding(6.dp)) { Ico("attach", LtSoft, 22) }
            TextField(
                value = input,
                onValueChange = onInput,
                singleLine = true,
                placeholder = { Text("Paruu se kuchh bhi poochho...", color = LtFaint) },
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    focusedTextColor = LtInk,
                    unfocusedTextColor = LtInk,
                    cursorColor = LtBlueBot
                ),
                modifier = Modifier.weight(1f)
            )
            Box(
                Modifier
                    .size(52.dp)
                    .shadow(6.dp, CircleShape)
                    .clip(CircleShape)
                    .background(Color.White)
                    .clickable { onSend() },
                contentAlignment = Alignment.Center
            ) {
                Ico("send", LtIcon, 22)
            }
        }

        Box(
            Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 6.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(80.dp)
                    .shadow(10.dp, RoundedCornerShape(40.dp))
                    .clip(RoundedCornerShape(40.dp))
                    .background(Brush.verticalGradient(listOf(LtChipTop, LtChipBottom)))
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                NavIt("home", "Home", false, onHome)
                NavIt("scan", "Scan", false, onScan)
                Spacer(Modifier.width(72.dp))
                NavIt("yaadein", "Yaadein", false, onYaadein)
                NavIt("chat", "Chat", true) { }
            }
            Box(
                Modifier
                    .offset(y = (-10).dp)
                    .size(76.dp)
                    .shadow(12.dp, CircleShape)
                    .clip(CircleShape)
                    .background(Brush.verticalGradient(listOf(LtBlueTop, LtBlueBot)))
                    .clickable { onMic() },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier.size(58.dp).clip(CircleShape).background(Color.White),
                    contentAlignment = Alignment.Center
                ) {
                    Ico("mic", LtBlueBot, 26)
                }
            }
        }
    }
}

@Composable
private fun RoundBtn(kind: String, onClick: () -> Unit, dot: Boolean = false) {
    Box(
        Modifier
            .size(56.dp)
            .shadow(8.dp, CircleShape)
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(LtChipTop, LtChipBottom)))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Ico(kind, LtIcon, 24)
        if (dot) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 10.dp, end = 12.dp)
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(LtDot)
            )
        }
    }
}

@Composable
private fun NavIt(kind: String, label: String, selected: Boolean, onClick: () -> Unit) {
    val bg = if (selected) Modifier.background(Brush.verticalGradient(listOf(LtBlueTop, LtBlueBot))) else Modifier
    Column(
        Modifier
            .clip(RoundedCornerShape(22.dp))
            .then(bg)
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Ico(kind, if (selected) Color.White else LtIcon, 24)
        Text(
            label,
            color = if (selected) Color.White else LtIcon,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

@Composable
private fun LightBubble(m: Msg, onSpeak: (String) -> Unit) {
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = if (m.mine) Alignment.End else Alignment.Start
    ) {
        Column(
            Modifier
                .widthIn(max = 290.dp)
                .shadow(5.dp, RoundedCornerShape(20.dp))
                .clip(RoundedCornerShape(20.dp))
                .background(
                    if (m.mine) Brush.verticalGradient(listOf(LtBlueTop, LtBlueBot))
                    else Brush.verticalGradient(listOf(LtChipTop, LtChipBottom))
                )
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Text(
                m.text,
                color = if (m.mine) Color.White else LtInk,
                fontSize = 17.sp,
                lineHeight = 24.sp
            )
            if (!m.mine) {
                Spacer(Modifier.height(6.dp))
                Text(
                    "🔊 सुनें",
                    color = LtPink,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { onSpeak(m.text) }
                )
            }
        }
    }
}

@Composable
private fun Ico(kind: String, tint: Color, px: Int = 24) {
    Canvas(Modifier.size(px.dp)) {
        val w = size.width
        val h = size.height
        val lw = w * 0.085f
        val st = Stroke(width = lw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun seg(x1: Float, y1: Float, x2: Float, y2: Float) = drawLine(
            color = tint,
            start = Offset(w * x1, h * y1),
            end = Offset(w * x2, h * y2),
            strokeWidth = lw,
            cap = StrokeCap.Round
        )
        when (kind) {
            "menu" -> listOf(0.3f, 0.5f, 0.7f).forEach { y ->
                seg(0.15f, y, 0.85f, y)
            }
            "bell" -> {
                val p = Path().apply {
                    moveTo(w * 0.25f, h * 0.68f)
                    lineTo(w * 0.25f, h * 0.42f)
                    cubicTo(w * 0.25f, h * 0.18f, w * 0.75f, h * 0.18f, w * 0.75f, h * 0.42f)
                    lineTo(w * 0.75f, h * 0.68f)
                    lineTo(w * 0.85f, h * 0.8f)
                    lineTo(w * 0.15f, h * 0.8f)
                    close()
                }
                drawPath(p, tint, style = st)
                drawArc(
                    color = tint, startAngle = 0f, sweepAngle = 180f, useCenter = false,
                    topLeft = Offset(w * 0.42f, h * 0.8f), size = Size(w * 0.16f, h * 0.12f), style = st
                )
            }
            "home" -> {
                val p = Path().apply {
                    moveTo(w * 0.14f, h * 0.48f)
                    lineTo(w * 0.5f, h * 0.16f)
                    lineTo(w * 0.86f, h * 0.48f)
                    lineTo(w * 0.86f, h * 0.86f)
                    lineTo(w * 0.6f, h * 0.86f)
                    lineTo(w * 0.6f, h * 0.64f)
                    lineTo(w * 0.4f, h * 0.64f)
                    lineTo(w * 0.4f, h * 0.86f)
                    lineTo(w * 0.14f, h * 0.86f)
                    close()
                }
                drawPath(p, tint)
            }
            "scan" -> {
                seg(0.16f, 0.36f, 0.16f, 0.16f); seg(0.16f, 0.16f, 0.36f, 0.16f)
                seg(0.64f, 0.16f, 0.84f, 0.16f); seg(0.84f, 0.16f, 0.84f, 0.36f)
                seg(0.84f, 0.64f, 0.84f, 0.84f); seg(0.84f, 0.84f, 0.64f, 0.84f)
                seg(0.36f, 0.84f, 0.16f, 0.84f); seg(0.16f, 0.84f, 0.16f, 0.64f)
                drawCircle(tint, radius = w * 0.13f, center = Offset(w * 0.5f, h * 0.5f))
            }
            "chat" -> {
                drawRoundRect(
                    tint,
                    topLeft = Offset(w * 0.12f, h * 0.16f),
                    size = Size(w * 0.76f, h * 0.56f),
                    cornerRadius = CornerRadius(w * 0.16f)
                )
                val t = Path().apply {
                    moveTo(w * 0.28f, h * 0.7f)
                    lineTo(w * 0.28f, h * 0.9f)
                    lineTo(w * 0.5f, h * 0.7f)
                    close()
                }
                drawPath(t, tint)
            }
            "mic" -> {
                drawRoundRect(
                    tint,
                    topLeft = Offset(w * 0.36f, h * 0.12f),
                    size = Size(w * 0.28f, h * 0.5f),
                    cornerRadius = CornerRadius(w * 0.14f)
                )
                drawArc(
                    color = tint, startAngle = 0f, sweepAngle = 180f, useCenter = false,
                    topLeft = Offset(w * 0.24f, h * 0.36f), size = Size(w * 0.52f, h * 0.42f), style = st
                )
                seg(0.5f, 0.78f, 0.5f, 0.9f)
                seg(0.36f, 0.9f, 0.64f, 0.9f)
            }
            "send" -> {
                val p = Path().apply {
                    moveTo(w * 0.08f, h * 0.14f)
                    lineTo(w * 0.94f, h * 0.5f)
                    lineTo(w * 0.08f, h * 0.86f)
                    lineTo(w * 0.26f, h * 0.5f)
                    close()
                }
                drawPath(p, tint)
            }
            "attach" -> drawRoundRect(
                tint,
                topLeft = Offset(w * 0.34f, h * 0.08f),
                size = Size(w * 0.32f, h * 0.84f),
                cornerRadius = CornerRadius(w * 0.16f),
                style = st
            )
            "yaadein" -> {
                drawCircle(tint, radius = w * 0.2f, center = Offset(w * 0.5f, h * 0.36f), style = st)
                drawArc(
                    color = tint, startAngle = 0f, sweepAngle = 180f, useCenter = false,
                    topLeft = Offset(w * 0.18f, h * 0.56f), size = Size(w * 0.64f, h * 0.4f), style = st
                )
            }
        }
    }
}
