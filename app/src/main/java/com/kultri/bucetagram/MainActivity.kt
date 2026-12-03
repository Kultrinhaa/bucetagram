package com.kultri.bucetagram

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.kultri.bucetagram.data.AppPreferences
import com.kultri.bucetagram.model.HeaderPosition
import com.kultri.bucetagram.ui.BucetagramRoot
import com.kultri.bucetagram.ui.theme.BucetagramTheme
import com.kultri.bucetagram.ui.theme.ThemeMode

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val preferences = remember { AppPreferences(this) }
            var themeMode by remember { mutableStateOf(preferences.themeMode) }
            var headerTitleMode by remember { mutableStateOf(preferences.headerTitleMode) }
            var customHeaderText by remember { mutableStateOf(preferences.customHeaderText) }
            var headerPosition by remember { mutableStateOf(preferences.headerPosition) }
            var blurMenuBackground by remember { mutableStateOf(preferences.blurMenuBackground) }
            val darkTheme = when (themeMode) {
                ThemeMode.System -> isSystemInDarkTheme()
                ThemeMode.Light -> false
                ThemeMode.Dark -> true
            }
            BucetagramTheme(darkTheme = darkTheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    BucetagramRoot(
                        themeMode = themeMode,
                        onThemeModeChange = { mode ->
                            preferences.themeMode = mode
                            themeMode = mode
                        },
                        headerTitleMode = headerTitleMode,
                        customHeaderText = customHeaderText,
                        onHeaderTitleModeChange = { mode ->
                            preferences.headerTitleMode = mode
                            headerTitleMode = mode
                        },
                        onCustomHeaderTextChange = { text ->
                            preferences.customHeaderText = text
                            customHeaderText = text
                        },
                        headerPosition = headerPosition,
                        onHeaderPositionChange = { position ->
                            preferences.headerPosition = position
                            headerPosition = position
                        },
                        blurMenuBackground = blurMenuBackground,
                        onBlurMenuBackgroundChange = { enabled ->
                            preferences.blurMenuBackground = enabled
                            blurMenuBackground = enabled
                        },
                    )
                }
            }
        }
    }
}
