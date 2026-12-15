package com.example.bgplayer.ui.screens

import android.content.ContentUris
import android.graphics.BitmapFactory
import android.os.Build
import android.provider.MediaStore
import android.util.Size
import android.view.LayoutInflater
import android.widget.FrameLayout
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.example.bgplayer.CapturedMediaItem
import com.example.bgplayer.R
import com.example.bgplayer.ui.components.EmptyStateView
import com.example.bgplayer.ui.components.PlaybackProgressBar
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val TopSheetBackground = Color(0xFF1C1C1E)
private val TopSheetMediaBackground = Color(0xFF121214)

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
                                                            .background(
                                                                    Color.Black.copy(alpha = 0.6f)
                                                            )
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
        CapturedImageViewerSheet(item = imgItem, onDismiss = { viewingCapturedImage = null })
    }

    playingRecordedClip?.let { clipItem ->
        SimpleRecordedVideoPlayerSheet(item = clipItem, onDismiss = { playingRecordedClip = null })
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
                                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
                                                ) {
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
                                    }
                                    .getOrNull()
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
                    imageVector =
                            if (item.isVideo) Icons.Default.Movie else Icons.Default.PhotoCamera,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary.copy(alpha = 0.7f),
                    modifier = Modifier.size(32.dp)
            )
        }
    }
}

@Composable
private fun TopSheetOverlay(
        onBeforeDismiss: () -> Unit = {},
        onDismiss: () -> Unit,
        content: @Composable ColumnScope.() -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val sheetHeight = (LocalConfiguration.current.screenHeightDp * 0.66f).dp
    val sheetHeightPx = with(LocalDensity.current) { sheetHeight.toPx() }.coerceAtLeast(1f)
    val offsetY = remember { Animatable(-sheetHeightPx) }
    var isDismissing by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        offsetY.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
        )
    }

    fun dismissAnimated() {
        if (isDismissing) return
        isDismissing = true
        onBeforeDismiss()
        coroutineScope.launch {
            offsetY.animateTo(
                    targetValue = -sheetHeightPx,
                    animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
            )
            onDismiss()
        }
    }

    val progress = (1f - (-offsetY.value / sheetHeightPx)).coerceIn(0f, 1f)
    val draggableState = rememberDraggableState { delta ->
        if (!isDismissing) {
            coroutineScope.launch {
                val next = (offsetY.value + delta).coerceIn(-sheetHeightPx, 0f)
                offsetY.snapTo(next)
            }
        }
    }

    Dialog(
            onDismissRequest = { dismissAnimated() },
            properties =
                    DialogProperties(
                            usePlatformDefaultWidth = false,
                            decorFitsSystemWindows = false
                    )
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                    modifier =
                            Modifier.fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.65f * progress))
                                    .clickable(
                                            interactionSource =
                                                    remember { MutableInteractionSource() },
                                            indication = null
                                    ) { dismissAnimated() }
            )
            Column(
                    modifier =
                            Modifier.align(Alignment.TopCenter)
                                    .fillMaxWidth()
                                    .height(sheetHeight)
                                    .offset { IntOffset(0, offsetY.value.roundToInt()) }
                                    .clip(
                                            RoundedCornerShape(
                                                    bottomStart = 20.dp,
                                                    bottomEnd = 20.dp
                                            )
                                    )
                                    .background(TopSheetBackground)
                                    .clickable(
                                            interactionSource =
                                                    remember { MutableInteractionSource() },
                                            indication = null
                                    ) {}
                                    .draggable(
                                            state = draggableState,
                                            orientation = Orientation.Vertical,
                                            onDragStopped = { velocity ->
                                                if (offsetY.value < -sheetHeightPx * 0.2f ||
                                                                velocity < -600f
                                                ) {
                                                    dismissAnimated()
                                                } else {
                                                    coroutineScope.launch {
                                                        offsetY.animateTo(
                                                                targetValue = 0f,
                                                                animationSpec =
                                                                        spring(
                                                                                stiffness =
                                                                                        Spring.StiffnessMediumLow
                                                                        )
                                                        )
                                                    }
                                                }
                                            }
                                    )
                                    .statusBarsPadding()
            ) {
                content()
                Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                ) {
                    Box(
                            modifier =
                                    Modifier.size(width = 40.dp, height = 4.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF636366))
                    )
                }
            }
        }
    }
}

