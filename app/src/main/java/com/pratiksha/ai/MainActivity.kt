package com.pratiksha.ai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        OrbPrefs.style = Prefs.get(this, "orb").ifBlank { "glass" }
        ThemeState.id = Prefs.get(this, "theme").ifBlank { "neo" }
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(0xFF2EE6F0),
                    background = Color(0xFF020710),
                    surface = Color(0xFF0B1A26)
                )
            ) {
                HomeScreen()
            }
        }
    }
}
