package com.example.bgplayer.ui.screens

import android.content.ContentUris
import android.graphics.BitmapFactory
import android.os.Build
import android.provider.MediaStore
import android.util.Size
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.example.bgplayer.CapturedMediaItem
import com.example.bgplayer.ui.components.EmptyStateView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun CapturesScreen(
    capturedItems: List<CapturedMediaItem>,
    onPauseMainPlayer: () -> Unit,
    modifier: Modifier = Modifier
) {
    var viewingCapturedImage by remember { mutableStateOf<CapturedMediaItem?>(null) }
    var playingRecordedClip by remember { mutableStateOf<CapturedMediaItem?>(null) }

    Column(modifier = modifier.fillMaxSize().padding(16.dp)) {
        val columns = if (LocalConfiguration.current.screenWidthDp >= 600) 4 else 2
        if (capturedItems.isEmpty()) {
            EmptyStateView(
                icon = Icons.Default.PhotoCamera,
                title = "No Captures Yet",
                subtitle = "Screenshots and recorded clips will appear here."
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                gridItems(capturedItems, key = { it.uri.toString() }) { item ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF181A24)),
                        modifier =
                            Modifier.fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    if (item.isVideo) {
                                        onPauseMainPlayer()
                                        playingRecordedClip = item
                                    } else {
                                        viewingCapturedImage = item
                                    }
                                }
                    ) {
                        Column {
                            Box(
                                modifier =
                                    Modifier.fillMaxWidth()
                                        .aspectRatio(16f / 9f)
                                        .background(Color.Black)
                            ) {
                                CapturedMediaThumbnail(
                                    item = item,
                                    modifier = Modifier.fillMaxSize()
                                )
                                if (item.isVideo) {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = "Video",
                                        tint = Color.White,
                                        modifier =
                                            Modifier.align(Alignment.Center)
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .background(Color.Black.copy(alpha = 0.6f))
                                                .padding(4.dp)
                                    )
                                }
                            }
                            Text(
                                text = item.name,
                                color = Color.White,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    viewingCapturedImage?.let { imgItem ->
        CapturedImageViewerDialog(
            item = imgItem,
            onDismiss = { viewingCapturedImage = null }
        )
    }

    playingRecordedClip?.let { clipItem ->
        SimpleRecordedVideoPlayerDialog(
            item = clipItem,
            onDismiss = { playingRecordedClip = null }
        )
    }
}

@Composable
private fun CapturedMediaThumbnail(item: CapturedMediaItem, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val thumbnail by
        produceState<ImageBitmap?>(initialValue = null, item.uri) {
            value =
                withContext(Dispatchers.IO) {
                    runCatching {
                        val bmp =
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                context.contentResolver.loadThumbnail(
                                    item.uri,
                                    Size(320, 180),
                                    null
                                )
                            } else if (item.isVideo) {
                                @Suppress("DEPRECATION")
                                MediaStore.Video.Thumbnails.getThumbnail(
                                    context.contentResolver,
                                    ContentUris.parseId(item.uri),
                                    MediaStore.Video.Thumbnails.MINI_KIND,
                                    null
                                )
                            } else {
                                @Suppress("DEPRECATION")
                                MediaStore.Images.Thumbnails.getThumbnail(
                                    context.contentResolver,
                                    ContentUris.parseId(item.uri),
                                    MediaStore.Images.Thumbnails.MINI_KIND,
                                    null
                                )
                            }
                        bmp?.asImageBitmap()
                    }.getOrNull()
                }
        }
    val bmp = thumbnail
    if (bmp != null) {
        Image(
            bitmap = bmp,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        Box(
            modifier = modifier.background(Color(0xFF101218)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (item.isVideo) Icons.Default.Movie else Icons.Default.PhotoCamera,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary.copy(alpha = 0.7f),
                modifier = Modifier.size(32.dp)
            )
        }
    }
}

@Composable
private fun CapturedImageViewerDialog(item: CapturedMediaItem, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val imageBitmap by
        produceState<ImageBitmap?>(initialValue = null, item.uri) {
            value =
                withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(item.uri)?.use { stream ->
                            BitmapFactory.decodeStream(stream)?.asImageBitmap()
                        }
                    }.getOrNull()
                }
        }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
            val bmp = imageBitmap
            if (bmp != null) {
                Image(
                    bitmap = bmp,
                    contentDescription = item.name,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier =
                    Modifier.align(Alignment.TopStart)
                        .padding(16.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.6f))
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Close",
                    tint = Color.White
                )
            }
        }
    }
}

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
private fun SimpleRecordedVideoPlayerDialog(item: CapturedMediaItem, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val clipPlayer = remember(item.uri) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(item.uri))
            prepare()
            playWhenReady = true
        }
    }
    DisposableEffect(clipPlayer) {
        onDispose { clipPlayer.release() }
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = true
                        keepScreenOn = true
                        player = clipPlayer
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
            IconButton(
                onClick = onDismiss,
                modifier =
                    Modifier.align(Alignment.TopStart)
                        .padding(16.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.6f))
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Close",
                    tint = Color.White
                )
            }
        }
    }
}
