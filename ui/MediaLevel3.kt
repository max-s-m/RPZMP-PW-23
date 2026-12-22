package com.example.pw23.ui

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.pw23.model.MediaSortBy
import com.example.pw23.model.SubstationMediaEntry
import com.example.pw23.viewmodel.MediaGalleryViewModel

/**
 * Просунутий рівень: галерея фото та документів обраного об'єкта підстанції,
 * кешування мініатюр, інтерактивний перегляд і редагування назв файлів.
 */
@Composable
fun MediaLevel3(vm: MediaGalleryViewModel = viewModel()) {
    val items by vm.visibleMedia.collectAsState()
    val selectedObj by vm.selectedObject.collectAsState()
    val filterByObj by vm.filterByObjectEnabled.collectAsState()
    val sortBy by vm.sortBy.collectAsState()
    val previewEntry by vm.previewEntry.collectAsState()
    val previewBmp by vm.previewBitmap.collectAsState()
    val previewDocx by vm.previewDocxText.collectAsState()

    var renamingItem by remember { mutableStateOf<SubstationMediaEntry?>(null) }
    var renameText by remember { mutableStateOf("") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { vm.importFile(it) }
    }

    renamingItem?.let { target ->
        AlertDialog(
            onDismissRequest = { renamingItem = null },
            title = { Text("Перейменувати файл") },
            text = {
                OutlinedTextField(value = renameText, onValueChange = { renameText = it }, label = { Text("Нова назва") })
            },
            confirmButton = {
                TextButton(onClick = { vm.renameMedia(target.id, renameText); renamingItem = null }) { Text("Зберегти") }
            },
            dismissButton = { TextButton(onClick = { renamingItem = null }) { Text("Скасувати") } }
        )
    }

    previewEntry?.let { entry ->
        AlertDialog(
            onDismissRequest = { vm.closePreview() },
            title = { Text("${entry.displayName} (${entry.stationObject})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    previewBmp?.let {
                        Image(bitmap = it.asImageBitmap(), contentDescription = null, modifier = Modifier.fillMaxWidth().height(230.dp))
                    }
                    previewDocx?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = { TextButton(onClick = { vm.closePreview() }) { Text("Закрити") } }
        )
    }

    Box(modifier = Modifier.fillMaxSize().padding(12.dp), contentAlignment = Alignment.TopCenter) {
        Column(modifier = Modifier.widthIn(max = 560.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Просунутий: галерея об'єкта + редагування", style = MaterialTheme.typography.titleMedium)

            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                vm.substationObjects.forEach { obj ->
                    FilterChip(selected = selectedObj == obj, onClick = { vm.selectObject(obj) }, label = { Text(obj) })
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = filterByObj, onCheckedChange = { vm.toggleObjectFilter() })
                Text("Показувати файли лише для «$selectedObj»", style = MaterialTheme.typography.bodySmall)
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(
                    onClick = { picker.launch(arrayOf("image/*", "application/pdf", "application/vnd.openxmlformats-officedocument.wordprocessingml.document")) },
                    modifier = Modifier.weight(1f)
                ) { Text("Додати файл") }
                OutlinedButton(onClick = { vm.generateEmulatorSamples() }, modifier = Modifier.weight(1f)) { Text("Зразки") }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MediaSortBy.entries.forEach { s ->
                    OutlinedButton(onClick = { vm.setSortBy(s) }, modifier = Modifier.weight(1f)) {
                        Text(if (sortBy == s) "✓ ${s.label}" else s.label)
                    }
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(items, key = { it.id }) { item ->
                    var thumb by remember(item.id) { mutableStateOf<Bitmap?>(null) }
                    LaunchedEffect(item.id) { thumb = vm.getThumbnailBitmap(item) }

                    Card(modifier = Modifier.fillMaxWidth().clickable { vm.openPreview(item) }) {
                        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            thumb?.let {
                                Image(
                                    bitmap = it.asImageBitmap(),
                                    contentDescription = item.displayName,
                                    modifier = Modifier.fillMaxWidth().height(90.dp),
                                    contentScale = ContentScale.Crop
                                )
                            }
                            Text("[${item.kind.label}] ${item.displayName}", style = MaterialTheme.typography.labelMedium, maxLines = 2)
                            Text(item.stationObject, style = MaterialTheme.typography.labelSmall)
                            TextButton(onClick = { renamingItem = item; renameText = item.displayName }) {
                                Text("Перейменувати")
                            }
                        }
                    }
                }
            }
        }
    }
}