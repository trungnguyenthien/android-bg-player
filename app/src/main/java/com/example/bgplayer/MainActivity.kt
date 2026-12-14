package com.example.bgplayer

import android.Manifest
import android.content.ComponentName
import android.content.ContentUris
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ViewConfiguration
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LibraryAdd
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.media3.ui.PlayerView
import com.example.bgplayer.ui.PlayerViewModel
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

data class LocalVideo(val uri: Uri, val title: String, val durationMs: Long)

class MainActivity : ComponentActivity() {

        private var controllerFuture: ListenableFuture<MediaController>? = null
        private var mediaController by mutableStateOf<MediaController?>(null)
        private var pendingUri by mutableStateOf<Uri?>(null)

        override fun onCreate(savedInstanceState: Bundle?) {
                super.onCreate(savedInstanceState)
                enableEdgeToEdge()
                handleIncomingIntent(intent)

                setContent {
                        val drStrangeColors =
                                darkColorScheme(
                                        primary = Color(0xFFFF4D29), // Cam đỏ
                                        secondary = Color(0xFFFFB800), // Vàng
                                        tertiary = Color(0xFF2E86FF), // Blue
                                        background = Color(0xFF0A0B0F),
                                        surface = Color(0xFF14161F),
                                        surfaceVariant = Color(0xFF1E2130),
                                        onPrimary = Color.White,
                                        onSecondary = Color(0xFF14161F),
                                        onTertiary = Color.White,
                                        onBackground = Color(0xFFF2F3F7),
                                        onSurface = Color(0xFFF2F3F7)
                                )
                        MaterialTheme(colorScheme = drStrangeColors) {
                                var showSplash by remember {
                                        mutableStateOf(intent?.action != Intent.ACTION_VIEW)
                                }

                                LaunchedEffect(Unit) {
                                        if (showSplash) {
                                                delay(1500)
                                                showSplash = false
                                        }
                                }

                                Box(modifier = Modifier.fillMaxSize()) {
                                        BgPlayerApp(
                                                controller = mediaController,
                                                onPlayUri = { uri, title, startPosMs ->
                                                        playUri(uri, title, startPosMs)
                                                },
                                                onMinimizeToBackground = { moveTaskToBack(true) }
                                        )
                                        if (showSplash) {
                                                androidx.compose.foundation.Image(
                                                        painter =
                                                                painterResource(
                                                                        id = R.drawable.splash_bg
                                                                ),
                                                        contentDescription = "Splash Screen",
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                )
                                        }
                                }
                        }
                }
        }

        override fun onStart() {
                super.onStart()
                val sessionToken =
                        SessionToken(this, ComponentName(this, PlaybackService::class.java))
                val future = MediaController.Builder(this, sessionToken).buildAsync()
                controllerFuture = future
                future.addListener(
                        {
                                val controller = future.get()
                                mediaController = controller
                                pendingUri?.let { uri ->
                                        pendingUri = null
                                        playUri(uri, resolveDisplayName(uri))
                                }
                                        ?: run {
                                                val resumeOnStart =
                                                        getSharedPreferences(
                                                                        "bg_player_settings",
                                                                        MODE_PRIVATE
                                                                )
                                                                .getBoolean(
                                                                        "resume_on_start",
                                                                        false
                                                                )
                                                if (resumeOnStart && controller.mediaItemCount == 0
                                                ) {
                                                        PlaybackHistoryStore(this)
                                                                .getHistory()
                                                                .firstOrNull()
                                                                ?.let { last ->
                                                                        preparePausedUri(
                                                                                Uri.parse(
                                                                                        last.uriString
                                                                                ),
                                                                                last.title,
                                                                                last.positionMs
                                                                        )
                                                                }
                                                }
                                        }
                        },
                        MoreExecutors.directExecutor()
                )
        }

        override fun onStop() {
                controllerFuture?.let { MediaController.releaseFuture(it) }
                controllerFuture = null
                mediaController = null
                super.onStop()
        }

        override fun onNewIntent(intent: Intent) {
                super.onNewIntent(intent)
                setIntent(intent)
                handleIncomingIntent(intent)
        }

        private fun handleIncomingIntent(intent: Intent?) {
                if (intent?.action == Intent.ACTION_VIEW) {
                        val uri = intent.data ?: return
                        val controller = mediaController
                        if (controller != null) {
                                playUri(uri, resolveDisplayName(uri))
                        } else {
                                pendingUri = uri
                        }
                }
        }

        private fun preparePausedUri(uri: Uri, title: String, startPositionMs: Long = 0L) {
                val controller = mediaController ?: return
                val mediaItem =
                        MediaItem.Builder()
                                .setUri(uri)
                                .setMediaMetadata(MediaMetadata.Builder().setTitle(title).build())
                                .build()
                controller.setMediaItem(mediaItem, startPositionMs.coerceAtLeast(0L))
                controller.prepare()
        }

        private fun playUri(uri: Uri, title: String, startPositionMs: Long = 0L) {
                val controller = mediaController ?: return
                val mediaItem =
                        MediaItem.Builder()
                                .setUri(uri)
                                .setMediaMetadata(MediaMetadata.Builder().setTitle(title).build())
                                .build()
                controller.setMediaItem(mediaItem, startPositionMs.coerceAtLeast(0L))
                controller.prepare()
                controller.play()
        }

        private fun resolveDisplayName(uri: Uri): String {
                if (uri.scheme == "content") {
                        contentResolver.query(
                                        uri,
                                        arrayOf(OpenableColumns.DISPLAY_NAME),
                                        null,
                                        null,
                                        null
                                )
                                ?.use { cursor ->
                                        if (cursor.moveToFirst()) {
                                                val idx =
                                                        cursor.getColumnIndex(
                                                                OpenableColumns.DISPLAY_NAME
                                                        )
                                                if (idx >= 0) {
                                                        cursor.getString(idx)?.let {
                                                                return it
                                                        }
                                                }
                                        }
                                }
                }
                return uri.lastPathSegment ?: "Local Video"
        }
}

