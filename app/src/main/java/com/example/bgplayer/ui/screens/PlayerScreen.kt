package com.example.bgplayer.ui.screens

import android.content.Context
import android.media.AudioManager
import android.media.MediaMetadataRetriever
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.ui.PlayerView
import com.example.bgplayer.MediaCaptureHelper
import com.example.bgplayer.ui.components.EmptyStateView
import com.example.bgplayer.ui.components.PlaybackProgressBar
import com.example.bgplayer.ui.components.formatDuration
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
fun PlayerScreen(
    controller: MediaController?,
    isFullscreen: Boolean,
    isPlaying: Boolean,
    isEnded: Boolean,
    hasMediaItem: Boolean,
    currentTitle: String?,
    playbackSpeed: Float,
    isLooping: Boolean,
    isMuted: Boolean,
    onPlaybackSpeedChange: (Float) -> Unit,
    onLoopingChange: (Boolean) -> Unit,
    onMutedChange: (Boolean) -> Unit,
    onSetFullscreen: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var speedMenuExpanded by remember { mutableStateOf(false) }
    var seekFeedback by remember { mutableStateOf<String?>(null) }
    var showFullscreenControls by remember { mutableStateOf(true) }
    var currentPosMs by remember { mutableStateOf(0L) }
    var totalDurMs by remember { mutableStateOf(0L) }
    var isDraggingSlider by remember { mutableStateOf(false) }
    var sliderPosMs by remember { mutableStateOf(0f) }
    var seekPreviewBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var seekPreviewTargetMs by remember { mutableStateOf<Long?>(null) }
    var isRecordingClip by remember { mutableStateOf(false) }
    var recordStartMs by remember { mutableStateOf(0L) }

    val currentIsFullscreen by rememberUpdatedState(isFullscreen)
    val currentController by rememberUpdatedState(controller)
    val currentOnSetFullscreen by rememberUpdatedState(onSetFullscreen)

    fun resumeWithRewind(c: MediaController) {
        if (c.playbackState == Player.STATE_ENDED) {
            c.seekTo(0L)
        } else {
            c.seekTo((c.currentPosition - 1000L).coerceAtLeast(0L))
        }
        c.play()
    }

    fun playOrReplay(c: MediaController) {
        if (c.playbackState == Player.STATE_ENDED) {
            c.seekTo(0L)
        }
        c.play()
    }

    val showReplay = isEnded && !isLooping

    LaunchedEffect(controller, isFullscreen) {
        while (controller != null) {
            if (!isDraggingSlider) {
                currentPosMs = controller.currentPosition.coerceAtLeast(0L)
                totalDurMs = controller.duration.coerceAtLeast(0L)
            }
            delay(500)
        }
    }

    LaunchedEffect(seekPreviewTargetMs) {
        val targetMs = seekPreviewTargetMs
        val uri = controller?.currentMediaItem?.localConfiguration?.uri
        if (targetMs == null || uri == null) {
            seekPreviewBitmap = null
            return@LaunchedEffect
        }
        delay(80)
        seekPreviewBitmap =
            withContext(Dispatchers.IO) {
                runCatching {
                    val retriever = MediaMetadataRetriever()
                    try {
                        retriever.setDataSource(context, uri)
                        retriever
                            .getFrameAtTime(
                                targetMs * 1000L,
                                MediaMetadataRetriever.OPTION_CLOSEST_SYNC
                            )
                            ?.asImageBitmap()
                    } finally {
                        retriever.release()
                    }
                }.getOrNull()
            }
    }

    LaunchedEffect(isFullscreen) {
        if (isFullscreen) showFullscreenControls = true
    }

    LaunchedEffect(isFullscreen, showFullscreenControls, isDraggingSlider, isPlaying) {
        if (isFullscreen && showFullscreenControls && !isDraggingSlider) {
            delay(1500)
            showFullscreenControls = false
        }
    }

    LaunchedEffect(seekFeedback) {
        if (seekFeedback != null) {
            delay(700)
            seekFeedback = null
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        if (hasMediaItem && controller != null) {
            Box(
                modifier =
                    if (isFullscreen) {
                        Modifier.fillMaxSize().background(Color.Black)
                    } else {
                        Modifier.fillMaxWidth().weight(1f).background(Color.Black)
                    },
                contentAlignment = Alignment.Center
            ) {
                val fullscreenBarHeight =
                    WindowInsets.statusBars
                        .asPaddingValues()
                        .calculateTopPadding()
                        .coerceAtLeast(24.dp)

                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            useController = true
                            controllerShowTimeoutMs = 1500
                            keepScreenOn = true
                            player = currentController
                            setFullscreenButtonClickListener {
                                currentOnSetFullscreen(!currentIsFullscreen)
                            }

                            val gestureDetector =
                                GestureDetector(
                                    ctx,
                                    object : GestureDetector.SimpleOnGestureListener() {
                                        override fun onSingleTapConfirmed(
                                            e: MotionEvent
                                        ): Boolean {
                                            val ctrl = currentController ?: return true
                                            val inCenterThird =
                                                e.x in (width / 3f)..(2f * width / 3f)
                                            if (inCenterThird) {
                                                if (ctrl.isPlaying) {
                                                    ctrl.pause()
                                                } else {
                                                    resumeWithRewind(ctrl)
                                                }
                                                if (currentIsFullscreen) {
                                                    showFullscreenControls = true
                                                }
                                            } else if (currentIsFullscreen) {
                                                showFullscreenControls = !showFullscreenControls
                                            }
                                            return true
                                        }

                                        override fun onDoubleTap(e: MotionEvent): Boolean {
                                            val ctrl = currentController ?: return true
                                            val isLeft = e.x < width / 2f
                                            if (isLeft) {
                                                val target =
                                                    (ctrl.currentPosition - 10_000L)
                                                        .coerceAtLeast(0L)
                                                ctrl.seekTo(target)
                                                seekFeedback = "-10s"
                                            } else {
                                                val dur = ctrl.duration.coerceAtLeast(0L)
                                                val target =
                                                    if (dur > 0L) {
                                                        (ctrl.currentPosition + 10_000L)
                                                            .coerceAtMost(dur)
                                                    } else {
                                                        ctrl.currentPosition + 10_000L
                                                    }
                                                ctrl.seekTo(target)
                                                seekFeedback = "+10s"
                                            }
                                            return true
                                        }
                                    }
                                )
                            val touchSlop = ViewConfiguration.get(ctx).scaledTouchSlop
                            val audioManager =
                                ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                            var downX = 0f
                            var downY = 0f
                            var lastY = 0f
                            var isAdjustingBrightness = false
                            var isAdjustingVolume = false
                            var isSeekingHorizontal = false
                            var seekStartPosMs = 0L
                            var seekTargetMs = 0L
                            var volumeAcc = 0f

                            setOnTouchListener { _, event ->
                                val ctrl = currentController ?: return@setOnTouchListener false
                                gestureDetector.onTouchEvent(event)
                                when (event.actionMasked) {
                                    MotionEvent.ACTION_DOWN -> {
                                        downX = event.x
                                        downY = event.y
                                        lastY = event.y
                                        isAdjustingBrightness = false
                                        isAdjustingVolume = false
                                        isSeekingHorizontal = false
                                        seekStartPosMs = ctrl.currentPosition
                                        seekTargetMs = seekStartPosMs
                                        volumeAcc =
                                            audioManager
                                                .getStreamVolume(AudioManager.STREAM_MUSIC)
                                                .toFloat()
                                    }
                                    MotionEvent.ACTION_MOVE -> {
                                        val dx = event.x - downX
                                        val dyTotal = event.y - downY
                                        if (!isAdjustingBrightness &&
                                            !isAdjustingVolume &&
                                            !isSeekingHorizontal
                                        ) {
                                            val edgeMarginPx =
                                                80f * ctx.resources.displayMetrics.density
                                            val inVerticalSafeZone =
                                                !currentIsFullscreen ||
                                                    (downY > edgeMarginPx &&
                                                        downY < height - edgeMarginPx)
                                            if (inVerticalSafeZone &&
                                                abs(dyTotal) > touchSlop &&
                                                abs(dyTotal) > abs(dx)
                                            ) {
                                                if (downX < width / 2f) {
                                                    isAdjustingBrightness = true
                                                } else {
                                                    isAdjustingVolume = true
                                                }
                                            } else if (abs(dx) > touchSlop &&
                                                abs(dx) > abs(dyTotal)
                                            ) {
                                                isSeekingHorizontal = true
                                            }
                                        }
                                        val dy = event.y - lastY
                                        if (isAdjustingBrightness && height > 0) {
                                            val activity = ctx as? ComponentActivity
                                            val window = activity?.window
                                            if (window != null) {
                                                val lp = window.attributes
                                                val current =
                                                    if (lp.screenBrightness < 0f) 0.5f
                                                    else lp.screenBrightness
                                                val next =
                                                    (current - dy / height.toFloat())
                                                        .coerceIn(0.01f, 1.0f)
                                                lp.screenBrightness = next
                                                window.attributes = lp
                                                seekFeedback =
                                                    "BRIGHTNESS:${(next * 100).toInt()}%"
                                            }
                                        } else if (isAdjustingVolume && height > 0) {
                                            val maxVol =
                                                audioManager
                                                    .getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                                                    .coerceAtLeast(1)
                                            volumeAcc =
                                                (volumeAcc -
                                                    (dy / height.toFloat()) * maxVol)
                                                    .coerceIn(0f, maxVol.toFloat())
                                            val nextVol = volumeAcc.toInt()
                                            audioManager.setStreamVolume(
                                                AudioManager.STREAM_MUSIC,
                                                nextVol,
                                                0
                                            )
                                            seekFeedback =
                                                "VOLUME:${(nextVol * 100) / maxVol}%"
                                        } else if (isSeekingHorizontal) {
                                            val density =
                                                ctx.resources.displayMetrics.density
                                                    .coerceAtLeast(1f)
                                            val deltaSec = ((dx / density) / 3f).toLong()
                                            val dur = ctrl.duration.coerceAtLeast(0L)
                                            val rawTarget = seekStartPosMs + deltaSec * 1000L
                                            seekTargetMs =
                                                if (dur > 0L) rawTarget.coerceIn(0L, dur)
                                                else rawTarget.coerceAtLeast(0L)
                                            isDraggingSlider = true
                                            sliderPosMs = seekTargetMs.toFloat()
                                            currentPosMs = seekTargetMs
                                            if (currentIsFullscreen) {
                                                showFullscreenControls = true
                                                seekPreviewTargetMs = seekTargetMs
                                            }
                                            val sign = if (deltaSec >= 0) "+" else ""
                                            seekFeedback =
                                                "$sign${deltaSec}s (${formatDuration(seekTargetMs)})"
                                        }
                                        lastY = event.y
                                    }
                                    MotionEvent.ACTION_UP,
                                    MotionEvent.ACTION_CANCEL -> {
                                        if (isSeekingHorizontal &&
                                            event.actionMasked == MotionEvent.ACTION_UP
                                        ) {
                                            ctrl.seekTo(seekTargetMs)
                                        }
                                        isDraggingSlider = false
                                        seekPreviewTargetMs = null
                                        isAdjustingBrightness = false
                                        isAdjustingVolume = false
                                        isSeekingHorizontal = false
                                    }
                                }
                                true
                            }
                        }
                    },
                    update = { playerView ->
                        playerView.useController = false
                        playerView.hideController()
                        if (playerView.player !== controller) {
                            playerView.player = controller
                        }
                    },
                    modifier =
                        Modifier.fillMaxSize().then(
                            if (isFullscreen) Modifier.padding(vertical = fullscreenBarHeight)
                            else Modifier
                        )
                )

                if (isFullscreen) {
                    Box(
                        modifier =
                            Modifier.align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .height(fullscreenBarHeight)
                                .background(Color(0xFF1B1B1B))
                    )
                    Box(
                        modifier =
                            Modifier.align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(fullscreenBarHeight)
                                .background(Color(0xFF1B1B1B))
                    )
                }

                if (!isPlaying) {
                    Box(
                        modifier =
                            Modifier.align(Alignment.Center)
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.6f))
                                .clickable { resumeWithRewind(controller) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector =
                                if (showReplay) Icons.Default.Replay else Icons.Default.PlayArrow,
                            contentDescription = if (showReplay) "Replay" else "Play",
                            tint = Color.White,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = isFullscreen && showFullscreenControls,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Box(
                            modifier =
                                Modifier.align(Alignment.TopStart)
                                    .padding(16.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(Color.Black.copy(alpha = 0.55f))
                        ) {
                            IconButton(onClick = { onSetFullscreen(false) }) {
                                Icon(
                                    imageVector = Icons.Default.FullscreenExit,
                                    contentDescription = "Exit Fullscreen",
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                        Row(
                            modifier =
                                Modifier.align(Alignment.TopEnd)
                                    .padding(16.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(Color.Black.copy(alpha = 0.55f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box {
                                TextButton(onClick = { speedMenuExpanded = true }) {
                                    Text(
                                        text = "${playbackSpeed}x",
                                        color = MaterialTheme.colorScheme.secondary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                DropdownMenu(
                                    expanded = speedMenuExpanded,
                                    onDismissRequest = { speedMenuExpanded = false }
                                ) {
                                    listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { speed ->
                                        DropdownMenuItem(
                                            text = { Text("${speed}x") },
                                            onClick = {
                                                controller.setPlaybackSpeed(speed)
                                                onPlaybackSpeedChange(speed)
                                                speedMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                            IconButton(
                                onClick = {
                                    val nextMuted = !isMuted
                                    controller.volume = if (nextMuted) 0f else 1f
                                    onMutedChange(nextMuted)
                                }
                            ) {
                                Icon(
                                    imageVector =
                                        if (isMuted) Icons.AutoMirrored.Filled.VolumeOff
                                        else Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = if (isMuted) "Unmute" else "Mute",
                                    tint =
                                        if (isMuted) MaterialTheme.colorScheme.error
                                        else Color.White
                                )
                            }
                        }
                        Column(
                            modifier =
                                Modifier.align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .background(Color.Black.copy(alpha = 0.65f))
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
                                    controller.seekTo(sliderPosMs.toLong())
                                    currentPosMs = sliderPosMs.toLong()
                                    isDraggingSlider = false
                                },
                                sliderHeight = 18.dp,
                                timeTextColor = Color(0xFFCCCCCC)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement =
                                    Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = {
                                        val nextLoop = !isLooping
                                        controller.repeatMode =
                                            if (nextLoop) Player.REPEAT_MODE_ONE
                                            else Player.REPEAT_MODE_OFF
                                        onLoopingChange(nextLoop)
                                    }
                                ) {
                                    Icon(
                                        imageVector =
                                            if (isLooping) Icons.Default.RepeatOne
                                            else Icons.Default.Repeat,
                                        contentDescription =
                                            if (isLooping) "Loop On" else "Loop Off",
                                        tint =
                                            if (isLooping) MaterialTheme.colorScheme.primary
                                            else Color.White,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        if (controller.isPlaying) controller.pause()
                                        else playOrReplay(controller)
                                    }
                                ) {
                                    Icon(
                                        imageVector =
                                            when {
                                                showReplay -> Icons.Default.Replay
                                                isPlaying -> Icons.Default.Pause
                                                else -> Icons.Default.PlayArrow
                                            },
                                        contentDescription =
                                            when {
                                                showReplay -> "Replay"
                                                isPlaying -> "Pause"
                                                else -> "Play"
                                            },
                                        tint = Color.White,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                seekFeedback?.let { label ->
                    val isHorizontalSeek = label.contains("(")
                    val align =
                        when {
                            isHorizontalSeek -> Alignment.TopCenter
                            label.startsWith("-") || label.startsWith("BRIGHTNESS:") ->
                                Alignment.CenterStart
                            else -> Alignment.CenterEnd
                        }
                    val boxPadding =
                        if (isHorizontalSeek) Modifier.padding(top = 64.dp)
                        else Modifier.padding(horizontal = 32.dp)
                    Box(
                        modifier =
                            Modifier.align(align)
                                .then(boxPadding)
                                .clip(RoundedCornerShape(24.dp))
                                .background(Color.Black.copy(alpha = 0.7f))
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        when {
                            label.startsWith("BRIGHTNESS:") -> {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Brightness6,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = label.removePrefix("BRIGHTNESS:"),
                                        color = Color.White,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            label.startsWith("VOLUME:") -> {
                                val pct = label.removePrefix("VOLUME:")
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector =
                                            if (pct == "0%") Icons.AutoMirrored.Filled.VolumeOff
                                            else Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = pct,
                                        color = Color.White,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            else -> {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    if (isFullscreen && seekPreviewTargetMs != null) {
                                        seekPreviewBitmap?.let { bmp ->
                                            Image(
                                                bitmap = bmp,
                                                contentDescription = "Seek preview",
                                                contentScale = ContentScale.Crop,
                                                modifier =
                                                    Modifier.size(width = 160.dp, height = 90.dp)
                                                        .clip(RoundedCornerShape(8.dp))
                                            )
                                            Spacer(Modifier.height(6.dp))
                                        }
                                    }
                                    Text(
                                        text = label,
                                        color = Color.White,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (!isFullscreen) {
                Column(
                    modifier =
                        Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = currentTitle ?: "Playing Video",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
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
                            controller.seekTo(sliderPosMs.toLong())
                            currentPosMs = sliderPosMs.toLong()
                            isDraggingSlider = false
                        },
                        sliderHeight = 24.dp,
                        timeTextColor = Color(0xFFAAAAAA)
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box {
                            TextButton(onClick = { speedMenuExpanded = true }) {
                                Text(
                                    text = "${playbackSpeed}x",
                                    color = MaterialTheme.colorScheme.secondary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            DropdownMenu(
                                expanded = speedMenuExpanded,
                                onDismissRequest = { speedMenuExpanded = false }
                            ) {
                                listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { speed ->
                                    DropdownMenuItem(
                                        text = { Text("${speed}x") },
                                        onClick = {
                                            controller.setPlaybackSpeed(speed)
                                            onPlaybackSpeedChange(speed)
                                            speedMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                        IconButton(
                            onClick = {
                                val nextMuted = !isMuted
                                controller.volume = if (nextMuted) 0f else 1f
                                onMutedChange(nextMuted)
                            }
                        ) {
                            Icon(
                                imageVector =
                                    if (isMuted) Icons.AutoMirrored.Filled.VolumeOff
                                    else Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = if (isMuted) "Unmute" else "Mute",
                                tint =
                                    if (isMuted) MaterialTheme.colorScheme.error
                                    else Color.White
                            )
                        }
                        IconButton(
                            onClick = {
                                val nextLoop = !isLooping
                                controller.repeatMode =
                                    if (nextLoop) Player.REPEAT_MODE_ONE
                                    else Player.REPEAT_MODE_OFF
                                onLoopingChange(nextLoop)
                            }
                        ) {
                            Icon(
                                imageVector =
                                    if (isLooping) Icons.Default.RepeatOne
                                    else Icons.Default.Repeat,
                                contentDescription = if (isLooping) "Loop On" else "Loop Off",
                                tint =
                                    if (isLooping) MaterialTheme.colorScheme.primary
                                    else Color.White
                            )
                        }
                        IconButton(
                            onClick = {
                                if (controller.isPlaying) controller.pause()
                                else playOrReplay(controller)
                            }
                        ) {
                            Icon(
                                imageVector =
                                    when {
                                        showReplay -> Icons.Default.Replay
                                        isPlaying -> Icons.Default.Pause
                                        else -> Icons.Default.PlayArrow
                                    },
                                contentDescription =
                                    when {
                                        showReplay -> "Replay"
                                        isPlaying -> "Pause"
                                        else -> "Play"
                                    },
                                tint = Color.White
                            )
                        }
                        IconButton(
                            onClick = {
                                val uri = controller.currentMediaItem?.localConfiguration?.uri
                                if (uri != null) {
                                    val pos = controller.currentPosition
                                    coroutineScope.launch {
                                        val ok =
                                            withContext(Dispatchers.IO) {
                                                MediaCaptureHelper.captureFrameToGallery(
                                                    context,
                                                    uri,
                                                    pos
                                                )
                                            }
                                        val msg =
                                            if (ok) "Saved screenshot to Pictures/DrStrangePlayer"
                                            else "Failed to capture screenshot"
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.PhotoCamera,
                                contentDescription = "Capture Video Image",
                                tint = Color.White
                            )
                        }
                        IconButton(
                            onClick = {
                                val uri = controller.currentMediaItem?.localConfiguration?.uri
                                if (uri != null) {
                                    if (!isRecordingClip) {
                                        recordStartMs = controller.currentPosition
                                        isRecordingClip = true
                                        Toast.makeText(
                                            context,
                                            "Recording clip started",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    } else {
                                        val endMs = controller.currentPosition
                                        val startMs = recordStartMs
                                        isRecordingClip = false
                                        coroutineScope.launch {
                                            val ok =
                                                withContext(Dispatchers.IO) {
                                                    MediaCaptureHelper.trimVideoClipToGallery(
                                                        context,
                                                        uri,
                                                        startMs,
                                                        endMs
                                                    )
                                                }
                                            val msg =
                                                if (ok) "Saved clip to Movies/DrStrangePlayer"
                                                else "Failed to save clip"
                                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector =
                                    if (isRecordingClip) Icons.Default.Stop
                                    else Icons.Default.FiberManualRecord,
                                contentDescription =
                                    if (isRecordingClip) "Stop Recording" else "Record Clip",
                                tint = if (isRecordingClip) Color(0xFFFF3B30) else Color.White
                            )
                        }
                        IconButton(onClick = { onSetFullscreen(true) }) {
                            Icon(
                                imageVector = Icons.Default.Fullscreen,
                                contentDescription = "Fullscreen",
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }
        } else {
            EmptyStateView(
                icon = Icons.Default.Movie,
                title = "Nothing Playing",
                subtitle = "Pick a video from Video, Folder, or History to start watching."
            )
        }
    }
}
