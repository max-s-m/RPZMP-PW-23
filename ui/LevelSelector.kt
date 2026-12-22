package com.example.pw23.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.pw23.ComplexityLevel

@Composable
fun LevelSelector(
    selected: ComplexityLevel,
    onSelect: (ComplexityLevel) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = "Рівень складності", style = MaterialTheme.typography.titleSmall)
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ComplexityLevel.entries.forEach { level ->
                Button(
                    onClick = { onSelect(level) },
                    enabled = level != selected,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = when (level) {
                            ComplexityLevel.BASIC -> "Базовий"
                            ComplexityLevel.MEDIUM -> "Середній"
                            ComplexityLevel.ADVANCED -> "Просунутий"
                        },
                        maxLines = 1
                    )
                }
            }
        }
    }
}