@OptIn(ExperimentalMaterial3Api::class)
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
fun BgPlayerApp(
        controller: MediaController?,
        onPlayUri: (Uri, String, Long) -> Unit,
        onMinimizeToBackground: () -> Unit,
        playerViewModel: PlayerViewModel = viewModel()
) {
        val context = LocalContext.current
        val uiState by playerViewModel.uiState.collectAsStateWithLifecycle()
        val selectedTab = uiState.selectedTab
        val isGridView = uiState.isGridView
        val isFullscreen = uiState.isFullscreen
        val addedVideos = uiState.addedVideos
        val addedFolders = uiState.addedFolders
        val selectedFolder = uiState.selectedFolder
        val folderVideos = uiState.folderVideos
        val isRefreshingFolder = uiState.isRefreshingFolder
        val historyEntries = uiState.historyEntries

        var isPlaying by remember { mutableStateOf(false) }
        var currentTitle by remember { mutableStateOf<String?>(null) }
        var hasMediaItem by remember { mutableStateOf(false) }
        var playbackSpeed by remember { mutableStateOf(1.0f) }
        var speedMenuExpanded by remember { mutableStateOf(false) }
        var seekFeedback by remember { mutableStateOf<String?>(null) }
        var playerViewRef by remember { mutableStateOf<PlayerView?>(null) }
        var showFullscreenControls by remember { mutableStateOf(true) }
        var isLooping by remember { mutableStateOf(false) }
        var isMuted by remember { mutableStateOf(false) }
        var videoAspectRatio by remember { mutableStateOf(16f / 9f) }
        var isPortraitVideo by remember { mutableStateOf(false) }
        var renameText by remember { mutableStateOf("") }
        var currentPosMs by remember { mutableStateOf(0L) }
        var totalDurMs by remember { mutableStateOf(0L) }
        var isDraggingSlider by remember { mutableStateOf(false) }
        var sliderPosMs by remember { mutableStateOf(0f) }
        var seekPreviewBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
        var seekPreviewTargetMs by remember { mutableStateOf<Long?>(null) }

        val currentIsFullscreen by rememberUpdatedState(isFullscreen)
        val lifecycleOwner = LocalLifecycleOwner.current
        DisposableEffect(lifecycleOwner, selectedFolder) {
                val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME && selectedFolder != null) {
                                playerViewModel.reloadActiveFolder()
                        }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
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
                                                                        MediaMetadataRetriever
                                                                                .OPTION_CLOSEST_SYNC
                                                                )
                                                                ?.asImageBitmap()
                                                } finally {
                                                        retriever.release()
                                                }
                                        }
                                        .getOrNull()
                        }
        }

        fun requestPlay(uri: Uri, title: String) {
                playerViewModel.requestPlay(uri, title, onPlayUri)
        }

        fun resumeWithRewind(c: MediaController) {
                c.seekTo((c.currentPosition - 1000L).coerceAtLeast(0L))
                c.play()
        }

        LaunchedEffect(controller, selectedTab, isFullscreen) {
                while (controller != null && selectedTab == 0) {
                        if (!isDraggingSlider) {
                                currentPosMs = controller.currentPosition.coerceAtLeast(0L)
                                totalDurMs = controller.duration.coerceAtLeast(0L)
                        }
                        delay(500)
                }
        }

        LaunchedEffect(isFullscreen) { if (isFullscreen) showFullscreenControls = true }

        LaunchedEffect(isFullscreen, showFullscreenControls, isDraggingSlider, isPlaying) {
                if (isFullscreen && showFullscreenControls && !isDraggingSlider) {
                        delay(1500)
                        showFullscreenControls = false
                }
        }

        fun saveCurrentProgress() {
                val c = controller ?: return
                val item = c.currentMediaItem ?: return
                val uriStr = item.localConfiguration?.uri?.toString() ?: return
                val title =
                        item.mediaMetadata.title?.toString()
                                ?: item.localConfiguration?.uri?.lastPathSegment ?: "Video"
                playerViewModel.saveProgress(
                        uriString = uriStr,
                        title = title,
                        positionMs = c.currentPosition,
                        durationMs = c.duration.coerceAtLeast(0L)
                )
        }

        LaunchedEffect(isPlaying, controller) {
                while (isPlaying && controller != null) {
                        saveCurrentProgress()
                        delay(2000)
                }
        }

        BackHandler(enabled = isFullscreen) { playerViewModel.setFullscreen(false) }

        BackHandler(enabled = !isFullscreen && uiState.showHistoryScreen) {
                playerViewModel.closeHistory()
        }

        BackHandler(
                enabled =
                        !isFullscreen &&
                                !uiState.showHistoryScreen &&
                                selectedTab == 2 &&
                                selectedFolder != null
        ) { playerViewModel.closeFolder() }

        LaunchedEffect(isFullscreen, isPortraitVideo) {
                val activity = context as? ComponentActivity ?: return@LaunchedEffect
                val window = activity.window
                val insetsController = WindowCompat.getInsetsController(window, window.decorView)
                insetsController.systemBarsBehavior =
                        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                if (isFullscreen) {
                        insetsController.hide(WindowInsetsCompat.Type.statusBars())
                        insetsController.show(WindowInsetsCompat.Type.navigationBars())
                        activity.requestedOrientation =
                                if (isPortraitVideo) {
                                        ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                                } else {
                                        ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                                }
                } else {
                        insetsController.show(WindowInsetsCompat.Type.systemBars())
                        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                }
        }

        LaunchedEffect(seekFeedback) {
                if (seekFeedback != null) {
                        delay(700)
                        seekFeedback = null
                }
        }

        DisposableEffect(controller) {
                if (controller == null) {
                        onDispose {}
                } else {
                        val syncState = {
                                isPlaying = controller.isPlaying
                                hasMediaItem = controller.mediaItemCount > 0
                                playbackSpeed = controller.playbackParameters.speed
                                isLooping = controller.repeatMode == Player.REPEAT_MODE_ONE
                                isMuted = controller.volume == 0f
                                isLooping = controller.repeatMode == Player.REPEAT_MODE_ONE
                                isMuted = controller.volume == 0f
                                currentTitle =
                                        controller.currentMediaItem?.mediaMetadata?.title
                                                ?.toString()
                                                ?: controller
                                                        .currentMediaItem
                                                        ?.localConfiguration
                                                        ?.uri
                                                        ?.lastPathSegment
                        }
                        syncState()
                        val listener =
                                object : Player.Listener {
                                        override fun onIsPlayingChanged(playing: Boolean) =
                                                syncState()
                                        override fun onMediaItemTransition(
                                                mediaItem: MediaItem?,
                                                reason: Int
                                        ) = syncState()
                                        override fun onPlaybackStateChanged(playbackState: Int) =
                                                syncState()
                                        override fun onVideoSizeChanged(videoSize: VideoSize) {
                                                if (videoSize.width > 0 && videoSize.height > 0) {
                                                        val ratio =
                                                                (videoSize.width *
                                                                        videoSize
                                                                                .pixelWidthHeightRatio) /
                                                                        videoSize.height
                                                        videoAspectRatio =
                                                                ratio.coerceIn(0.4f, 2.5f)
                                                        isPortraitVideo = ratio < 1f
                                                }
                                        }
                                }
                        controller.addListener(listener)
                        onDispose { controller.removeListener(listener) }
                }
        }

        val notificationPermissionLauncher =
                rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}

        LaunchedEffect(Unit) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        if (ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.POST_NOTIFICATIONS
                                ) != PackageManager.PERMISSION_GRANTED
                        ) {
                                notificationPermissionLauncher.launch(
                                        Manifest.permission.POST_NOTIFICATIONS
                                )
                        }
                }
        }

        val videoPermission =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        Manifest.permission.READ_MEDIA_VIDEO
                } else {
                        Manifest.permission.READ_EXTERNAL_STORAGE
                }

        var hasVideoPermission by remember {
                mutableStateOf(
                        ContextCompat.checkSelfPermission(context, videoPermission) ==
                                PackageManager.PERMISSION_GRANTED
                )
        }
        var localVideos by remember { mutableStateOf<List<LocalVideo>>(emptyList()) }

        val videoPermissionLauncher =
                rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
                        granted ->
                        hasVideoPermission = granted
                }

        LaunchedEffect(hasVideoPermission) {
                if (hasVideoPermission) {
                        localVideos = queryLocalVideos(context)
                }
        }

        val filePickerLauncher =
                rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
                        uri: Uri? ->
                        uri?.let {
                                runCatching {
                                        context.contentResolver.takePersistableUriPermission(
                                                it,
                                                Intent.FLAG_GRANT_READ_URI_PERMISSION
                                        )
                                }
                                val name = resolveUriDisplayName(context, it)
                                playerViewModel.addVideo(it.toString(), name)
                                if (selectedTab != 1) {
                                        playerViewModel.selectTab(0)
                                        onPlayUri(it, name, 0L)
                                }
                        }
                }

        val folderPickerLauncher =
                rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) {
                        treeUri: Uri? ->
                        treeUri?.let {
                                runCatching {
                                        context.contentResolver.takePersistableUriPermission(
                                                it,
                                                Intent.FLAG_GRANT_READ_URI_PERMISSION
                                        )
                                }
                                val name = it.lastPathSegment?.substringAfterLast(':') ?: "Folder"
                                playerViewModel.addFolder(it.toString(), name)
                        }
                }

        Scaffold(
                topBar = {
                        if (!isFullscreen) {
                                val activeFolder =
                                        if (selectedTab == 2 && !uiState.showHistoryScreen)
                                                selectedFolder
                                        else null
                                if (uiState.showHistoryScreen) {
                                        TopAppBar(
                                                title = { Text("History") },
                                                navigationIcon = {
                                                        IconButton(
                                                                onClick = {
                                                                        playerViewModel
                                                                                .closeHistory()
                                                                }
                                                        ) {
                                                                Icon(
                                                                        imageVector =
                                                                                Icons.AutoMirrored
                                                                                        .Filled
                                                                                        .ArrowBack,
                                                                        contentDescription = "Back",
                                                                        tint = Color.White
                                                                )
                                                        }
                                                },
                                                colors =
                                                        TopAppBarDefaults.topAppBarColors(
                                                                containerColor = Color(0xFF14161F),
                                                                titleContentColor =
                                                                        Color(0xFFF2F3F7)
                                                        ),
                                                actions = {
                                                        if (historyEntries.isNotEmpty()) {
                                                                TextButton(
                                                                        onClick = {
                                                                                playerViewModel
                                                                                        .clearHistory()
                                                                        }
                                                                ) {
                                                                        Text(
                                                                                "Clear All",
                                                                                color =
                                                                                        MaterialTheme
                                                                                                .colorScheme
                                                                                                .primary
                                                                        )
                                                                }
                                                        }
                                                }
                                        )
                                } else if (activeFolder != null) {
                                        TopAppBar(
                                                title = {
                                                        Text(
                                                                text = activeFolder.name,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                        )
                                                },
                                                navigationIcon = {
                                                        IconButton(
                                                                onClick = {
                                                                        playerViewModel
                                                                                .closeFolder()
                                                                }
                                                        ) {
                                                                Icon(
                                                                        imageVector =
                                                                                Icons.AutoMirrored
                                                                                        .Filled
                                                                                        .ArrowBack,
                                                                        contentDescription =
                                                                                "Back to folders",
                                                                        tint = Color.White
                                                                )
                                                        }
                                                },
                                                colors =
                                                        TopAppBarDefaults.topAppBarColors(
                                                                containerColor = Color(0xFF14161F),
                                                                titleContentColor =
                                                                        Color(0xFFF2F3F7)
                                                        ),
                                                actions = {
                                                        IconButton(
                                                                onClick = {
                                                                        playerViewModel
                                                                                .toggleGridView()
                                                                }
                                                        ) {
                                                                Icon(
                                                                        imageVector =
                                                                                if (isGridView)
                                                                                        Icons.AutoMirrored
                                                                                                .Filled
                                                                                                .ViewList
                                                                                else
                                                                                        Icons.Default
                                                                                                .GridView,
                                                                        contentDescription =
                                                                                if (isGridView)
                                                                                        "Switch to list"
                                                                                else
                                                                                        "Switch to grid",
                                                                        tint =
                                                                                MaterialTheme
                                                                                        .colorScheme
                                                                                        .secondary
                                                                )
                                                        }
                                                }
                                        )
                                } else {
                                        TopAppBar(
                                                title = {
                                                        Text(
                                                                if (selectedTab == 3) "History"
                                                                else "DrStrange Player"
                                                        )
                                                },
                                                colors =
                                                        TopAppBarDefaults.topAppBarColors(
                                                                containerColor = Color(0xFF14161F),
                                                                titleContentColor =
                                                                        Color(0xFFF2F3F7)
                                                        ),
                                                actions = {
                                                        when (selectedTab) {
                                                                1 -> {
                                                                        IconButton(
                                                                                onClick = {
                                                                                        filePickerLauncher
                                                                                                .launch(
                                                                                                        arrayOf(
                                                                                                                "video/*"
                                                                                                        )
                                                                                                )
                                                                                }
                                                                        ) {
                                                                                Icon(
                                                                                        Icons.Default
                                                                                                .LibraryAdd,
                                                                                        contentDescription =
                                                                                                "Add Video",
                                                                                        tint =
                                                                                                MaterialTheme
                                                                                                        .colorScheme
                                                                                                        .primary
                                                                                )
                                                                        }
                                                                        IconButton(
                                                                                onClick = {
                                                                                        playerViewModel
                                                                                                .toggleGridView()
                                                                                }
                                                                        ) {
                                                                                Icon(
                                                                                        imageVector =
                                                                                                if (isGridView
                                                                                                )
                                                                                                        Icons.AutoMirrored
                                                                                                                .Filled
                                                                                                                .ViewList
                                                                                                else
                                                                                                        Icons.Default
                                                                                                                .GridView,
                                                                                        contentDescription =
                                                                                                if (isGridView
                                                                                                )
                                                                                                        "Switch to list"
                                                                                                else
                                                                                                        "Switch to grid",
                                                                                        tint =
                                                                                                MaterialTheme
                                                                                                        .colorScheme
                                                                                                        .secondary
                                                                                )
                                                                        }
                                                                }
                                                                2 -> {
                                                                        IconButton(
                                                                                onClick = {
                                                                                        folderPickerLauncher
                                                                                                .launch(
                                                                                                        null
                                                                                                )
                                                                                }
                                                                        ) {
                                                                                Icon(
                                                                                        Icons.Default
                                                                                                .CreateNewFolder,
                                                                                        contentDescription =
                                                                                                "Add Folder",
                                                                                        tint =
                                                                                                MaterialTheme
                                                                                                        .colorScheme
                                                                                                        .secondary
                                                                                )
                                                                        }
                                                                }
                                                                3 -> {
                                                                        // Setting tab has no top
                                                                        // bar actions
                                                                }
                                                                else -> {
                                                                        IconButton(
                                                                                onClick = {
                                                                                        playerViewModel
                                                                                                .openHistory()
                                                                                }
                                                                        ) {
                                                                                Icon(
                                                                                        Icons.Default
                                                                                                .History,
                                                                                        contentDescription =
                                                                                                "History",
                                                                                        tint =
                                                                                                MaterialTheme
                                                                                                        .colorScheme
                                                                                                        .secondary
                                                                                )
                                                                        }
                                                                        IconButton(
                                                                                onClick = {
                                                                                        filePickerLauncher
                                                                                                .launch(
                                                                                                        arrayOf(
                                                                                                                "video/*"
                                                                                                        )
                                                                                                )
                                                                                }
                                                                        ) {
                                                                                Icon(
                                                                                        Icons.Default
                                                                                                .FolderOpen,
                                                                                        contentDescription =
                                                                                                "Open video file",
                                                                                        tint =
                                                                                                MaterialTheme
                                                                                                        .colorScheme
                                                                                                        .secondary
                                                                                )
                                                                        }
                                                                }
                                                        }
                                                }
                                        )
                                }
                        }
                },
                containerColor = MaterialTheme.colorScheme.background,
                bottomBar = {
                        if (!isFullscreen) {
                                val yellow = MaterialTheme.colorScheme.secondary
                                val itemColors =
                                        NavigationBarItemDefaults.colors(
                                                selectedIconColor = yellow,
                                                selectedTextColor = yellow,
                                                unselectedIconColor = yellow.copy(alpha = 0.55f),
                                                unselectedTextColor = yellow.copy(alpha = 0.55f),
                                                indicatorColor = yellow.copy(alpha = 0.16f)
                                        )
                                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                                        NavigationBarItem(
                                                selected = selectedTab == 0,
                                                onClick = { playerViewModel.selectTab(0) },
                                                icon = {
                                                        Icon(
                                                                Icons.Default.PlayArrow,
                                                                contentDescription = null
                                                        )
                                                },
                                                label = { Text("Player") },
                                                colors = itemColors
                                        )
                                        NavigationBarItem(
                                                selected = selectedTab == 1,
                                                onClick = { playerViewModel.selectTab(1) },
                                                icon = {
                                                        Icon(
                                                                Icons.Default.Movie,
                                                                contentDescription = null
                                                        )
                                                },
                                                label = { Text("Video") },
                                                colors = itemColors
                                        )
                                        NavigationBarItem(
                                                selected = selectedTab == 2,
                                                onClick = { playerViewModel.selectTab(2) },
                                                icon = {
                                                        Icon(
                                                                Icons.Default.Folder,
                                                                contentDescription = null
                                                        )
                                                },
                                                label = { Text("Folder") },
                                                colors = itemColors
                                        )
                                        NavigationBarItem(
                                                selected = selectedTab == 3,
                                                onClick = { playerViewModel.selectTab(3) },
                                                icon = {
                                                        Icon(
                                                                Icons.Default.Settings,
                                                                contentDescription = null
                                                        )
                                                },
                                                label = { Text("Setting") },
                                                colors = itemColors
                                        )
                                }
                        }
                }
        ) { innerPadding ->
                Column(
                        modifier =
                                Modifier.fillMaxSize()
                                        .padding(
                                                if (isFullscreen)
                                                        androidx.compose.foundation.layout
                                                                .PaddingValues(0.dp)
                                                else innerPadding
                                        )
                ) {
                        if (uiState.showHistoryScreen) {
                                Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                                        if (historyEntries.isEmpty()) {
                                                EmptyStateView(
                                                        icon = Icons.Default.History,
                                                        title = "No History Yet",
                                                        subtitle =
                                                                "Videos you watch will appear here so you can resume anytime."
                                                )
                                        } else {
                                                LazyColumn(
                                                        verticalArrangement =
                                                                Arrangement.spacedBy(8.dp)
                                                ) {
                                                        items(
                                                                historyEntries,
                                                                key = { it.uriString }
                                                        ) { entry ->
                                                                val dismissState =
                                                                        rememberSwipeToDismissBoxState(
                                                                                confirmValueChange = {
                                                                                        value ->
                                                                                        if (value ==
                                                                                                        SwipeToDismissBoxValue
                                                                                                                .StartToEnd
                                                                                        ) {
                                                                                                playerViewModel
                                                                                                        .removeHistoryEntry(
                                                                                                                entry.uriString
                                                                                                        )
                                                                                                true
                                                                                        } else {
                                                                                                false
                                                                                        }
                                                                                }
                                                                        )
                                                                SwipeToDismissBox(
                                                                        state = dismissState,
                                                                        enableDismissFromEndToStart =
                                                                                false,
                                                                        backgroundContent = {
                                                                                Box(
                                                                                        modifier =
                                                                                                Modifier.fillMaxSize()
                                                                                                        .clip(
                                                                                                                RoundedCornerShape(
                                                                                                                        10.dp
                                                                                                                )
                                                                                                        )
                                                                                                        .background(
                                                                                                                MaterialTheme
                                                                                                                        .colorScheme
                                                                                                                        .primary
                                                                                                                        .copy(
                                                                                                                                alpha =
                                                                                                                                        0.25f
                                                                                                                        )
                                                                                                        )
                                                                                                        .padding(
                                                                                                                horizontal =
                                                                                                                        16.dp
                                                                                                        ),
                                                                                        contentAlignment =
                                                                                                Alignment
                                                                                                        .CenterStart
                                                                                ) {
                                                                                        Icon(
                                                                                                imageVector =
                                                                                                        Icons.Default
                                                                                                                .Delete,
                                                                                                contentDescription =
                                                                                                        "Remove from history",
                                                                                                tint =
                                                                                                        MaterialTheme
                                                                                                                .colorScheme
                                                                                                                .primary
                                                                                        )
                                                                                }
                                                                        }
                                                                ) {
                                                                        Card(
                                                                                colors =
                                                                                        CardDefaults
                                                                                                .cardColors(
                                                                                                        containerColor =
                                                                                                                Color(
                                                                                                                        0xFF18181B
                                                                                                                )
                                                                                                ),
                                                                                modifier =
                                                                                        Modifier.fillMaxWidth()
                                                                                                .clip(
                                                                                                        RoundedCornerShape(
                                                                                                                10.dp
                                                                                                        )
                                                                                                )
                                                                                                .clickable {
                                                                                                        playerViewModel
                                                                                                                .closeHistory()
                                                                                                        playerViewModel
                                                                                                                .selectTab(
                                                                                                                        0
                                                                                                                )
                                                                                                        onPlayUri(
                                                                                                                Uri.parse(
                                                                                                                        entry.uriString
                                                                                                                ),
                                                                                                                entry.title,
                                                                                                                entry.positionMs
                                                                                                        )
                                                                                                }
                                                                        ) {
                                                                                Row(
                                                                                        modifier =
                                                                                                Modifier.padding(
                                                                                                        12.dp
                                                                                                ),
                                                                                        verticalAlignment =
                                                                                                Alignment
                                                                                                        .CenterVertically
                                                                                ) {
                                                                                        Icon(
                                                                                                imageVector =
                                                                                                        Icons.Default
                                                                                                                .History,
                                                                                                contentDescription =
                                                                                                        null,
                                                                                                tint =
                                                                                                        MaterialTheme
                                                                                                                .colorScheme
                                                                                                                .primary,
                                                                                                modifier =
                                                                                                        Modifier.size(
                                                                                                                28.dp
                                                                                                        )
                                                                                        )
                                                                                        Spacer(
                                                                                                Modifier.width(
                                                                                                        12.dp
                                                                                                )
                                                                                        )
                                                                                        Column(
                                                                                                modifier =
                                                                                                        Modifier.weight(
                                                                                                                1f
                                                                                                        )
                                                                                        ) {
                                                                                                Text(
                                                                                                        text =
                                                                                                                entry.title,
                                                                                                        color =
                                                                                                                Color.White,
                                                                                                        style =
                                                                                                                MaterialTheme
                                                                                                                        .typography
                                                                                                                        .bodyLarge,
                                                                                                        maxLines =
                                                                                                                2,
                                                                                                        overflow =
                                                                                                                TextOverflow
                                                                                                                        .Ellipsis
                                                                                                )
                                                                                                val posText =
                                                                                                        formatDuration(
                                                                                                                entry.positionMs
                                                                                                        )
                                                                                                val durText =
                                                                                                        if (entry.durationMs >
                                                                                                                        0L
                                                                                                        )
                                                                                                                " / ${formatDuration(entry.durationMs)}"
                                                                                                        else
                                                                                                                ""
                                                                                                Text(
                                                                                                        text =
                                                                                                                "Resume at $posText$durText",
                                                                                                        color =
                                                                                                                Color(
                                                                                                                        0xFF999999
                                                                                                                ),
                                                                                                        style =
                                                                                                                MaterialTheme
                                                                                                                        .typography
                                                                                                                        .bodySmall
                                                                                                )
                                                                                        }
                                                                                }
                                                                        }
                                                                }
                                                        }
                                                }
                                        }
                                }
                        } else if (selectedTab == 0) {
                                if (hasMediaItem && controller != null) {
                                        Box(
                                                modifier =
                                                        if (isFullscreen) {
                                                                Modifier.fillMaxSize()
                                                                        .background(Color.Black)
                                                        } else {
                                                                Modifier.fillMaxWidth()
                                                                        .weight(1f)
                                                                        .background(Color.Black)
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
                                                                        controllerShowTimeoutMs =
                                                                                1500
                                                                        keepScreenOn = true
                                                                        player = controller
                                                                        playerViewRef = this
                                                                        setFullscreenButtonClickListener {
                                                                                playerViewModel
                                                                                        .setFullscreen(
                                                                                                !currentIsFullscreen
                                                                                        )
                                                                        }

                                                                        val gestureDetector =
                                                                                GestureDetector(
                                                                                        ctx,
                                                                                        object :
                                                                                                GestureDetector.SimpleOnGestureListener() {
                                                                                                override fun onSingleTapConfirmed(
                                                                                                        e:
                                                                                                                MotionEvent
                                                                                                ): Boolean {
                                                                                                        val inCenterThird =
                                                                                                                e.x in
                                                                                                                        (width /
                                                                                                                                3f)..(2f *
                                                                                                                                        width /
                                                                                                                                        3f)
                                                                                                        if (inCenterThird
                                                                                                        ) {
                                                                                                                if (controller
                                                                                                                                .isPlaying
                                                                                                                ) {
                                                                                                                        controller
                                                                                                                                .pause()
                                                                                                                } else {
                                                                                                                        resumeWithRewind(
                                                                                                                                controller
                                                                                                                        )
                                                                                                                }
                                                                                                                if (currentIsFullscreen
                                                                                                                ) {
                                                                                                                        showFullscreenControls =
                                                                                                                                true
                                                                                                                }
                                                                                                        } else if (currentIsFullscreen
                                                                                                        ) {
                                                                                                                showFullscreenControls =
                                                                                                                        !showFullscreenControls
                                                                                                        }
                                                                                                        return true
                                                                                                }

                                                                                                override fun onDoubleTap(
                                                                                                        e:
                                                                                                                MotionEvent
                                                                                                ): Boolean {
                                                                                                        val isLeft =
                                                                                                                e.x <
                                                                                                                        width /
                                                                                                                                2f
                                                                                                        if (isLeft
                                                                                                        ) {
                                                                                                                val target =
                                                                                                                        (controller
                                                                                                                                        .currentPosition -
                                                                                                                                        10_000L)
                                                                                                                                .coerceAtLeast(
                                                                                                                                        0L
                                                                                                                                )
                                                                                                                controller
                                                                                                                        .seekTo(
                                                                                                                                target
                                                                                                                        )
                                                                                                                seekFeedback =
                                                                                                                        "-10s"
                                                                                                        } else {
                                                                                                                val dur =
                                                                                                                        controller
                                                                                                                                .duration
                                                                                                                                .coerceAtLeast(
                                                                                                                                        0L
                                                                                                                                )
                                                                                                                val target =
                                                                                                                        if (dur >
                                                                                                                                        0L
                                                                                                                        ) {
                                                                                                                                (controller
                                                                                                                                                .currentPosition +
                                                                                                                                                10_000L)
                                                                                                                                        .coerceAtMost(
                                                                                                                                                dur
                                                                                                                                        )
                                                                                                                        } else {
                                                                                                                                controller
                                                                                                                                        .currentPosition +
                                                                                                                                        10_000L
                                                                                                                        }
                                                                                                                controller
                                                                                                                        .seekTo(
                                                                                                                                target
                                                                                                                        )
                                                                                                                seekFeedback =
                                                                                                                        "+10s"
                                                                                                        }
                                                                                                        return true
                                                                                                }
                                                                                        }
                                                                                )
                                                                        val touchSlop =
                                                                                ViewConfiguration
                                                                                        .get(ctx)
                                                                                        .scaledTouchSlop
                                                                        val audioManager =
                                                                                ctx.getSystemService(
                                                                                        android.content
                                                                                                .Context
                                                                                                .AUDIO_SERVICE
                                                                                ) as
                                                                                        AudioManager
                                                                        var downX = 0f
                                                                        var downY = 0f
                                                                        var lastY = 0f
                                                                        var isAdjustingBrightness =
                                                                                false
                                                                        var isAdjustingVolume =
                                                                                false
                                                                        var isSeekingHorizontal =
                                                                                false
                                                                        var seekStartPosMs = 0L
                                                                        var seekTargetMs = 0L
                                                                        var volumeAcc = 0f

                                                                        setOnTouchListener {
                                                                                _,
                                                                                event ->
                                                                                gestureDetector
                                                                                        .onTouchEvent(
                                                                                                event
                                                                                        )
                                                                                when (event.actionMasked
                                                                                ) {
                                                                                        MotionEvent
                                                                                                .ACTION_DOWN -> {
                                                                                                downX =
                                                                                                        event.x
                                                                                                downY =
                                                                                                        event.y
                                                                                                lastY =
                                                                                                        event.y
                                                                                                isAdjustingBrightness =
                                                                                                        false
                                                                                                isAdjustingVolume =
                                                                                                        false
                                                                                                isSeekingHorizontal =
                                                                                                        false
                                                                                                seekStartPosMs =
                                                                                                        controller
                                                                                                                .currentPosition
                                                                                                seekTargetMs =
                                                                                                        seekStartPosMs
                                                                                                volumeAcc =
                                                                                                        audioManager
                                                                                                                .getStreamVolume(
                                                                                                                        AudioManager
                                                                                                                                .STREAM_MUSIC
                                                                                                                )
                                                                                                                .toFloat()
                                                                                        }
                                                                                        MotionEvent
                                                                                                .ACTION_MOVE -> {
                                                                                                val dx =
                                                                                                        event.x -
                                                                                                                downX
                                                                                                val dyTotal =
                                                                                                        event.y -
                                                                                                                downY
                                                                                                if (!isAdjustingBrightness &&
                                                                                                                !isAdjustingVolume &&
                                                                                                                !isSeekingHorizontal
                                                                                                ) {
                                                                                                        val edgeMarginPx =
                                                                                                                80f *
                                                                                                                        ctx.resources
                                                                                                                                .displayMetrics
                                                                                                                                .density
                                                                                                        val inVerticalSafeZone =
                                                                                                                !currentIsFullscreen ||
                                                                                                                        (downY >
                                                                                                                                edgeMarginPx &&
                                                                                                                                downY <
                                                                                                                                        height -
                                                                                                                                                edgeMarginPx)
                                                                                                        if (inVerticalSafeZone &&
                                                                                                                        kotlin.math
                                                                                                                                .abs(
                                                                                                                                        dyTotal
                                                                                                                                ) >
                                                                                                                                touchSlop &&
                                                                                                                        kotlin.math
                                                                                                                                .abs(
                                                                                                                                        dyTotal
                                                                                                                                ) >
                                                                                                                                kotlin.math
                                                                                                                                        .abs(
                                                                                                                                                dx
                                                                                                                                        )
                                                                                                        ) {
                                                                                                                if (downX <
                                                                                                                                width /
                                                                                                                                        2f
                                                                                                                ) {
                                                                                                                        isAdjustingBrightness =
                                                                                                                                true
                                                                                                                } else {
                                                                                                                        isAdjustingVolume =
                                                                                                                                true
                                                                                                                }
                                                                                                        } else if (kotlin.math
                                                                                                                        .abs(
                                                                                                                                dx
                                                                                                                        ) >
                                                                                                                        touchSlop &&
                                                                                                                        kotlin.math
                                                                                                                                .abs(
                                                                                                                                        dx
                                                                                                                                ) >
                                                                                                                                kotlin.math
                                                                                                                                        .abs(
                                                                                                                                                dyTotal
                                                                                                                                        )
                                                                                                        ) {
                                                                                                                isSeekingHorizontal =
                                                                                                                        true
                                                                                                        }
                                                                                                }
                                                                                                val dy =
                                                                                                        event.y -
                                                                                                                lastY
                                                                                                if (isAdjustingBrightness &&
                                                                                                                height >
                                                                                                                        0
                                                                                                ) {
                                                                                                        val activity =
                                                                                                                ctx as?
                                                                                                                        ComponentActivity
                                                                                                        val window =
                                                                                                                activity?.window
                                                                                                        if (window !=
                                                                                                                        null
                                                                                                        ) {
                                                                                                                val lp =
                                                                                                                        window.attributes
                                                                                                                val current =
                                                                                                                        if (lp.screenBrightness <
                                                                                                                                        0f
                                                                                                                        )
                                                                                                                                0.5f
                                                                                                                        else
                                                                                                                                lp.screenBrightness
                                                                                                                val next =
                                                                                                                        (current -
                                                                                                                                        dy /
                                                                                                                                                height.toFloat())
                                                                                                                                .coerceIn(
                                                                                                                                        0.01f,
                                                                                                                                        1.0f
                                                                                                                                )
                                                                                                                lp.screenBrightness =
                                                                                                                        next
                                                                                                                window.attributes =
                                                                                                                        lp
                                                                                                                seekFeedback =
                                                                                                                        "BRIGHTNESS:${(next * 100).toInt()}%"
                                                                                                        }
                                                                                                } else if (isAdjustingVolume &&
                                                                                                                height >
                                                                                                                        0
                                                                                                ) {
                                                                                                        val maxVol =
                                                                                                                audioManager
                                                                                                                        .getStreamMaxVolume(
                                                                                                                                AudioManager
                                                                                                                                        .STREAM_MUSIC
                                                                                                                        )
                                                                                                                        .coerceAtLeast(
                                                                                                                                1
                                                                                                                        )
                                                                                                        volumeAcc =
                                                                                                                (volumeAcc -
                                                                                                                                (dy /
                                                                                                                                        height.toFloat()) *
                                                                                                                                        maxVol)
                                                                                                                        .coerceIn(
                                                                                                                                0f,
                                                                                                                                maxVol.toFloat()
                                                                                                                        )
                                                                                                        val nextVol =
                                                                                                                volumeAcc
                                                                                                                        .toInt()
                                                                                                        audioManager
                                                                                                                .setStreamVolume(
                                                                                                                        AudioManager
                                                                                                                                .STREAM_MUSIC,
                                                                                                                        nextVol,
                                                                                                                        0
                                                                                                                )
                                                                                                        seekFeedback =
                                                                                                                "VOLUME:${(nextVol * 100) / maxVol}%"
                                                                                                } else if (isSeekingHorizontal
                                                                                                ) {
                                                                                                        val density =
                                                                                                                ctx.resources
                                                                                                                        .displayMetrics
                                                                                                                        .density
                                                                                                                        .coerceAtLeast(
                                                                                                                                1f
                                                                                                                        )
                                                                                                        val deltaSec =
                                                                                                                ((dx /
                                                                                                                                density) /
                                                                                                                                3f)
                                                                                                                        .toLong()
                                                                                                        val dur =
                                                                                                                controller
                                                                                                                        .duration
                                                                                                                        .coerceAtLeast(
                                                                                                                                0L
                                                                                                                        )
                                                                                                        val rawTarget =
                                                                                                                seekStartPosMs +
                                                                                                                        deltaSec *
                                                                                                                                1000L
                                                                                                        seekTargetMs =
                                                                                                                if (dur >
                                                                                                                                0L
                                                                                                                )
                                                                                                                        rawTarget
                                                                                                                                .coerceIn(
                                                                                                                                        0L,
                                                                                                                                        dur
                                                                                                                                )
                                                                                                                else
                                                                                                                        rawTarget
                                                                                                                                .coerceAtLeast(
                                                                                                                                        0L
                                                                                                                                )
                                                                                                        isDraggingSlider =
                                                                                                                true
                                                                                                        sliderPosMs =
                                                                                                                seekTargetMs
                                                                                                                        .toFloat()
                                                                                                        currentPosMs =
                                                                                                                seekTargetMs
                                                                                                        if (currentIsFullscreen
                                                                                                        ) {
                                                                                                                showFullscreenControls =
                                                                                                                        true
                                                                                                                seekPreviewTargetMs =
                                                                                                                        seekTargetMs
                                                                                                        }
                                                                                                        val sign =
                                                                                                                if (deltaSec >=
                                                                                                                                0
                                                                                                                )
                                                                                                                        "+"
                                                                                                                else
                                                                                                                        ""
                                                                                                        seekFeedback =
                                                                                                                "$sign${deltaSec}s (${formatDuration(seekTargetMs)})"
                                                                                                }
                                                                                                lastY =
                                                                                                        event.y
                                                                                        }
                                                                                        MotionEvent
                                                                                                .ACTION_UP,
                                                                                        MotionEvent
                                                                                                .ACTION_CANCEL -> {
                                                                                                if (isSeekingHorizontal &&
                                                                                                                event.actionMasked ==
                                                                                                                        MotionEvent
                                                                                                                                .ACTION_UP
                                                                                                ) {
                                                                                                        controller
                                                                                                                .seekTo(
                                                                                                                        seekTargetMs
                                                                                                                )
                                                                                                }
                                                                                                isDraggingSlider =
                                                                                                        false
                                                                                                seekPreviewTargetMs =
                                                                                                        null
                                                                                                isAdjustingBrightness =
                                                                                                        false
                                                                                                isAdjustingVolume =
                                                                                                        false
                                                                                                isSeekingHorizontal =
                                                                                                        false
                                                                                        }
                                                                                }
                                                                                when (event.actionMasked
                                                                                ) {
                                                                                        MotionEvent
                                                                                                .ACTION_DOWN -> {
                                                                                                downX =
                                                                                                        event.x
                                                                                                downY =
                                                                                                        event.y
                                                                                                lastY =
                                                                                                        event.y
                                                                                                isAdjustingBrightness =
                                                                                                        false
                                                                                        }
                                                                                        MotionEvent
                                                                                                .ACTION_MOVE -> {
                                                                                                val dx =
                                                                                                        event.x -
                                                                                                                downX
                                                                                                val dyTotal =
                                                                                                        event.y -
                                                                                                                downY
                                                                                                if (!isAdjustingBrightness &&
                                                                                                                !isAdjustingVolume &&
                                                                                                                kotlin.math
                                                                                                                        .abs(
                                                                                                                                dyTotal
                                                                                                                        ) >
                                                                                                                        touchSlop &&
                                                                                                                kotlin.math
                                                                                                                        .abs(
                                                                                                                                dyTotal
                                                                                                                        ) >
                                                                                                                        kotlin.math
                                                                                                                                .abs(
                                                                                                                                        dx
                                                                                                                                )
                                                                                                ) {
                                                                                                        if (downX <
                                                                                                                        width /
                                                                                                                                2f
                                                                                                        ) {
                                                                                                                isAdjustingBrightness =
                                                                                                                        true
                                                                                                        } else {
                                                                                                                isAdjustingVolume =
                                                                                                                        true
                                                                                                        }
                                                                                                }
                                                                                                val dy =
                                                                                                        event.y -
                                                                                                                lastY
                                                                                                if (isAdjustingBrightness &&
                                                                                                                height >
                                                                                                                        0
                                                                                                ) {
                                                                                                        val activity =
                                                                                                                ctx as?
                                                                                                                        ComponentActivity
                                                                                                        val window =
                                                                                                                activity?.window
                                                                                                        if (window !=
                                                                                                                        null
                                                                                                        ) {
                                                                                                                val lp =
                                                                                                                        window.attributes
                                                                                                                val current =
                                                                                                                        if (lp.screenBrightness <
                                                                                                                                        0f
                                                                                                                        )
                                                                                                                                0.5f
                                                                                                                        else
                                                                                                                                lp.screenBrightness
                                                                                                                val next =
                                                                                                                        (current -
                                                                                                                                        dy /
                                                                                                                                                height.toFloat())
                                                                                                                                .coerceIn(
                                                                                                                                        0.01f,
                                                                                                                                        1.0f
                                                                                                                                )
                                                                                                                lp.screenBrightness =
                                                                                                                        next
                                                                                                                window.attributes =
                                                                                                                        lp
                                                                                                                seekFeedback =
                                                                                                                        "BRIGHTNESS:${(next * 100).toInt()}%"
                                                                                                        }
                                                                                                } else if (isAdjustingVolume &&
                                                                                                                height >
                                                                                                                        0
                                                                                                ) {
                                                                                                        val maxVol =
                                                                                                                audioManager
                                                                                                                        .getStreamMaxVolume(
                                                                                                                                AudioManager
                                                                                                                                        .STREAM_MUSIC
                                                                                                                        )
                                                                                                                        .coerceAtLeast(
                                                                                                                                1
                                                                                                                        )
                                                                                                        volumeAcc =
                                                                                                                (volumeAcc -
                                                                                                                                (dy /
                                                                                                                                        height.toFloat()) *
                                                                                                                                        maxVol)
                                                                                                                        .coerceIn(
                                                                                                                                0f,
                                                                                                                                maxVol.toFloat()
                                                                                                                        )
                                                                                                        val nextVol =
                                                                                                                volumeAcc
                                                                                                                        .toInt()
                                                                                                        audioManager
                                                                                                                .setStreamVolume(
                                                                                                                        AudioManager
                                                                                                                                .STREAM_MUSIC,
                                                                                                                        nextVol,
                                                                                                                        0
                                                                                                                )
                                                                                                        seekFeedback =
                                                                                                                "VOLUME:${(nextVol * 100) / maxVol}%"
                                                                                                }
                                                                                                lastY =
                                                                                                        event.y
                                                                                        }
                                                                                        MotionEvent
                                                                                                .ACTION_UP,
                                                                                        MotionEvent
                                                                                                .ACTION_CANCEL -> {
                                                                                                isAdjustingBrightness =
                                                                                                        false
                                                                                                isAdjustingVolume =
                                                                                                        false
                                                                                        }
                                                                                }
                                                                                true
                                                                        }
                                                                }
                                                        },
                                                        update = { playerView ->
                                                                playerViewRef = playerView
                                                                playerView.useController = false
                                                                playerView.hideController()
                                                                if (playerView.player !== controller
                                                                ) {
                                                                        playerView.player =
                                                                                controller
                                                                }
                                                        },
                                                        modifier =
                                                                Modifier.fillMaxSize()
                                                                        .then(
                                                                                if (isFullscreen)
                                                                                        Modifier.padding(
                                                                                                vertical =
                                                                                                        fullscreenBarHeight
                                                                                        )
                                                                                else Modifier
                                                                        )
                                                )
                                                if (isFullscreen) {
                                                        Box(
                                                                modifier =
                                                                        Modifier.align(
                                                                                        Alignment
                                                                                                .TopCenter
                                                                                )
                                                                                .fillMaxWidth()
                                                                                .height(
                                                                                        fullscreenBarHeight
                                                                                )
                                                                                .background(
                                                                                        Color(
                                                                                                0xFF1B1B1B
                                                                                        )
                                                                                )
                                                        )
                                                        Box(
                                                                modifier =
                                                                        Modifier.align(
                                                                                        Alignment
                                                                                                .BottomCenter
                                                                                )
                                                                                .fillMaxWidth()
                                                                                .height(
                                                                                        fullscreenBarHeight
                                                                                )
                                                                                .background(
                                                                                        Color(
                                                                                                0xFF1B1B1B
                                                                                        )
                                                                                )
                                                        )
                                                }

                                                if (!isPlaying) {
                                                        Box(
                                                                modifier =
                                                                        Modifier.align(
                                                                                        Alignment
                                                                                                .Center
                                                                                )
                                                                                .size(64.dp)
                                                                                .clip(
                                                                                        androidx.compose
                                                                                                .foundation
                                                                                                .shape
                                                                                                .CircleShape
                                                                                )
                                                                                .background(
                                                                                        Color.Black
                                                                                                .copy(
                                                                                                        alpha =
                                                                                                                0.6f
                                                                                                )
                                                                                )
                                                                                .clickable {
                                                                                        resumeWithRewind(
                                                                                                controller
                                                                                        )
                                                                                },
                                                                contentAlignment = Alignment.Center
                                                        ) {
                                                                Icon(
                                                                        imageVector =
                                                                                Icons.Default
                                                                                        .PlayArrow,
                                                                        contentDescription = "Play",
                                                                        tint = Color.White,
                                                                        modifier =
                                                                                Modifier.size(40.dp)
                                                                )
                                                        }
                                                }

                                                androidx.compose.animation.AnimatedVisibility(
                                                        visible =
                                                                isFullscreen &&
                                                                        showFullscreenControls,
                                                        enter = fadeIn(),
                                                        exit = fadeOut(),
                                                        modifier = Modifier.fillMaxSize()
                                                ) {
                                                        Box(modifier = Modifier.fillMaxSize()) {
                                                                Box(
                                                                        modifier =
                                                                                Modifier.align(
                                                                                                Alignment
                                                                                                        .TopStart
                                                                                        )
                                                                                        .padding(
                                                                                                16.dp
                                                                                        )
                                                                                        .clip(
                                                                                                RoundedCornerShape(
                                                                                                        20.dp
                                                                                                )
                                                                                        )
                                                                                        .background(
                                                                                                Color.Black
                                                                                                        .copy(
                                                                                                                alpha =
                                                                                                                        0.55f
                                                                                                        )
                                                                                        )
                                                                ) {
                                                                        IconButton(
                                                                                onClick = {
                                                                                        playerViewModel
                                                                                                .setFullscreen(
                                                                                                        false
                                                                                                )
                                                                                }
                                                                        ) {
                                                                                Icon(
                                                                                        imageVector =
                                                                                                Icons.Default
                                                                                                        .FullscreenExit,
                                                                                        contentDescription =
                                                                                                "Exit Fullscreen",
                                                                                        tint =
                                                                                                MaterialTheme
                                                                                                        .colorScheme
                                                                                                        .secondary
                                                                                )
                                                                        }
                                                                }
                                                                Row(
                                                                        modifier =
                                                                                Modifier.align(
                                                                                                Alignment
                                                                                                        .TopEnd
                                                                                        )
                                                                                        .padding(
                                                                                                16.dp
                                                                                        )
                                                                                        .clip(
                                                                                                RoundedCornerShape(
                                                                                                        20.dp
                                                                                                )
                                                                                        )
                                                                                        .background(
                                                                                                Color.Black
                                                                                                        .copy(
                                                                                                                alpha =
                                                                                                                        0.55f
                                                                                                        )
                                                                                        )
                                                                                        .padding(
                                                                                                horizontal =
                                                                                                        6.dp,
                                                                                                vertical =
                                                                                                        2.dp
                                                                                        ),
                                                                        verticalAlignment =
                                                                                Alignment
                                                                                        .CenterVertically
                                                                ) {
                                                                        Box {
                                                                                TextButton(
                                                                                        onClick = {
                                                                                                speedMenuExpanded =
                                                                                                        true
                                                                                        }
                                                                                ) {
                                                                                        Text(
                                                                                                text =
                                                                                                        "${playbackSpeed}x",
                                                                                                color =
                                                                                                        MaterialTheme
                                                                                                                .colorScheme
                                                                                                                .secondary,
                                                                                                fontWeight =
                                                                                                        FontWeight
                                                                                                                .SemiBold
                                                                                        )
                                                                                }
                                                                                DropdownMenu(
                                                                                        expanded =
                                                                                                speedMenuExpanded,
                                                                                        onDismissRequest = {
                                                                                                speedMenuExpanded =
                                                                                                        false
                                                                                        }
                                                                                ) {
                                                                                        listOf(
                                                                                                        0.5f,
                                                                                                        0.75f,
                                                                                                        1.0f,
                                                                                                        1.25f,
                                                                                                        1.5f,
                                                                                                        2.0f
                                                                                                )
                                                                                                .forEach {
                                                                                                        speed
                                                                                                        ->
                                                                                                        DropdownMenuItem(
                                                                                                                text = {
                                                                                                                        Text(
                                                                                                                                "${speed}x"
                                                                                                                        )
                                                                                                                },
                                                                                                                onClick = {
                                                                                                                        controller
                                                                                                                                .setPlaybackSpeed(
                                                                                                                                        speed
                                                                                                                                )
                                                                                                                        playbackSpeed =
                                                                                                                                speed
                                                                                                                        speedMenuExpanded =
                                                                                                                                false
                                                                                                                }
                                                                                                        )
                                                                                                }
                                                                                }
                                                                        }
                                                                        IconButton(
                                                                                onClick = {
                                                                                        val nextMuted =
                                                                                                !isMuted
                                                                                        controller
                                                                                                .volume =
                                                                                                if (nextMuted
                                                                                                )
                                                                                                        0f
                                                                                                else
                                                                                                        1f
                                                                                        isMuted =
                                                                                                nextMuted
                                                                                }
                                                                        ) {
                                                                                Icon(
                                                                                        imageVector =
                                                                                                if (isMuted
                                                                                                )
                                                                                                        Icons.AutoMirrored
                                                                                                                .Filled
                                                                                                                .VolumeOff
                                                                                                else
                                                                                                        Icons.AutoMirrored
                                                                                                                .Filled
                                                                                                                .VolumeUp,
                                                                                        contentDescription =
                                                                                                if (isMuted
                                                                                                )
                                                                                                        "Unmute"
                                                                                                else
                                                                                                        "Mute",
                                                                                        tint =
                                                                                                if (isMuted
                                                                                                )
                                                                                                        MaterialTheme
                                                                                                                .colorScheme
                                                                                                                .error
                                                                                                else
                                                                                                        Color.White
                                                                                )
                                                                        }
                                                                }
                                                                Column(
                                                                        modifier =
                                                                                Modifier.align(
                                                                                                Alignment
                                                                                                        .BottomCenter
                                                                                        )
                                                                                        .fillMaxWidth()
                                                                                        .background(
                                                                                                Color.Black
                                                                                                        .copy(
                                                                                                                alpha =
                                                                                                                        0.65f
                                                                                                        )
                                                                                        )
                                                                                        .padding(
                                                                                                horizontal =
                                                                                                        16.dp,
                                                                                                vertical =
                                                                                                        6.dp
                                                                                        )
                                                                ) {
                                                                        val maxDur =
                                                                                totalDurMs
                                                                                        .coerceAtLeast(
                                                                                                1L
                                                                                        )
                                                                                        .toFloat()
                                                                        val displayPos =
                                                                                if (isDraggingSlider
                                                                                )
                                                                                        sliderPosMs
                                                                                                .toLong()
                                                                                else currentPosMs
                                                                        val playedColor =
                                                                                MaterialTheme
                                                                                        .colorScheme
                                                                                        .primary
                                                                        Slider(
                                                                                value =
                                                                                        (if (isDraggingSlider
                                                                                                )
                                                                                                        sliderPosMs
                                                                                                else
                                                                                                        currentPosMs
                                                                                                                .toFloat())
                                                                                                .coerceIn(
                                                                                                        0f,
                                                                                                        maxDur
                                                                                                ),
                                                                                onValueChange = {
                                                                                        isDraggingSlider =
                                                                                                true
                                                                                        sliderPosMs =
                                                                                                it
                                                                                },
                                                                                onValueChangeFinished = {
                                                                                        controller
                                                                                                .seekTo(
                                                                                                        sliderPosMs
                                                                                                                .toLong()
                                                                                                )
                                                                                        currentPosMs =
                                                                                                sliderPosMs
                                                                                                        .toLong()
                                                                                        isDraggingSlider =
                                                                                                false
                                                                                },
                                                                                valueRange =
                                                                                        0f..maxDur,
                                                                                thumb = {
                                                                                        Box(
                                                                                                modifier =
                                                                                                        Modifier.size(
                                                                                                                        12.dp
                                                                                                                )
                                                                                                                .clip(
                                                                                                                        androidx.compose
                                                                                                                                .foundation
                                                                                                                                .shape
                                                                                                                                .CircleShape
                                                                                                                )
                                                                                                                .background(
                                                                                                                        playedColor
                                                                                                                )
                                                                                        )
                                                                                },
                                                                                track = {
                                                                                        sliderState
                                                                                        ->
                                                                                        val fraction =
                                                                                                if (sliderState
                                                                                                                .valueRange
                                                                                                                .endInclusive >
                                                                                                                0f
                                                                                                ) {
                                                                                                        (sliderState
                                                                                                                        .value /
                                                                                                                        sliderState
                                                                                                                                .valueRange
                                                                                                                                .endInclusive)
                                                                                                                .coerceIn(
                                                                                                                        0f,
                                                                                                                        1f
                                                                                                                )
                                                                                                } else {
                                                                                                        0f
                                                                                                }
                                                                                        Box(
                                                                                                modifier =
                                                                                                        Modifier.fillMaxWidth()
                                                                                                                .height(
                                                                                                                        2.dp
                                                                                                                )
                                                                                                                .clip(
                                                                                                                        RoundedCornerShape(
                                                                                                                                1.dp
                                                                                                                        )
                                                                                                                )
                                                                                                                .background(
                                                                                                                        Color(
                                                                                                                                0xFF3A3D4D
                                                                                                                        )
                                                                                                                )
                                                                                        ) {
                                                                                                Box(
                                                                                                        modifier =
                                                                                                                Modifier.fillMaxWidth(
                                                                                                                                fraction
                                                                                                                        )
                                                                                                                        .height(
                                                                                                                                2.dp
                                                                                                                        )
                                                                                                                        .background(
                                                                                                                                playedColor
                                                                                                                        )
                                                                                                )
                                                                                        }
                                                                                },
                                                                                modifier =
                                                                                        Modifier.fillMaxWidth()
                                                                                                .height(
                                                                                                        18.dp
                                                                                                )
                                                                        )
                                                                        Row(
                                                                                modifier =
                                                                                        Modifier.fillMaxWidth(),
                                                                                horizontalArrangement =
                                                                                        Arrangement
                                                                                                .SpaceBetween
                                                                        ) {
                                                                                Text(
                                                                                        text =
                                                                                                formatDuration(
                                                                                                        displayPos
                                                                                                ),
                                                                                        style =
                                                                                                MaterialTheme
                                                                                                        .typography
                                                                                                        .labelSmall,
                                                                                        color =
                                                                                                Color(
                                                                                                        0xFFCCCCCC
                                                                                                )
                                                                                )
                                                                                Text(
                                                                                        text =
                                                                                                formatDuration(
                                                                                                        totalDurMs
                                                                                                ),
                                                                                        style =
                                                                                                MaterialTheme
                                                                                                        .typography
                                                                                                        .labelSmall,
                                                                                        color =
                                                                                                Color(
                                                                                                        0xFFCCCCCC
                                                                                                )
                                                                                )
                                                                        }
                                                                        Row(
                                                                                modifier =
                                                                                        Modifier.fillMaxWidth(),
                                                                                horizontalArrangement =
                                                                                        Arrangement
                                                                                                .spacedBy(
                                                                                                        24.dp,
                                                                                                        Alignment
                                                                                                                .CenterHorizontally
                                                                                                ),
                                                                                verticalAlignment =
                                                                                        Alignment
                                                                                                .CenterVertically
                                                                        ) {
                                                                                IconButton(
                                                                                        onClick = {
                                                                                                val nextLoop =
                                                                                                        !isLooping
                                                                                                controller
                                                                                                        .repeatMode =
                                                                                                        if (nextLoop
                                                                                                        )
                                                                                                                Player.REPEAT_MODE_ONE
                                                                                                        else
                                                                                                                Player.REPEAT_MODE_OFF
                                                                                                isLooping =
                                                                                                        nextLoop
                                                                                        }
                                                                                ) {
                                                                                        Icon(
                                                                                                imageVector =
                                                                                                        if (isLooping
                                                                                                        )
                                                                                                                Icons.Default
                                                                                                                        .RepeatOne
                                                                                                        else
                                                                                                                Icons.Default
                                                                                                                        .Repeat,
                                                                                                contentDescription =
                                                                                                        if (isLooping
                                                                                                        )
                                                                                                                "Loop On"
                                                                                                        else
                                                                                                                "Loop Off",
                                                                                                tint =
                                                                                                        if (isLooping
                                                                                                        )
                                                                                                                MaterialTheme
                                                                                                                        .colorScheme
                                                                                                                        .primary
                                                                                                        else
                                                                                                                Color.White,
                                                                                                modifier =
                                                                                                        Modifier.size(
                                                                                                                30.dp
                                                                                                        )
                                                                                        )
                                                                                }
                                                                                IconButton(
                                                                                        onClick = {
                                                                                                if (controller
                                                                                                                .isPlaying
                                                                                                )
                                                                                                        controller
                                                                                                                .pause()
                                                                                                else
                                                                                                        controller
                                                                                                                .play()
                                                                                        }
                                                                                ) {
                                                                                        Icon(
                                                                                                imageVector =
                                                                                                        if (isPlaying
                                                                                                        )
                                                                                                                Icons.Default
                                                                                                                        .Pause
                                                                                                        else
                                                                                                                Icons.Default
                                                                                                                        .PlayArrow,
                                                                                                contentDescription =
                                                                                                        if (isPlaying
                                                                                                        )
                                                                                                                "Pause"
                                                                                                        else
                                                                                                                "Play",
                                                                                                tint =
                                                                                                        Color.White,
                                                                                                modifier =
                                                                                                        Modifier.size(
                                                                                                                32.dp
                                                                                                        )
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
                                                                        isHorizontalSeek ->
                                                                                Alignment.TopCenter
                                                                        label.startsWith("-") ||
                                                                                label.startsWith(
                                                                                        "BRIGHTNESS:"
                                                                                ) ->
                                                                                Alignment
                                                                                        .CenterStart
                                                                        else -> Alignment.CenterEnd
                                                                }
                                                        val boxPadding =
                                                                if (isHorizontalSeek) {
                                                                        Modifier.padding(
                                                                                top = 64.dp
                                                                        )
                                                                } else {
                                                                        Modifier.padding(
                                                                                horizontal = 32.dp
                                                                        )
                                                                }
                                                        Box(
                                                                modifier =
                                                                        Modifier.align(align)
                                                                                .then(boxPadding)
                                                                                .clip(
                                                                                        RoundedCornerShape(
                                                                                                24.dp
                                                                                        )
                                                                                )
                                                                                .background(
                                                                                        Color.Black
                                                                                                .copy(
                                                                                                        alpha =
                                                                                                                0.7f
                                                                                                )
                                                                                )
                                                                                .padding(
                                                                                        horizontal =
                                                                                                16.dp,
                                                                                        vertical =
                                                                                                8.dp
                                                                                )
                                                        ) {
                                                                when {
                                                                        label.startsWith(
                                                                                "BRIGHTNESS:"
                                                                        ) -> {
                                                                                Row(
                                                                                        verticalAlignment =
                                                                                                Alignment
                                                                                                        .CenterVertically
                                                                                ) {
                                                                                        Icon(
                                                                                                imageVector =
                                                                                                        Icons.Default
                                                                                                                .Brightness6,
                                                                                                contentDescription =
                                                                                                        null,
                                                                                                tint =
                                                                                                        Color.White,
                                                                                                modifier =
                                                                                                        Modifier.size(
                                                                                                                20.dp
                                                                                                        )
                                                                                        )
                                                                                        Spacer(
                                                                                                Modifier.width(
                                                                                                        6.dp
                                                                                                )
                                                                                        )
                                                                                        Text(
                                                                                                text =
                                                                                                        label.removePrefix(
                                                                                                                "BRIGHTNESS:"
                                                                                                        ),
                                                                                                color =
                                                                                                        Color.White,
                                                                                                fontSize =
                                                                                                        16.sp,
                                                                                                fontWeight =
                                                                                                        FontWeight
                                                                                                                .Bold
                                                                                        )
                                                                                }
                                                                        }
                                                                        label.startsWith(
                                                                                "VOLUME:"
                                                                        ) -> {
                                                                                val pct =
                                                                                        label.removePrefix(
                                                                                                "VOLUME:"
                                                                                        )
                                                                                Row(
                                                                                        verticalAlignment =
                                                                                                Alignment
                                                                                                        .CenterVertically
                                                                                ) {
                                                                                        Icon(
                                                                                                imageVector =
                                                                                                        if (pct ==
                                                                                                                        "0%"
                                                                                                        )
                                                                                                                Icons.AutoMirrored
                                                                                                                        .Filled
                                                                                                                        .VolumeOff
                                                                                                        else
                                                                                                                Icons.AutoMirrored
                                                                                                                        .Filled
                                                                                                                        .VolumeUp,
                                                                                                contentDescription =
                                                                                                        null,
                                                                                                tint =
                                                                                                        Color.White,
                                                                                                modifier =
                                                                                                        Modifier.size(
                                                                                                                20.dp
                                                                                                        )
                                                                                        )
                                                                                        Spacer(
                                                                                                Modifier.width(
                                                                                                        6.dp
                                                                                                )
                                                                                        )
                                                                                        Text(
                                                                                                text =
                                                                                                        pct,
                                                                                                color =
                                                                                                        Color.White,
                                                                                                fontSize =
                                                                                                        16.sp,
                                                                                                fontWeight =
                                                                                                        FontWeight
                                                                                                                .Bold
                                                                                        )
                                                                                }
                                                                        }
                                                                        else -> {
                                                                                Column(
                                                                                        horizontalAlignment =
                                                                                                Alignment
                                                                                                        .CenterHorizontally
                                                                                ) {
                                                                                        if (isFullscreen &&
                                                                                                        seekPreviewTargetMs !=
                                                                                                                null
                                                                                        ) {
                                                                                                seekPreviewBitmap
                                                                                                        ?.let {
                                                                                                                bmp
                                                                                                                ->
                                                                                                                androidx.compose
                                                                                                                        .foundation
                                                                                                                        .Image(
                                                                                                                                bitmap =
                                                                                                                                        bmp,
                                                                                                                                contentDescription =
                                                                                                                                        "Seek preview",
                                                                                                                                contentScale =
                                                                                                                                        ContentScale
                                                                                                                                                .Crop,
                                                                                                                                modifier =
                                                                                                                                        Modifier.size(
                                                                                                                                                        width =
                                                                                                                                                                160.dp,
                                                                                                                                                        height =
                                                                                                                                                                90.dp
                                                                                                                                                )
                                                                                                                                                .clip(
                                                                                                                                                        RoundedCornerShape(
                                                                                                                                                                8.dp
                                                                                                                                                        )
                                                                                                                                                )
                                                                                                                        )
                                                                                                                Spacer(
                                                                                                                        Modifier.height(
                                                                                                                                6.dp
                                                                                                                        )
                                                                                                                )
                                                                                                        }
                                                                                        }
                                                                                        Text(
                                                                                                text =
                                                                                                        label,
                                                                                                color =
                                                                                                        Color.White,
                                                                                                fontSize =
                                                                                                        18.sp,
                                                                                                fontWeight =
                                                                                                        FontWeight
                                                                                                                .Bold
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
                                                                        .clip(
                                                                                RoundedCornerShape(
                                                                                        topStart =
                                                                                                16.dp,
                                                                                        topEnd =
                                                                                                16.dp
                                                                                )
                                                                        )
                                                                        .background(
                                                                                MaterialTheme
                                                                                        .colorScheme
                                                                                        .surface
                                                                        )
                                                                        .padding(
                                                                                horizontal = 16.dp,
                                                                                vertical = 10.dp
                                                                        )
                                                ) {
                                                        Column(modifier = Modifier.fillMaxWidth()) {
                                                                Text(
                                                                        text = currentTitle
                                                                                        ?: "Playing Video",
                                                                        style =
                                                                                MaterialTheme
                                                                                        .typography
                                                                                        .titleSmall,
                                                                        color = Color.White,
                                                                        maxLines = 2,
                                                                        overflow =
                                                                                TextOverflow
                                                                                        .Ellipsis
                                                                )
                                                        }
                                                        val maxDur =
                                                                totalDurMs
                                                                        .coerceAtLeast(1L)
                                                                        .toFloat()
                                                        val displayPos =
                                                                if (isDraggingSlider)
                                                                        sliderPosMs.toLong()
                                                                else currentPosMs
                                                        val playedColor =
                                                                MaterialTheme.colorScheme.primary
                                                        Slider(
                                                                value =
                                                                        (if (isDraggingSlider)
                                                                                        sliderPosMs
                                                                                else
                                                                                        currentPosMs
                                                                                                .toFloat())
                                                                                .coerceIn(
                                                                                        0f,
                                                                                        maxDur
                                                                                ),
                                                                onValueChange = {
                                                                        isDraggingSlider = true
                                                                        sliderPosMs = it
                                                                },
                                                                onValueChangeFinished = {
                                                                        controller.seekTo(
                                                                                sliderPosMs.toLong()
                                                                        )
                                                                        currentPosMs =
                                                                                sliderPosMs.toLong()
                                                                        isDraggingSlider = false
                                                                },
                                                                valueRange = 0f..maxDur,
                                                                thumb = {
                                                                        Box(
                                                                                modifier =
                                                                                        Modifier.size(
                                                                                                        12.dp
                                                                                                )
                                                                                                .clip(
                                                                                                        androidx.compose
                                                                                                                .foundation
                                                                                                                .shape
                                                                                                                .CircleShape
                                                                                                )
                                                                                                .background(
                                                                                                        playedColor
                                                                                                )
                                                                        )
                                                                },
                                                                track = { sliderState ->
                                                                        val fraction =
                                                                                if (sliderState
                                                                                                .valueRange
                                                                                                .endInclusive >
                                                                                                0f
                                                                                ) {
                                                                                        (sliderState
                                                                                                        .value /
                                                                                                        sliderState
                                                                                                                .valueRange
                                                                                                                .endInclusive)
                                                                                                .coerceIn(
                                                                                                        0f,
                                                                                                        1f
                                                                                                )
                                                                                } else 0f
                                                                        Box(
                                                                                modifier =
                                                                                        Modifier.fillMaxWidth()
                                                                                                .height(
                                                                                                        2.dp
                                                                                                )
                                                                                                .clip(
                                                                                                        RoundedCornerShape(
                                                                                                                1.dp
                                                                                                        )
                                                                                                )
                                                                                                .background(
                                                                                                        Color(
                                                                                                                0xFF3A3D4D
                                                                                                        )
                                                                                                )
                                                                        ) {
                                                                                Box(
                                                                                        modifier =
                                                                                                Modifier.fillMaxWidth(
                                                                                                                fraction
                                                                                                        )
                                                                                                        .height(
                                                                                                                2.dp
                                                                                                        )
                                                                                                        .background(
                                                                                                                playedColor
                                                                                                        )
                                                                                )
                                                                        }
                                                                },
                                                                modifier =
                                                                        Modifier.fillMaxWidth()
                                                                                .height(24.dp)
                                                        )
                                                        Row(
                                                                modifier = Modifier.fillMaxWidth(),
                                                                horizontalArrangement =
                                                                        Arrangement.SpaceBetween
                                                        ) {
                                                                Text(
                                                                        text =
                                                                                formatDuration(
                                                                                        displayPos
                                                                                ),
                                                                        style =
                                                                                MaterialTheme
                                                                                        .typography
                                                                                        .labelSmall,
                                                                        color = Color(0xFFAAAAAA)
                                                                )
                                                                Text(
                                                                        text =
                                                                                formatDuration(
                                                                                        totalDurMs
                                                                                ),
                                                                        style =
                                                                                MaterialTheme
                                                                                        .typography
                                                                                        .labelSmall,
                                                                        color = Color(0xFFAAAAAA)
                                                                )
                                                        }
                                                        Spacer(Modifier.height(4.dp))
                                                        Row(
                                                                modifier = Modifier.fillMaxWidth(),
                                                                verticalAlignment =
                                                                        Alignment.CenterVertically,
                                                                horizontalArrangement =
                                                                        Arrangement.SpaceBetween
                                                        ) {
                                                                Box {
                                                                        TextButton(
                                                                                onClick = {
                                                                                        speedMenuExpanded =
                                                                                                true
                                                                                }
                                                                        ) {
                                                                                Text(
                                                                                        text =
                                                                                                "${playbackSpeed}x",
                                                                                        color =
                                                                                                MaterialTheme
                                                                                                        .colorScheme
                                                                                                        .secondary,
                                                                                        fontWeight =
                                                                                                FontWeight
                                                                                                        .SemiBold
                                                                                )
                                                                        }
                                                                        DropdownMenu(
                                                                                expanded =
                                                                                        speedMenuExpanded,
                                                                                onDismissRequest = {
                                                                                        speedMenuExpanded =
                                                                                                false
                                                                                }
                                                                        ) {
                                                                                listOf(
                                                                                                0.5f,
                                                                                                0.75f,
                                                                                                1.0f,
                                                                                                1.25f,
                                                                                                1.5f,
                                                                                                2.0f
                                                                                        )
                                                                                        .forEach {
                                                                                                speed
                                                                                                ->
                                                                                                DropdownMenuItem(
                                                                                                        text = {
                                                                                                                Text(
                                                                                                                        "${speed}x"
                                                                                                                )
                                                                                                        },
                                                                                                        onClick = {
                                                                                                                controller
                                                                                                                        .setPlaybackSpeed(
                                                                                                                                speed
                                                                                                                        )
                                                                                                                playbackSpeed =
                                                                                                                        speed
                                                                                                                speedMenuExpanded =
                                                                                                                        false
                                                                                                        }
                                                                                                )
                                                                                        }
                                                                        }
                                                                }
                                                                IconButton(
                                                                        onClick = {
                                                                                val nextMuted =
                                                                                        !isMuted
                                                                                controller.volume =
                                                                                        if (nextMuted
                                                                                        )
                                                                                                0f
                                                                                        else 1f
                                                                                isMuted = nextMuted
                                                                        }
                                                                ) {
                                                                        Icon(
                                                                                imageVector =
                                                                                        if (isMuted)
                                                                                                Icons.AutoMirrored
                                                                                                        .Filled
                                                                                                        .VolumeOff
                                                                                        else
                                                                                                Icons.AutoMirrored
                                                                                                        .Filled
                                                                                                        .VolumeUp,
                                                                                contentDescription =
                                                                                        if (isMuted)
                                                                                                "Unmute"
                                                                                        else "Mute",
                                                                                tint =
                                                                                        if (isMuted)
                                                                                                MaterialTheme
                                                                                                        .colorScheme
                                                                                                        .error
                                                                                        else
                                                                                                Color.White
                                                                        )
                                                                }
                                                                IconButton(
                                                                        onClick = {
                                                                                val nextLoop =
                                                                                        !isLooping
                                                                                controller
                                                                                        .repeatMode =
                                                                                        if (nextLoop
                                                                                        )
                                                                                                Player.REPEAT_MODE_ONE
                                                                                        else
                                                                                                Player.REPEAT_MODE_OFF
                                                                                isLooping = nextLoop
                                                                        }
                                                                ) {
                                                                        Icon(
                                                                                imageVector =
                                                                                        if (isLooping
                                                                                        )
                                                                                                Icons.Default
                                                                                                        .RepeatOne
                                                                                        else
                                                                                                Icons.Default
                                                                                                        .Repeat,
                                                                                contentDescription =
                                                                                        if (isLooping
                                                                                        )
                                                                                                "Loop On"
                                                                                        else
                                                                                                "Loop Off",
                                                                                tint =
                                                                                        if (isLooping
                                                                                        )
                                                                                                MaterialTheme
                                                                                                        .colorScheme
                                                                                                        .primary
                                                                                        else
                                                                                                Color.White
                                                                        )
                                                                }
                                                                IconButton(
                                                                        onClick = {
                                                                                if (controller
                                                                                                .isPlaying
                                                                                )
                                                                                        controller
                                                                                                .pause()
                                                                                else
                                                                                        controller
                                                                                                .play()
                                                                        }
                                                                ) {
                                                                        Icon(
                                                                                imageVector =
                                                                                        if (isPlaying
                                                                                        )
                                                                                                Icons.Default
                                                                                                        .Pause
                                                                                        else
                                                                                                Icons.Default
                                                                                                        .PlayArrow,
                                                                                contentDescription =
                                                                                        if (isPlaying
                                                                                        )
                                                                                                "Pause"
                                                                                        else "Play",
                                                                                tint = Color.White
                                                                        )
                                                                }
                                                                IconButton(
                                                                        onClick = {
                                                                                playerViewModel
                                                                                        .setFullscreen(
                                                                                                true
                                                                                        )
                                                                        }
                                                                ) {
                                                                        Icon(
                                                                                imageVector =
                                                                                        Icons.Default
                                                                                                .Fullscreen,
                                                                                contentDescription =
                                                                                        "Fullscreen",
                                                                                tint =
                                                                                        MaterialTheme
                                                                                                .colorScheme
                                                                                                .secondary
                                                                        )
                                                                }
                                                        }
                                                }
                                        }
                                } else {
                                        EmptyStateView(
                                                icon = Icons.Default.Movie,
                                                title = "Nothing Playing",
                                                subtitle =
                                                        "Pick a video from Video, Folder, or History to start watching."
                                        )
                                }
                        }

                        if (!isFullscreen && !uiState.showHistoryScreen && selectedTab != 0) {
                                Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                                        when (selectedTab) {
                                                1 -> {
                                                        if (addedVideos.isEmpty()) {
                                                                EmptyStateView(
                                                                        icon = Icons.Default.Movie,
                                                                        title = "No Videos Yet",
                                                                        subtitle =
                                                                                "Add local video files to build your personal playlist.",
                                                                        actionLabel = "ADD VIDEO",
                                                                        onAction = {
                                                                                filePickerLauncher
                                                                                        .launch(
                                                                                                arrayOf(
                                                                                                        "video/*"
                                                                                                )
                                                                                        )
                                                                        }
                                                                )
                                                        } else {
                                                                VideoCollectionView(
                                                                        videos = addedVideos,
                                                                        isGridView = isGridView,
                                                                        onPlay = { entry ->
                                                                                requestPlay(
                                                                                        Uri.parse(
                                                                                                entry.uriString
                                                                                        ),
                                                                                        entry.title
                                                                                )
                                                                        },
                                                                        onRename = { entry ->
                                                                                playerViewModel
                                                                                        .requestRename(
                                                                                                entry
                                                                                        )
                                                                                renameText =
                                                                                        entry.title
                                                                        },
                                                                        onRemove = { entry ->
                                                                                playerViewModel
                                                                                        .removeVideoFromList(
                                                                                                entry.uriString
                                                                                        )
                                                                        }
                                                                )
                                                        }
                                                }
                                                2 -> {
                                                        val activeFolder = selectedFolder
                                                        if (activeFolder == null) {
                                                                if (addedFolders.isEmpty()) {
                                                                        EmptyStateView(
                                                                                icon =
                                                                                        Icons.Default
                                                                                                .Folder,
                                                                                title =
                                                                                        "No Folders Yet",
                                                                                subtitle =
                                                                                        "Add a folder from your device to browse its videos.",
                                                                                actionLabel =
                                                                                        "ADD FOLDER",
                                                                                onAction = {
                                                                                        folderPickerLauncher
                                                                                                .launch(
                                                                                                        null
                                                                                                )
                                                                                }
                                                                        )
                                                                } else {
                                                                        LazyColumn(
                                                                                verticalArrangement =
                                                                                        Arrangement
                                                                                                .spacedBy(
                                                                                                        8.dp
                                                                                                )
                                                                        ) {
                                                                                items(
                                                                                        addedFolders,
                                                                                        key = {
                                                                                                it.treeUriString
                                                                                        }
                                                                                ) { folder ->
                                                                                        Card(
                                                                                                colors =
                                                                                                        CardDefaults
                                                                                                                .cardColors(
                                                                                                                        containerColor =
                                                                                                                                Color(
                                                                                                                                        0xFF181A24
                                                                                                                                )
                                                                                                                ),
                                                                                                modifier =
                                                                                                        Modifier.fillMaxWidth()
                                                                                                                .clip(
                                                                                                                        RoundedCornerShape(
                                                                                                                                10.dp
                                                                                                                        )
                                                                                                                )
                                                                                                                .clickable {
                                                                                                                        playerViewModel
                                                                                                                                .openFolder(
                                                                                                                                        folder
                                                                                                                                )
                                                                                                                }
                                                                                        ) {
                                                                                                Row(
                                                                                                        modifier =
                                                                                                                Modifier.padding(
                                                                                                                        12.dp
                                                                                                                ),
                                                                                                        verticalAlignment =
                                                                                                                Alignment
                                                                                                                        .CenterVertically
                                                                                                ) {
                                                                                                        Icon(
                                                                                                                imageVector =
                                                                                                                        Icons.Default
                                                                                                                                .Folder,
                                                                                                                contentDescription =
                                                                                                                        null,
                                                                                                                tint =
                                                                                                                        MaterialTheme
                                                                                                                                .colorScheme
                                                                                                                                .secondary,
                                                                                                                modifier =
                                                                                                                        Modifier.size(
                                                                                                                                28.dp
                                                                                                                        )
                                                                                                        )
                                                                                                        Spacer(
                                                                                                                Modifier.width(
                                                                                                                        12.dp
                                                                                                                )
                                                                                                        )
                                                                                                        Text(
                                                                                                                text =
                                                                                                                        folder.name,
                                                                                                                color =
                                                                                                                        Color.White,
                                                                                                                style =
                                                                                                                        MaterialTheme
                                                                                                                                .typography
                                                                                                                                .bodyLarge,
                                                                                                                maxLines =
                                                                                                                        2,
                                                                                                                overflow =
                                                                                                                        TextOverflow
                                                                                                                                .Ellipsis,
                                                                                                                modifier =
                                                                                                                        Modifier.weight(
                                                                                                                                1f
                                                                                                                        )
                                                                                                        )
                                                                                                        IconButton(
                                                                                                                onClick = {
                                                                                                                        playerViewModel
                                                                                                                                .removeFolder(
                                                                                                                                        folder.treeUriString
                                                                                                                                )
                                                                                                                }
                                                                                                        ) {
                                                                                                                Icon(
                                                                                                                        imageVector =
                                                                                                                                Icons.Default
                                                                                                                                        .Delete,
                                                                                                                        contentDescription =
                                                                                                                                "Remove folder",
                                                                                                                        tint =
                                                                                                                                Color(
                                                                                                                                        0xFF888888
                                                                                                                                )
                                                                                                                )
                                                                                                        }
                                                                                                }
                                                                                        }
                                                                                }
                                                                        }
                                                                }
                                                        } else {
                                                                PullToRefreshBox(
                                                                        isRefreshing =
                                                                                isRefreshingFolder,
                                                                        onRefresh = {
                                                                                playerViewModel
                                                                                        .reloadActiveFolder()
                                                                        },
                                                                        modifier =
                                                                                Modifier.fillMaxSize()
                                                                ) {
                                                                        if (folderVideos.isEmpty()
                                                                        ) {
                                                                                EmptyStateView(
                                                                                        icon =
                                                                                                Icons.Default
                                                                                                        .FolderOpen,
                                                                                        title =
                                                                                                "Empty Folder",
                                                                                        subtitle =
                                                                                                "No video files were found in this folder.",
                                                                                        actionLabel =
                                                                                                "TRY AGAIN",
                                                                                        onAction = {
                                                                                                playerViewModel
                                                                                                        .reloadActiveFolder()
                                                                                        }
                                                                                )
                                                                        } else {
                                                                                VideoCollectionView(
                                                                                        videos =
                                                                                                folderVideos,
                                                                                        isGridView =
                                                                                                isGridView,
                                                                                        onPlay = {
                                                                                                entry
                                                                                                ->
                                                                                                requestPlay(
                                                                                                        Uri.parse(
                                                                                                                entry.uriString
                                                                                                        ),
                                                                                                        entry.title
                                                                                                )
                                                                                        },
                                                                                        onRename = {
                                                                                                entry
                                                                                                ->
                                                                                                playerViewModel
                                                                                                        .requestRename(
                                                                                                                entry
                                                                                                        )
                                                                                                renameText =
                                                                                                        entry.title
                                                                                        },
                                                                                        onRemove = {
                                                                                                entry
                                                                                                ->
                                                                                                playerViewModel
                                                                                                        .requestDelete(
                                                                                                                entry
                                                                                                        )
                                                                                        }
                                                                                )
                                                                        }
                                                                }
                                                        }
                                                }
                                                else -> {
                                                        Card(
                                                                colors =
                                                                        CardDefaults.cardColors(
                                                                                containerColor =
                                                                                        Color(
                                                                                                0xFF181A24
                                                                                        )
                                                                        ),
                                                                modifier = Modifier.fillMaxWidth()
                                                        ) {
                                                                Row(
                                                                        modifier =
                                                                                Modifier.fillMaxWidth()
                                                                                        .padding(
                                                                                                16.dp
                                                                                        ),
                                                                        verticalAlignment =
                                                                                Alignment
                                                                                        .CenterVertically,
                                                                        horizontalArrangement =
                                                                                Arrangement
                                                                                        .SpaceBetween
                                                                ) {
                                                                        Column(
                                                                                modifier =
                                                                                        Modifier.weight(
                                                                                                1f
                                                                                        )
                                                                        ) {
                                                                                Text(
                                                                                        text =
                                                                                                "Resume last video on start",
                                                                                        color =
                                                                                                Color.White,
                                                                                        style =
                                                                                                MaterialTheme
                                                                                                        .typography
                                                                                                        .bodyLarge
                                                                                )
                                                                                Text(
                                                                                        text =
                                                                                                "Load last played video at its saved position (paused) when opening app",
                                                                                        color =
                                                                                                Color(
                                                                                                        0xFF999999
                                                                                                ),
                                                                                        style =
                                                                                                MaterialTheme
                                                                                                        .typography
                                                                                                        .bodySmall
                                                                                )
                                                                        }
                                                                        Spacer(
                                                                                Modifier.width(
                                                                                        12.dp
                                                                                )
                                                                        )
                                                                        androidx.compose.material3
                                                                                .Switch(
                                                                                        checked =
                                                                                                uiState.resumeOnStart,
                                                                                        onCheckedChange = {
                                                                                                playerViewModel
                                                                                                        .setResumeOnStart(
                                                                                                                it
                                                                                                        )
                                                                                        }
                                                                                )
                                                                }
                                                        }
                                                }
                                        }
                                }
                        }

                        uiState.resumePromptTarget?.let { entry ->
                                AlertDialog(
                                        onDismissRequest = {
                                                playerViewModel.dismissResumePrompt()
                                        },
                                        title = { Text("Resume Playback?") },
                                        text = {
                                                Text(
                                                        "Continue \"${entry.title}\" from ${formatDuration(entry.positionMs)}?"
                                                )
                                        },
                                        confirmButton = {
                                                TextButton(
                                                        onClick = {
                                                                playerViewModel.confirmResume(
                                                                        onPlayUri
                                                                )
                                                        }
                                                ) {
                                                        Text(
                                                                "Resume",
                                                                color =
                                                                        MaterialTheme.colorScheme
                                                                                .primary
                                                        )
                                                }
                                        },
                                        dismissButton = {
                                                TextButton(
                                                        onClick = {
                                                                playerViewModel
                                                                        .confirmPlayFromStart(
                                                                                onPlayUri
                                                                        )
                                                        }
                                                ) { Text("Play from Start") }
                                        }
                                )
                        }

                        uiState.renameTarget?.let {
                                AlertDialog(
                                        onDismissRequest = { playerViewModel.dismissRename() },
                                        title = { Text("Rename File") },
                                        text = {
                                                OutlinedTextField(
                                                        value = renameText,
                                                        onValueChange = { renameText = it },
                                                        singleLine = true,
                                                        label = { Text("File name") }
                                                )
                                        },
                                        confirmButton = {
                                                TextButton(
                                                        onClick = {
                                                                playerViewModel.confirmRename(
                                                                        renameText
                                                                )
                                                        }
                                                ) { Text("Rename") }
                                        },
                                        dismissButton = {
                                                TextButton(
                                                        onClick = {
                                                                playerViewModel.dismissRename()
                                                        }
                                                ) { Text("Cancel") }
                                        }
                                )
                        }

                        uiState.deleteTarget?.let { target ->
                                AlertDialog(
                                        onDismissRequest = { playerViewModel.dismissDelete() },
                                        title = { Text("Delete File") },
                                        text = {
                                                Text(
                                                        "Delete \"${target.title}\" permanently from device storage?"
                                                )
                                        },
                                        confirmButton = {
                                                TextButton(
                                                        onClick = {
                                                                playerViewModel.confirmDelete()
                                                        }
                                                ) {
                                                        Text(
                                                                "Delete",
                                                                color =
                                                                        MaterialTheme.colorScheme
                                                                                .primary
                                                        )
                                                }
                                        },
                                        dismissButton = {
                                                TextButton(
                                                        onClick = {
                                                                playerViewModel.dismissDelete()
                                                        }
                                                ) { Text("Cancel") }
                                        }
                                )
                        }
                }
        }
}

@Composable
private fun EmptyStateView(
        icon: androidx.compose.ui.graphics.vector.ImageVector,
        title: String,
        subtitle: String,
        actionLabel: String? = null,
        onAction: (() -> Unit)? = null
) {
        Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                ) {
                        Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = Color(0xFF5A5E70),
                                modifier = Modifier.size(72.dp)
                        )
                        Spacer(Modifier.height(16.dp))
                        Text(
                                text = title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFE0E2EC),
                                textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF8E92A4),
                                textAlign = TextAlign.Center
                        )
                        if (actionLabel != null && onAction != null) {
                                Spacer(Modifier.height(16.dp))
                                TextButton(onClick = onAction) {
                                        Text(
                                                text = actionLabel,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.Bold
                                        )
                                }
                        }
                }
        }
}

