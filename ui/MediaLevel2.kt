package com.example.pw23.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.pw23.model.MediaKind
import com.example.pw23.model.MediaSortBy
import com.example.pw23.viewmodel.MediaGalleryViewModel

@Composable
fun MediaLevel2(vm: MediaGalleryViewModel = viewModel()) {
    val items by vm.visibleMedia.collectAsState()
    val kindFilter by vm.kindFilter.collectAsState()
    val sortBy by vm.sortBy.collectAsState()
    val previewEntry by vm.previewEntry.collectAsState()
    val previewBmp by vm.previewBitmap.collectAsState()
    val previewDocx by vm.previewDocxText.collectAsState()

    val docPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { vm.importFile(it) }
    }

    previewEntry?.let { entry ->
        AlertDialog(
            onDismissRequest = { vm.closePreview() },
            title = { Text("${entry.kind.label}: ${entry.displayName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    previewBmp?.let {
                        Image(bitmap = it.asImageBitmap(), contentDescription = null, modifier = Modifier.fillMaxWidth().height(220.dp))
                    }
                    previewDocx?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = { TextButton(onClick = { vm.closePreview() }) { Text("Закрити") } }
        )
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Середній: фото + PDF + DOCX із прев'ю", style = MaterialTheme.typography.titleMedium)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    docPicker.launch(arrayOf("image/*", "application/pdf", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"))
                },
                modifier = Modifier.weight(1f)
            ) { Text("Завантажити файл") }
            OutlinedButton(onClick = { vm.generateEmulatorSamples() }, modifier = Modifier.weight(1f)) {
                Text("Зразки")
            }
        }
        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(selected = kindFilter == null, onClick = { vm.setKindFilter(null) }, label = { Text("Усі") })
            MediaKind.entries.forEach { k ->
                FilterChip(selected = kindFilter == k, onClick = { vm.setKindFilter(k) }, label = { Text(k.label) })
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            MediaSortBy.entries.forEach { s ->
                OutlinedButton(onClick = { vm.setSortBy(s) }, modifier = Modifier.weight(1f)) {
                    Text(if (sortBy == s) "✓ ${s.label}" else s.label)
                }
            }
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(items, key = { it.id }) { item ->
                Card(modifier = Modifier.fillMaxWidth().clickable { vm.openPreview(item) }) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("[${item.kind.label}] ${item.displayName}", style = MaterialTheme.typography.titleSmall)
                        Text("${item.stationObject} • ${item.sizeKb} КБ (Натисніть для перегляду)", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}