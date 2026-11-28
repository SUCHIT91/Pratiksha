package com.pratiksha.ai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ThemeState.id = Prefs.get(this, "theme").ifBlank { "clayday" }
        TextPrefs.load(this)
        SurfacePrefs.load(this)
        OrbPrefs.style = Prefs.get(this, "orb").ifBlank { "glass" }
        setContent {
            val p = ThemeState.p
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density.density, density.fontScale * TextPrefs.scale)
            ) {
                MaterialTheme(
                    colorScheme = darkColorScheme(
                        primary = p.accentTop,
                        background = p.bgTop,
                        surface = p.cardTop
                    ),
                ) {
                    CompositionLocalProvider(
                        LocalTextStyle provides LocalTextStyle.current.copy(fontFamily = TextPrefs.family)
                    ) {
                        HomeScreen()
                    }
                }
            }
        }
    }
}