@Composable
private fun VideoCollectionView(
        videos: List<AddedVideoEntry>,
        isGridView: Boolean,
        onPlay: (AddedVideoEntry) -> Unit,
        onRename: ((AddedVideoEntry) -> Unit)? = null,
        onRemove: ((AddedVideoEntry) -> Unit)? = null
) {
        if (isGridView) {
                LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                        gridItems(videos, key = { it.uriString }) { video ->
                                Card(
                                        colors =
                                                CardDefaults.cardColors(
                                                        containerColor = Color(0xFF181A24)
                                                ),
                                        modifier =
                                                Modifier.fillMaxWidth()
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .clickable { onPlay(video) }
                                ) {
                                        Column {
                                                Box(
                                                        modifier =
                                                                Modifier.fillMaxWidth()
                                                                        .aspectRatio(16f / 9f)
                                                                        .background(Color.Black)
                                                ) {
                                                        VideoThumbnail(
                                                                uri = Uri.parse(video.uriString),
                                                                modifier = Modifier.fillMaxSize()
                                                        )
                                                }
                                                Text(
                                                        text = video.title,
                                                        color = Color.White,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.padding(8.dp)
                                                )
                                        }
                                }
                        }
                }
        } else {
                val grouped = remember(videos) { videos.groupBy { it.title.take(20) } }
                val expandedGroups = remember { mutableStateMapOf<String, Boolean>() }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        grouped.forEach { (prefix, groupVideos) ->
                                if (groupVideos.size > 1) {
                                        val isExpanded = expandedGroups[prefix] ?: false
                                        item(key = "group_$prefix") {
                                                Card(
                                                        colors =
                                                                CardDefaults.cardColors(
                                                                        containerColor =
                                                                                Color(0xFF1F2230)
                                                                ),
                                                        modifier =
                                                                Modifier.fillMaxWidth()
                                                                        .clip(
                                                                                RoundedCornerShape(
                                                                                        10.dp
                                                                                )
                                                                        )
                                                                        .clickable {
                                                                                expandedGroups[
                                                                                        prefix] =
                                                                                        !isExpanded
                                                                        }
                                                ) {
                                                        Row(
                                                                modifier = Modifier.padding(12.dp),
                                                                verticalAlignment =
                                                                        Alignment.CenterVertically
                                                        ) {
                                                                Icon(
                                                                        imageVector =
                                                                                Icons.Default
                                                                                        .Folder,
                                                                        contentDescription = null,
                                                                        tint =
                                                                                MaterialTheme
                                                                                        .colorScheme
                                                                                        .secondary,
                                                                        modifier =
                                                                                Modifier.size(28.dp)
                                                                )
                                                                Spacer(Modifier.width(12.dp))
                                                                Text(
                                                                        text =
                                                                                "$prefix... (${groupVideos.size})",
                                                                        color = Color.White,
                                                                        style =
                                                                                MaterialTheme
                                                                                        .typography
                                                                                        .bodyLarge,
                                                                        fontWeight =
                                                                                FontWeight.SemiBold,
                                                                        maxLines = 2,
                                                                        overflow =
                                                                                TextOverflow
                                                                                        .Ellipsis,
                                                                        modifier =
                                                                                Modifier.weight(1f)
                                                                )
                                                                Icon(
                                                                        imageVector =
                                                                                if (isExpanded)
                                                                                        Icons.Default
                                                                                                .ExpandLess
                                                                                else
                                                                                        Icons.Default
                                                                                                .ExpandMore,
                                                                        contentDescription = null,
                                                                        tint =
                                                                                MaterialTheme
                                                                                        .colorScheme
                                                                                        .secondary
                                                                )
                                                        }
                                                }
                                        }
                                        if (isExpanded) {
                                                items(groupVideos, key = { it.uriString }) { video
                                                        ->
                                                        val suffix =
                                                                video.title.drop(20).ifEmpty {
                                                                        video.title
                                                                }
                                                        VideoSwipeRow(
                                                                video = video,
                                                                displayTitle = "...$suffix",
                                                                onPlay = onPlay,
                                                                onRename = onRename,
                                                                onRemove = onRemove,
                                                                modifier =
                                                                        Modifier.padding(
                                                                                start = 16.dp
                                                                        )
                                                        )
                                                }
                                        }
                                } else {
                                        items(groupVideos, key = { it.uriString }) { video ->
                                                VideoSwipeRow(
                                                        video = video,
                                                        onPlay = onPlay,
                                                        onRename = onRename,
                                                        onRemove = onRemove
                                                )
                                        }
                                }
                        }
                }
        }
}

