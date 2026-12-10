package com.straylabs.hound.ui.screens

import android.net.Uri
import android.util.Base64
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.straylabs.hound.client.FileItem
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
internal fun PhotoTimeline(
    photos: List<FileItem>,
    baseUrl: String,
    credentials: Pair<String, String>?,
    onPhotoClick: (FileItem) -> Unit
) {
    val context = LocalContext.current
    val groups = remember(photos) {
        val zone = ZoneId.systemDefault()
        photos.sortedByDescending { it.modified }.groupBy {
            if (it.modified > 0) Instant.ofEpochMilli(it.modified).atZone(zone).toLocalDate() else null
        }
    }
    var columns by remember { mutableStateOf(3) }
    val state = rememberLazyGridState()
    if (photos.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No photos found")
        }
        return
    }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("${photos.size} photos", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
            TextButton(onClick = { columns = if (columns == 3) 5 else 3 }) {
                Text(if (columns == 3) "Compact grid" else "Large grid")
            }
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            state = state,
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 88.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            groups.forEach { (date, items) ->
                item(key = "date:$date", span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        date?.format(DateTimeFormatter.ofPattern("EEE, d MMM uuuu")) ?: "Unknown date",
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 14.dp)
                    )
                }
                items(items, key = { "photo:" + it.path }) { photo ->
                    val request = remember(baseUrl, photo, credentials, context) {
                        ImageRequest.Builder(context)
                            .data(baseUrl.trimEnd('/') + "/" + Uri.encode(photo.path.trimStart('/'), "/"))
                            .apply {
                                credentials?.let { (u, p) ->
                                    addHeader("Authorization", "Basic " + Base64.encodeToString("$u:$p".toByteArray(), Base64.NO_WRAP))
                                }
                            }
                            .size(360, 360)
                            .build()
                    }
                    Box(
                        Modifier.aspectRatio(1f).background(MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { onPhotoClick(photo) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Image, contentDescription = null)
                        AsyncImage(model = request, contentDescription = photo.name,
                            contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    }
                }
            }
        }
    }
}
