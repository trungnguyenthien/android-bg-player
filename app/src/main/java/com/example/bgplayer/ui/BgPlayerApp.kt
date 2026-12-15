package com.example.bgplayer.ui

import android.Manifest
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LibraryAdd
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.session.MediaController
import com.example.bgplayer.AddedFolderEntry
import com.example.bgplayer.ui.components.DeleteFileDialog
import com.example.bgplayer.ui.components.RenameFileDialog
import com.example.bgplayer.ui.components.ResumePlaybackDialog
import com.example.bgplayer.ui.components.resolveUriDisplayName
import com.example.bgplayer.ui.screens.CapturesScreen
import com.example.bgplayer.ui.screens.FolderScreen
import com.example.bgplayer.ui.screens.HistoryScreen
import com.example.bgplayer.ui.screens.PlayerScreen
import com.example.bgplayer.ui.screens.SettingsScreen
import com.example.bgplayer.ui.screens.VideoScreen
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BgPlayerApp(
    controller: MediaController?,
    onPlayUri: (Uri, String, Long) -> Unit,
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
    var isEnded by remember { mutableStateOf(false) }
    var currentTitle by remember { mutableStateOf<String?>(null) }
    var hasMediaItem by remember { mutableStateOf(false) }
    var playbackSpeed by remember { mutableStateOf(1.0f) }
    var isLooping by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(false) }
    var isPortraitVideo by remember { mutableStateOf(false) }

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

    fun requestPlay(uri: Uri, title: String) {
        playerViewModel.requestPlay(uri, title, onPlayUri)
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

    BackHandler(enabled = !isFullscreen && uiState.showCapturedMediaScreen) {
        playerViewModel.closeCapturedMedia()
    }

    BackHandler(
        enabled =
            !isFullscreen &&
                !uiState.showHistoryScreen &&
                !uiState.showCapturedMediaScreen &&
                selectedTab == 2 &&
                selectedFolder != null
    ) {
        playerViewModel.closeFolder()
    }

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

    DisposableEffect(controller) {
        if (controller == null) {
            onDispose {}
        } else {
            val syncState = {
                isPlaying = controller.isPlaying
                isEnded =
                    controller.playbackState == Player.STATE_ENDED &&
                        controller.repeatMode != Player.REPEAT_MODE_ONE
                hasMediaItem = controller.mediaItemCount > 0
                playbackSpeed = controller.playbackParameters.speed
                isLooping = controller.repeatMode == Player.REPEAT_MODE_ONE
                isMuted = controller.volume == 0f
                currentTitle =
                    controller.currentMediaItem?.mediaMetadata?.title?.toString()
                        ?: controller.currentMediaItem?.localConfiguration?.uri?.lastPathSegment
            }
            syncState()
            val listener =
                object : Player.Listener {
                    override fun onIsPlayingChanged(playing: Boolean) = syncState()

                    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) =
                        syncState()

                    override fun onPlaybackStateChanged(playbackState: Int) = syncState()

                    override fun onRepeatModeChanged(repeatMode: Int) = syncState()

                    override fun onVideoSizeChanged(videoSize: VideoSize) {
                        if (videoSize.width > 0 && videoSize.height > 0) {
                            val ratio =
                                (videoSize.width * videoSize.pixelWidthHeightRatio) /
                                    videoSize.height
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
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val filePickerLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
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
                BgPlayerTopBar(
                    selectedTab = selectedTab,
                    isGridView = isGridView,
                    showCapturedMediaScreen = uiState.showCapturedMediaScreen,
                    showHistoryScreen = uiState.showHistoryScreen,
                    hasHistory = historyEntries.isNotEmpty(),
                    activeFolder =
                        if (selectedTab == 2 && !uiState.showHistoryScreen) selectedFolder
                        else null,
                    onCloseCapturedMedia = { playerViewModel.closeCapturedMedia() },
                    onCloseHistory = { playerViewModel.closeHistory() },
                    onClearHistory = { playerViewModel.clearHistory() },
                    onCloseFolder = { playerViewModel.closeFolder() },
                    onToggleGridView = { playerViewModel.toggleGridView() },
                    onOpenHistory = { playerViewModel.openHistory() },
                    onOpenFilePicker = { filePickerLauncher.launch(arrayOf("video/*")) },
                    onOpenFolderPicker = { folderPickerLauncher.launch(null) }
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (!isFullscreen) {
                BgPlayerBottomBar(
                    selectedTab = selectedTab,
                    onSelectTab = { playerViewModel.selectTab(it) }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier =
                Modifier.fillMaxSize().padding(
                    if (isFullscreen) PaddingValues(0.dp) else innerPadding
                )
        ) {
            when {
                uiState.showCapturedMediaScreen -> {
                    CapturesScreen(
                        capturedItems = uiState.capturedMediaItems,
                        onPauseMainPlayer = {
                            if (controller?.isPlaying == true) {
                                controller.pause()
                            }
                        }
                    )
                }
                uiState.showHistoryScreen -> {
                    HistoryScreen(
                        historyEntries = historyEntries,
                        onPlayEntry = { entry ->
                            playerViewModel.closeHistory()
                            playerViewModel.selectTab(0)
                            onPlayUri(Uri.parse(entry.uriString), entry.title, entry.positionMs)
                        },
                        onRemoveEntry = { uriString ->
                            playerViewModel.removeHistoryEntry(uriString)
                        }
                    )
                }
                selectedTab == 0 -> {
                    PlayerScreen(
                        controller = controller,
                        isFullscreen = isFullscreen,
                        isPlaying = isPlaying,
                        isEnded = isEnded,
                        hasMediaItem = hasMediaItem,
                        currentTitle = currentTitle,
                        playbackSpeed = playbackSpeed,
                        isLooping = isLooping,
                        isMuted = isMuted,
                        onPlaybackSpeedChange = { playbackSpeed = it },
                        onLoopingChange = { isLooping = it },
                        onMutedChange = { isMuted = it },
                        onSetFullscreen = { playerViewModel.setFullscreen(it) }
                    )
                }
                selectedTab == 1 -> {
                    VideoScreen(
                        videos = addedVideos,
                        isGridView = isGridView,
                        groupPrefixLength = uiState.groupPrefixLength,
                        onAddVideo = { filePickerLauncher.launch(arrayOf("video/*")) },
                        onPlay = { entry ->
                            requestPlay(Uri.parse(entry.uriString), entry.title)
                        },
                        onRename = { entry -> playerViewModel.requestRename(entry) },
                        onRemove = { entry -> playerViewModel.removeVideoFromList(entry.uriString) }
                    )
                }
                selectedTab == 2 -> {
                    FolderScreen(
                        folders = addedFolders,
                        selectedFolder = selectedFolder,
                        folderVideos = folderVideos,
                        isRefreshingFolder = isRefreshingFolder,
                        isGridView = isGridView,
                        groupPrefixLength = uiState.groupPrefixLength,
                        onAddFolder = { folderPickerLauncher.launch(null) },
                        onOpenFolder = { folder -> playerViewModel.openFolder(folder) },
                        onRemoveFolder = { uri -> playerViewModel.removeFolder(uri) },
                        onRefreshFolder = { playerViewModel.reloadActiveFolder() },
                        onPlay = { entry ->
                            requestPlay(Uri.parse(entry.uriString), entry.title)
                        },
                        onRename = { entry -> playerViewModel.requestRename(entry) },
                        onDelete = { entry -> playerViewModel.requestDelete(entry) }
                    )
                }
                else -> {
                    SettingsScreen(
                        resumeOnStart = uiState.resumeOnStart,
                        groupPrefixLength = uiState.groupPrefixLength,
                        onResumeOnStartChange = { playerViewModel.setResumeOnStart(it) },
                        onGroupPrefixLengthChange = { playerViewModel.setGroupPrefixLength(it) },
                        onOpenCapturedMedia = { playerViewModel.openCapturedMedia() }
                    )
                }
            }

            uiState.resumePromptTarget?.let { entry ->
                ResumePlaybackDialog(
                    entry = entry,
                    onResume = { playerViewModel.confirmResume(onPlayUri) },
                    onPlayFromStart = { playerViewModel.confirmPlayFromStart(onPlayUri) },
                    onDismiss = { playerViewModel.dismissResumePrompt() }
                )
            }

            uiState.renameTarget?.let { target ->
                RenameFileDialog(
                    initialName = target.title,
                    onConfirm = { newName -> playerViewModel.confirmRename(newName) },
                    onDismiss = { playerViewModel.dismissRename() }
                )
            }

            uiState.deleteTarget?.let { target ->
                DeleteFileDialog(
                    entry = target,
                    onConfirm = { playerViewModel.confirmDelete() },
                    onDismiss = { playerViewModel.dismissDelete() }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BgPlayerTopBar(
    selectedTab: Int,
    isGridView: Boolean,
    showCapturedMediaScreen: Boolean,
    showHistoryScreen: Boolean,
    hasHistory: Boolean,
    activeFolder: AddedFolderEntry?,
    onCloseCapturedMedia: () -> Unit,
    onCloseHistory: () -> Unit,
    onClearHistory: () -> Unit,
    onCloseFolder: () -> Unit,
    onToggleGridView: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenFilePicker: () -> Unit,
    onOpenFolderPicker: () -> Unit
) {
    val barColors =
        TopAppBarDefaults.topAppBarColors(
            containerColor = Color(0xFF14161F),
            titleContentColor = Color(0xFFF2F3F7)
        )
    when {
        showCapturedMediaScreen -> {
            TopAppBar(
                title = { Text("Captures & Recordings") },
                navigationIcon = {
                    IconButton(onClick = onCloseCapturedMedia) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                },
                colors = barColors
            )
        }
        showHistoryScreen -> {
            TopAppBar(
                title = { Text("History") },
                navigationIcon = {
                    IconButton(onClick = onCloseHistory) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                },
                colors = barColors,
                actions = {
                    if (hasHistory) {
                        TextButton(onClick = onClearHistory) {
                            Text("Clear All", color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            )
        }
        activeFolder != null -> {
            TopAppBar(
                title = {
                    Text(
                        text = activeFolder.name,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onCloseFolder) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to folders",
                            tint = Color.White
                        )
                    }
                },
                colors = barColors,
                actions = {
                    IconButton(onClick = onToggleGridView) {
                        Icon(
                            imageVector =
                                if (isGridView) Icons.AutoMirrored.Filled.ViewList
                                else Icons.Default.GridView,
                            contentDescription =
                                if (isGridView) "Switch to list" else "Switch to grid",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            )
        }
        selectedTab == 0 -> {
            CenterAlignedTopAppBar(
                title = { Text("DrStrange Player") },
                navigationIcon = {
                    IconButton(onClick = onOpenHistory) {
                        Icon(
                            Icons.Default.History,
                            contentDescription = "History",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                },
                colors = barColors,
                actions = {
                    IconButton(onClick = onOpenFilePicker) {
                        Icon(
                            Icons.Default.FolderOpen,
                            contentDescription = "Open video file",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            )
        }
        else -> {
            TopAppBar(
                title = { Text("DrStrange Player") },
                colors = barColors,
                actions = {
                    when (selectedTab) {
                        1 -> {
                            IconButton(onClick = onOpenFilePicker) {
                                Icon(
                                    Icons.Default.LibraryAdd,
                                    contentDescription = "Add Video",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(onClick = onToggleGridView) {
                                Icon(
                                    imageVector =
                                        if (isGridView) Icons.AutoMirrored.Filled.ViewList
                                        else Icons.Default.GridView,
                                    contentDescription =
                                        if (isGridView) "Switch to list" else "Switch to grid",
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                        2 -> {
                            IconButton(onClick = onOpenFolderPicker) {
                                Icon(
                                    Icons.Default.CreateNewFolder,
                                    contentDescription = "Add Folder",
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                        3 -> Unit
                        else -> {
                            IconButton(onClick = onOpenHistory) {
                                Icon(
                                    Icons.Default.History,
                                    contentDescription = "History",
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                            }
                            IconButton(onClick = onOpenFilePicker) {
                                Icon(
                                    Icons.Default.FolderOpen,
                                    contentDescription = "Open video file",
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                }
            )
        }
    }
}

@Composable
private fun BgPlayerBottomBar(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit
) {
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
            onClick = { onSelectTab(0) },
            icon = { Icon(Icons.Default.PlayArrow, contentDescription = null) },
            label = { Text("Player") },
            colors = itemColors
        )
        NavigationBarItem(
            selected = selectedTab == 1,
            onClick = { onSelectTab(1) },
            icon = { Icon(Icons.Default.Movie, contentDescription = null) },
            label = { Text("Video") },
            colors = itemColors
        )
        NavigationBarItem(
            selected = selectedTab == 2,
            onClick = { onSelectTab(2) },
            icon = { Icon(Icons.Default.Folder, contentDescription = null) },
            label = { Text("Folder") },
            colors = itemColors
        )
        NavigationBarItem(
            selected = selectedTab == 3,
            onClick = { onSelectTab(3) },
            icon = { Icon(Icons.Default.Settings, contentDescription = null) },
            label = { Text("Setting") },
            colors = itemColors
        )
    }
}