@Composable
private fun VideoSwipeRow(
        video: AddedVideoEntry,
        displayTitle: String = video.title,
        onPlay: (AddedVideoEntry) -> Unit,
        onRename: ((AddedVideoEntry) -> Unit)?,
        onRemove: ((AddedVideoEntry) -> Unit)?,
        modifier: Modifier = Modifier
) {
        val dismissState =
                rememberSwipeToDismissBoxState(
                        confirmValueChange = { value ->
                                when (value) {
                                        SwipeToDismissBoxValue.EndToStart -> {
                                                onRename?.invoke(video)
                                                false
                                        }
                                        SwipeToDismissBoxValue.StartToEnd -> {
                                                onRemove?.invoke(video)
                                                false
                                        }
                                        SwipeToDismissBoxValue.Settled -> false
                                }
                        }
                )
        SwipeToDismissBox(
                state = dismissState,
                modifier = modifier,
                enableDismissFromStartToEnd = onRemove != null,
                enableDismissFromEndToStart = onRename != null,
                backgroundContent = {
                        val dir = dismissState.dismissDirection
                        val isDelete = dir == SwipeToDismissBoxValue.StartToEnd
                        val bgColor =
                                if (isDelete) {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                                } else {
                                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)
                                }
                        Box(
                                modifier =
                                        Modifier.fillMaxSize()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(bgColor)
                                                .padding(horizontal = 16.dp),
                                contentAlignment =
                                        if (isDelete) Alignment.CenterStart else Alignment.CenterEnd
                        ) {
                                Icon(
                                        imageVector =
                                                if (isDelete) Icons.Default.Delete
                                                else Icons.Default.Edit,
                                        contentDescription = null,
                                        tint =
                                                if (isDelete) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.secondary
                                )
                        }
                }
        ) {
                Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF181A24)),
                        modifier =
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable {
                                        onPlay(video)
                                }
                ) {
                        Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                        ) {
                                Icon(
                                        imageVector = Icons.Default.Movie,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(28.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Text(
                                        text = displayTitle,
                                        color = Color.White,
                                        style = MaterialTheme.typography.bodyLarge,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                )
                        }
                }
        }
}

