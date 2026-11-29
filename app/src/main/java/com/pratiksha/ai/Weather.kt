package com.pratiksha.ai

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object Weather {
    var temp by mutableStateOf("--°")
    var desc by mutableStateOf("Location do")
    var humid by mutableStateOf("")
    private var busy = false

    fun hasPerm(ctx: Context) =
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    fun refresh(ctx: Context) {
        val key = Prefs.get(ctx, "openweather_key")
        if (busy) return
        if (key.isBlank()) { desc = "Settings mein OpenWeather key daalo"; return }
        if (!hasPerm(ctx)) { desc = "Location permission do"; return }
        busy = true
        Thread {
            try {
                val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager
                val loc: Location? = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
                    .mapNotNull { try { lm.getLastKnownLocation(it) } catch (_: SecurityException) { null } }
                    .maxByOrNull { it.time }
                if (loc == null) {
                    desc = "Location nahi mili"
                } else {
                    val url = "https://api.openweathermap.org/data/2.5/weather?lat=${loc.latitude}" +
                        "&lon=${loc.longitude}&appid=$key&units=metric&lang=hi"
                    val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 15_000
                        readTimeout = 15_000
                    }
                    if (conn.responseCode !in 200..299) {
                        desc = "Weather error (${conn.responseCode})"
                    } else {
                        val j = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                        val main = j.getJSONObject("main")
                        temp = "${main.getDouble("temp").toInt()}°"
                        humid = "${main.getInt("humidity")}%"
                        desc = j.getJSONArray("weather").getJSONObject(0).getString("description")
                    }
                }
            } catch (_: Exception) {
                desc = "Weather nahi mila"
            } finally {
                busy = false
            }
        }.start()
    }
}

@Composable
fun WeatherCard(modifier: Modifier) {
    val ctx = LocalContext.current
    val p = ThemeState.p
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) Weather.refresh(ctx)
    }
    LaunchedEffect(Unit) {
        if (Weather.hasPerm(ctx)) Weather.refresh(ctx)
        else launcher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
    }
    Column(
        modifier
            .height(120.dp)
            .shadow(6.dp, RoundedCornerShape(22.dp))
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.verticalGradient(listOf(p.cardTop, p.cardBottom)))
            .clickable { Weather.refresh(ctx) }
            .padding(12.dp)
    ) {
        Text("☀ Mausam", color = p.sub, fontSize = 13.sp)
        Spacer(Modifier.weight(1f))
        Text(Weather.temp, color = p.ink, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text(Weather.desc, color = p.sub, fontSize = 12.sp, maxLines = 1)
        if (Weather.humid.isNotBlank()) {
            Text("💧 ${Weather.humid}", color = p.sub, fontSize = 12.sp)
        }
    }
}
