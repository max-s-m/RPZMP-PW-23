package com.example.pw23.ui

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.pw23.model.MediaKind
import com.example.pw23.viewmodel.MediaGalleryViewModel

@Composable
fun MediaLevel1(vm: MediaGalleryViewModel = viewModel()) {
    val items by vm.visibleMedia.collectAsState()
    val status by vm.statusMessage.collectAsState()
    val photosOnly = items.filter { it.kind == MediaKind.PHOTO }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { vm.importFile(it) }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Базовий: завантаження та оптимізація фото", style = MaterialTheme.typography.titleMedium)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { imagePicker.launch("image/*") }, modifier = Modifier.weight(1f)) {
                Text("Обрати фото")
            }
            OutlinedButton(onClick = { vm.generateEmulatorSamples() }, modifier = Modifier.weight(1f)) {
                Text("Тест-фото")
            }
        }
        Text(status, style = MaterialTheme.typography.bodySmall)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(photosOnly, key = { it.id }) { item ->
                var bmp by remember(item.id) { mutableStateOf<Bitmap?>(null) }
                LaunchedEffect(item.id) { bmp = vm.getThumbnailBitmap(item) }
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("${item.displayName} (${item.sizeKb} КБ)", style = MaterialTheme.typography.titleSmall)
                        bmp?.let {
                            Image(
                                bitmap = it.asImageBitmap(),
                                contentDescription = item.displayName,
                                modifier = Modifier.fillMaxWidth().height(140.dp),
                                contentScale = ContentScale.Crop
                            )
                        }
                    }
                }
            }
        }
    }
}