private fun resolveUriDisplayName(context: android.content.Context, uri: Uri): String {
        if (uri.scheme == "content") {
                runCatching {
                        context.contentResolver.query(
                                        uri,
                                        arrayOf(OpenableColumns.DISPLAY_NAME),
                                        null,
                                        null,
                                        null
                                )
                                ?.use { cursor ->
                                        if (cursor.moveToFirst()) {
                                                val idx =
                                                        cursor.getColumnIndex(
                                                                OpenableColumns.DISPLAY_NAME
                                                        )
                                                if (idx >= 0) {
                                                        cursor.getString(idx)?.let {
                                                                return it
                                                        }
                                                }
                                        }
                                }
                }
        }
        return uri.lastPathSegment ?: "Video"
}

@Composable
private fun VideoThumbnail(uri: Uri, modifier: Modifier = Modifier) {
        val context = LocalContext.current
        val thumbnail by
                produceState<ImageBitmap?>(initialValue = null, uri) {
                        value =
                                withContext(Dispatchers.IO) {
                                        runCatching {
                                                        val bmp =
                                                                if (Build.VERSION.SDK_INT >=
                                                                                Build.VERSION_CODES
                                                                                        .Q
                                                                ) {
                                                                        context.contentResolver
                                                                                .loadThumbnail(
                                                                                        uri,
                                                                                        android.util
                                                                                                .Size(
                                                                                                        320,
                                                                                                        180
                                                                                                ),
                                                                                        null
                                                                                )
                                                                } else {
                                                                        @Suppress("DEPRECATION")
                                                                        MediaStore.Video.Thumbnails
                                                                                .getThumbnail(
                                                                                        context.contentResolver,
                                                                                        ContentUris
                                                                                                .parseId(
                                                                                                        uri
                                                                                                ),
                                                                                        MediaStore
                                                                                                .Video
                                                                                                .Thumbnails
                                                                                                .MINI_KIND,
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
                androidx.compose.foundation.Image(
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
                                imageVector = Icons.Default.Movie,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                                modifier = Modifier.size(32.dp)
                        )
                }
        }
}

private fun queryLocalVideos(context: android.content.Context): List<LocalVideo> {
        val videos = mutableListOf<LocalVideo>()
        val projection =
                arrayOf(
                        MediaStore.Video.Media._ID,
                        MediaStore.Video.Media.DISPLAY_NAME,
                        MediaStore.Video.Media.DURATION
                )
        val sortOrder = "${MediaStore.Video.Media.DATE_ADDED} DESC"
        context.contentResolver.query(
                        MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                        projection,
                        null,
                        null,
                        sortOrder
                )
                ?.use { cursor ->
                        val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                        val nameCol =
                                cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                        val durCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                        while (cursor.moveToNext()) {
                                val id = cursor.getLong(idCol)
                                val name = cursor.getString(nameCol) ?: "Video"
                                val duration = cursor.getLong(durCol)
                                val contentUri =
                                        ContentUris.withAppendedId(
                                                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                                                id
                                        )
                                videos.add(LocalVideo(contentUri, name, duration))
                        }
                }
        return videos
}

private fun formatDuration(durationMs: Long): String {
        val totalSeconds = (durationMs / 1000).coerceAtLeast(0)
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return if (hours > 0) {
                String.format("%d:%02d:%02d", hours, minutes, seconds)
        } else {
                String.format("%02d:%02d", minutes, seconds)
        }
}
