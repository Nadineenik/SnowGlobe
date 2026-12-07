package com.nadinee.snowglobe

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color
import com.nadinee.snowglobe.ui.theme.SnowGlobeTheme
import android.graphics.Color as AndroidColor

private val SnowGlobeColorScheme = darkColorScheme(
    primary = Color(0xFFA1CCED),
    onPrimary = Color(0xFF00344E),
    tertiary = Color(0xFFF0BD81),
    background = Color(0xFF111416),
    onBackground = Color(0xFFE2E2E5),
    surface = Color(0xFF111416),
    onSurface = Color(0xFFE2E2E5),
    onSurfaceVariant = Color(0xFFC1C7CE),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )
        setContent {
            MaterialTheme(colorScheme = SnowGlobeColorScheme) {
                SnowGlobeScreen()
            }
        }
    }
}
