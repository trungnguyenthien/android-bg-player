package com.example.bgplayer.ui.screens

import android.content.ContentUris
import android.graphics.BitmapFactory
import android.os.Build
import android.provider.MediaStore
import android.util.Size
import android.view.LayoutInflater
import android.widget.FrameLayout
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.example.bgplayer.CapturedMediaItem
import com.example.bgplayer.R
import com.example.bgplayer.ui.components.EmptyStateView
import com.example.bgplayer.ui.components.PlaybackProgressBar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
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
        CapturedImageViewerSheet(
            item = imgItem,
            onDismiss = { viewingCapturedImage = null }
        )
    }

    playingRecordedClip?.let { clipItem ->
        SimpleRecordedVideoPlayerSheet(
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CapturedImageViewerSheet(item: CapturedMediaItem, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val coroutineScope = rememberCoroutineScope()
    val sheetHeight = (LocalConfiguration.current.screenHeightDp * 0.66f).dp

    fun dismissAnimated() {
        coroutineScope.launch { sheetState.hide() }.invokeOnCompletion {
            if (!sheetState.isVisible) onDismiss()
        }
    }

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

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        containerColor = Color(0xFF14161F),
        scrimColor = Color.Black.copy(alpha = 0.65f),
        dragHandle = { BottomSheetDefaults.DragHandle(color = Color(0xFF6A6E82)) }
    ) {
        Column(modifier = Modifier.fillMaxWidth().height(sheetHeight)) {
            SheetViewerHeader(
                title = item.name,
                onClose = { dismissAnimated() }
            )
            Box(
                modifier = Modifier.fillMaxWidth().weight(1f).background(Color.Black),
                contentAlignment = Alignment.Center
            ) {
                val bmp = imageBitmap
                if (bmp != null) {
                    Image(
                        bitmap = bmp,
                        contentDescription = item.name,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.secondary)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
private fun SimpleRecordedVideoPlayerSheet(item: CapturedMediaItem, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val coroutineScope = rememberCoroutineScope()
    val sheetHeight = (LocalConfiguration.current.screenHeightDp * 0.66f).dp

    val clipPlayer =
        remember(item.uri) {
            ExoPlayer.Builder(context).build().apply {
                setMediaItem(MediaItem.fromUri(item.uri))
                prepare()
                playWhenReady = true
            }
        }

    var isPlaying by remember(clipPlayer) { mutableStateOf(true) }
    var isMuted by remember(clipPlayer) { mutableStateOf(false) }
    var currentPosMs by remember(clipPlayer) { mutableStateOf(0L) }
    var totalDurMs by remember(clipPlayer) { mutableStateOf(0L) }
    var isDraggingSlider by remember(clipPlayer) { mutableStateOf(false) }
    var sliderPosMs by remember(clipPlayer) { mutableStateOf(0f) }

    fun dismissAnimated() {
        clipPlayer.pause()
        coroutineScope.launch { sheetState.hide() }.invokeOnCompletion {
            if (!sheetState.isVisible) onDismiss()
        }
    }

    DisposableEffect(clipPlayer) {
        val listener =
            object : Player.Listener {
                override fun onIsPlayingChanged(playing: Boolean) {
                    isPlaying = playing
                }

                override fun onPlaybackStateChanged(playbackState: Int) {
                    isPlaying = clipPlayer.isPlaying
                }
            }
        clipPlayer.addListener(listener)
        onDispose {
            clipPlayer.removeListener(listener)
            clipPlayer.release()
        }
    }

    LaunchedEffect(clipPlayer) {
        while (true) {
            if (!isDraggingSlider) {
                currentPosMs = clipPlayer.currentPosition.coerceAtLeast(0L)
                totalDurMs = clipPlayer.duration.coerceAtLeast(0L)
            }
            delay(250)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        containerColor = Color(0xFF14161F),
        scrimColor = Color.Black.copy(alpha = 0.65f),
        dragHandle = { BottomSheetDefaults.DragHandle(color = Color(0xFF6A6E82)) }
    ) {
        Column(modifier = Modifier.fillMaxWidth().height(sheetHeight)) {
            SheetViewerHeader(
                title = item.name,
                onClose = { dismissAnimated() }
            )
            Box(
                modifier =
                    Modifier.fillMaxWidth()
                        .weight(1f)
                        .background(Color.Black)
                        .clickable {
                            if (clipPlayer.isPlaying) clipPlayer.pause() else clipPlayer.play()
                        },
                contentAlignment = Alignment.Center
            ) {
                AndroidView(
                    factory = { ctx ->
                        val view =
                            LayoutInflater.from(ctx).inflate(
                                R.layout.view_texture_player,
                                FrameLayout(ctx),
                                false
                            ) as PlayerView
                        view.apply {
                            useController = false
                            keepScreenOn = true
                            isClickable = false
                            isFocusable = false
                            setOnTouchListener { _, _ -> false }
                            player = clipPlayer
                        }
                    },
                    update = { playerView ->
                        if (playerView.player !== clipPlayer) {
                            playerView.player = clipPlayer
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
                if (!isPlaying) {
                    Box(
                        modifier =
                            Modifier.size(56.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.6f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Play",
                            tint = Color.White,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
            }
            Column(
                modifier =
                    Modifier.fillMaxWidth()
                        .background(Color(0xFF14161F))
                        .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                PlaybackProgressBar(
                    currentPosMs = currentPosMs,
                    totalDurMs = totalDurMs,
                    isDragging = isDraggingSlider,
                    sliderPosMs = sliderPosMs,
                    onValueChange = {
                        isDraggingSlider = true
                        sliderPosMs = it
                    },
                    onValueChangeFinished = {
                        clipPlayer.seekTo(sliderPosMs.toLong())
                        currentPosMs = sliderPosMs.toLong()
                        isDraggingSlider = false
                    },
                    sliderHeight = 20.dp,
                    timeTextColor = Color(0xFFCCCCCC)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            if (clipPlayer.isPlaying) clipPlayer.pause() else clipPlayer.play()
                        }
                    ) {
                        Icon(
                            imageVector =
                                if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            val nextMuted = !isMuted
                            clipPlayer.volume = if (nextMuted) 0f else 1f
                            isMuted = nextMuted
                        }
                    ) {
                        Icon(
                            imageVector =
                                if (isMuted) Icons.AutoMirrored.Filled.VolumeOff
                                else Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = if (isMuted) "Unmute" else "Mute",
                            tint =
                                if (isMuted) MaterialTheme.colorScheme.error else Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SheetViewerHeader(
    title: String,
    onClose: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            color = Color.White,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = onClose) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Close",
                tint = Color.White
            )
        }
    }
}
