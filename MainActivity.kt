package com.example.pw23

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.example.pw23.ui.LevelSelector
import com.example.pw23.ui.MediaLevel1
import com.example.pw23.ui.MediaLevel2
import com.example.pw23.ui.MediaLevel3

private val MediaPlumPalette = lightColorScheme(
    primary = Color(0xFF4A148C),
    secondary = Color(0xFF00796B)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = MediaPlumPalette) {
                var selectedLevel by remember { mutableStateOf(ComplexityLevel.BASIC) }
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Column {
                        LevelSelector(selected = selectedLevel, onSelect = { selectedLevel = it })
                        when (selectedLevel) {
                            ComplexityLevel.BASIC -> MediaLevel1()
                            ComplexityLevel.MEDIUM -> MediaLevel2()
                            ComplexityLevel.ADVANCED -> MediaLevel3()
                        }
                    }
                }
            }
        }
    }
}