@Composable
private fun CapturedImageViewerSheet(item: CapturedMediaItem, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val imageBitmap by
            produceState<ImageBitmap?>(initialValue = null, item.uri) {
                value =
                        withContext(Dispatchers.IO) {
                            runCatching {
                                        context.contentResolver.openInputStream(item.uri)?.use {
                                                stream ->
                                            BitmapFactory.decodeStream(stream)?.asImageBitmap()
                                        }
                                    }
                                    .getOrNull()
                        }
            }

    TopSheetOverlay(onDismiss = onDismiss) {
        Text(
                text = item.name,
                color = Color.White,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
        )
        Box(
                modifier = Modifier.fillMaxWidth().weight(1f).background(TopSheetMediaBackground),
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

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
private fun SimpleRecordedVideoPlayerSheet(item: CapturedMediaItem, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val clipPlayer =
            remember(item.uri) {
                ExoPlayer.Builder(context).build().apply {
                    setMediaItem(MediaItem.fromUri(item.uri))
                    prepare()
                    playWhenReady = true
                }
            }

    var isPlaying by remember(clipPlayer) { mutableStateOf(true) }
    var isEnded by remember(clipPlayer) { mutableStateOf(false) }
    var isMuted by remember(clipPlayer) { mutableStateOf(false) }
    var currentPosMs by remember(clipPlayer) { mutableStateOf(0L) }
    var totalDurMs by remember(clipPlayer) { mutableStateOf(0L) }
    var isDraggingSlider by remember(clipPlayer) { mutableStateOf(false) }
    var sliderPosMs by remember(clipPlayer) { mutableStateOf(0f) }

    fun togglePlayOrReplay() {
        when {
            clipPlayer.playbackState == Player.STATE_ENDED -> {
                clipPlayer.seekTo(0L)
                clipPlayer.play()
                isEnded = false
            }
            clipPlayer.isPlaying -> clipPlayer.pause()
            else -> clipPlayer.play()
        }
    }

    DisposableEffect(clipPlayer) {
        val listener =
                object : Player.Listener {
                    override fun onIsPlayingChanged(playing: Boolean) {
                        isPlaying = playing
                        if (playing) isEnded = false
                    }

                    override fun onPlaybackStateChanged(playbackState: Int) {
                        isPlaying = clipPlayer.isPlaying
                        isEnded = playbackState == Player.STATE_ENDED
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

    TopSheetOverlay(onBeforeDismiss = { clipPlayer.pause() }, onDismiss = onDismiss) {
        Text(
                text = item.name,
                color = Color.White,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
        )
        Box(
                modifier =
                        Modifier.fillMaxWidth()
                                .weight(1f)
                                .background(TopSheetMediaBackground)
                                .clickable { togglePlayOrReplay() },
                contentAlignment = Alignment.Center
        ) {
            AndroidView(
                    factory = { ctx ->
                        val view =
                                LayoutInflater.from(ctx)
                                        .inflate(
                                                R.layout.view_texture_player,
                                                FrameLayout(ctx),
                                                false
                                        ) as
                                        PlayerView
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
                            imageVector =
                                    if (isEnded) Icons.Default.Replay else Icons.Default.PlayArrow,
                            contentDescription = if (isEnded) "Replay" else "Play",
                            tint = Color.White,
                            modifier = Modifier.size(34.dp)
                    )
                }
            }
        }
        Column(
                modifier =
                        Modifier.fillMaxWidth()
                                .background(TopSheetBackground)
                                .padding(horizontal = 16.dp, vertical = 6.dp)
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
                    horizontalArrangement =
                            Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { togglePlayOrReplay() }) {
                    Icon(
                            imageVector =
                                    when {
                                        isEnded -> Icons.Default.Replay
                                        isPlaying -> Icons.Default.Pause
                                        else -> Icons.Default.PlayArrow
                                    },
                            contentDescription =
                                    when {
                                        isEnded -> "Replay"
                                        isPlaying -> "Pause"
                                        else -> "Play"
                                    },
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
                            tint = if (isMuted) MaterialTheme.colorScheme.error else Color.White
                    )
                }
            }
        }
    }
}
