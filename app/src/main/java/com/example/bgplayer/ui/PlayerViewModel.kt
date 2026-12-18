package com.example.bgplayer.ui

import android.app.Application
import android.net.Uri
import android.provider.DocumentsContract
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import com.example.bgplayer.AddedFolderEntry
import com.example.bgplayer.AddedVideoEntry
import com.example.bgplayer.CapturedMediaItem
import com.example.bgplayer.HistoryEntry
import com.example.bgplayer.LibraryStore
import com.example.bgplayer.MediaCaptureHelper
import com.example.bgplayer.PlaybackHistoryStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class GroupDeleteTarget(
    val groupTitle: String,
    val videos: List<AddedVideoEntry>,
    val deletePhysically: Boolean
)

data class PlayerUiState(
    val selectedTab: Int = 0,
    val isFullscreen: Boolean = false,
    val addedVideos: List<AddedVideoEntry> = emptyList(),
    val addedFolders: List<AddedFolderEntry> = emptyList(),
    val selectedFolder: AddedFolderEntry? = null,
    val folderVideos: List<AddedVideoEntry> = emptyList(),
    val isRefreshingFolder: Boolean = false,
    val showHistoryScreen: Boolean = false,
    val showCapturedMediaScreen: Boolean = false,
    val capturedMediaItems: List<CapturedMediaItem> = emptyList(),
    val historyEntries: List<HistoryEntry> = emptyList(),
    val renameTarget: AddedVideoEntry? = null,
    val deleteTarget: AddedVideoEntry? = null,
    val removeFolderTarget: AddedFolderEntry? = null,
    val deleteGroupTarget: GroupDeleteTarget? = null,
    val resumePromptTarget: HistoryEntry? = null,
    val resumeOnStart: Boolean = false,
    val groupPrefixLength: Int = 20
)

class PlayerViewModel(application: Application) : AndroidViewModel(application) {

    private val libraryStore = LibraryStore(application)
    private val historyStore = PlaybackHistoryStore(application)
    private val settingsPrefs =
        application.getSharedPreferences("bg_player_settings", android.content.Context.MODE_PRIVATE)

    private val _uiState = MutableStateFlow(
        PlayerUiState(
            addedVideos = libraryStore.getVideos(),
            addedFolders = libraryStore.getFolders(),
            historyEntries = historyStore.getHistory(),
            resumeOnStart = settingsPrefs.getBoolean(KEY_RESUME_ON_START, false),
            groupPrefixLength = settingsPrefs.getInt(KEY_GROUP_PREFIX_LENGTH, 20)
        )
    )
    val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()

    fun selectTab(tab: Int) {
        _uiState.update { state ->
            state.copy(
                selectedTab = tab,
                showHistoryScreen = false,
                showCapturedMediaScreen = false
            )
        }
    }

    fun openCapturedMedia() {
        val items = MediaCaptureHelper.queryCapturedMedia(getApplication())
        _uiState.update {
            it.copy(
                showCapturedMediaScreen = true,
                capturedMediaItems = items
            )
        }
    }

    fun closeCapturedMedia() {
        _uiState.update { it.copy(showCapturedMediaScreen = false) }
    }

    fun openHistory() {
        _uiState.update {
            it.copy(
                showHistoryScreen = true,
                historyEntries = historyStore.getHistory()
            )
        }
    }

    fun closeHistory() {
        _uiState.update { it.copy(showHistoryScreen = false) }
    }

    fun setFullscreen(fullscreen: Boolean) {
        _uiState.update { it.copy(isFullscreen = fullscreen) }
    }

    fun addVideo(uriString: String, title: String) {
        libraryStore.addVideo(uriString, title)
        _uiState.update { it.copy(addedVideos = libraryStore.getVideos()) }
    }

    fun removeVideoFromList(uriString: String) {
        libraryStore.removeVideo(uriString)
        _uiState.update { it.copy(addedVideos = libraryStore.getVideos()) }
    }

    fun addFolder(treeUriString: String, name: String) {
        libraryStore.addFolder(treeUriString, name)
        _uiState.update { it.copy(addedFolders = libraryStore.getFolders()) }
    }

    fun requestRemoveFolder(folder: AddedFolderEntry) {
        _uiState.update { it.copy(removeFolderTarget = folder) }
    }

    fun dismissRemoveFolder() {
        _uiState.update { it.copy(removeFolderTarget = null) }
    }

    fun confirmRemoveFolder() {
        val target = _uiState.value.removeFolderTarget ?: return
        libraryStore.removeFolder(target.treeUriString)
        _uiState.update {
            it.copy(
                addedFolders = libraryStore.getFolders(),
                removeFolderTarget = null
            )
        }
    }

    fun openFolder(folder: AddedFolderEntry) {
        val videos = LibraryStore.queryVideosInFolder(
            getApplication(),
            Uri.parse(folder.treeUriString)
        )
        _uiState.update {
            it.copy(
                selectedFolder = folder,
                folderVideos = videos
            )
        }
    }

    fun closeFolder() {
        _uiState.update { it.copy(selectedFolder = null, folderVideos = emptyList()) }
    }

    fun reloadActiveFolder() {
        val folder = _uiState.value.selectedFolder ?: return
        _uiState.update { it.copy(isRefreshingFolder = true) }
        val videos = LibraryStore.queryVideosInFolder(
            getApplication(),
            Uri.parse(folder.treeUriString)
        )
        _uiState.update {
            it.copy(
                folderVideos = videos,
                isRefreshingFolder = false
            )
        }
    }

    fun saveProgress(uriString: String, title: String, positionMs: Long, durationMs: Long) {
        historyStore.saveProgress(uriString, title, positionMs, durationMs)
        _uiState.update { it.copy(historyEntries = historyStore.getHistory()) }
    }

    fun removeHistoryEntry(uriString: String) {
        historyStore.removeEntry(uriString)
        _uiState.update { it.copy(historyEntries = historyStore.getHistory()) }
    }

    fun clearHistory() {
        historyStore.clearHistory()
        _uiState.update { it.copy(historyEntries = emptyList()) }
    }

    fun requestRename(entry: AddedVideoEntry) {
        _uiState.update { it.copy(renameTarget = entry) }
    }

    fun dismissRename() {
        _uiState.update { it.copy(renameTarget = null) }
    }

    fun confirmRename(newName: String) {
        val target = _uiState.value.renameTarget ?: return
        val trimmed = newName.trim()
        if (trimmed.isNotEmpty()) {
            val app = getApplication<Application>()
            val uri = Uri.parse(target.uriString)
            val newUri = runCatching {
                DocumentsContract.renameDocument(app.contentResolver, uri, trimmed)
            }.getOrNull()
            if (newUri != null) {
                libraryStore.renameVideo(target.uriString, newUri.toString(), trimmed)
                _uiState.update { it.copy(addedVideos = libraryStore.getVideos()) }
                reloadActiveFolder()
                Toast.makeText(app, "Renamed to $trimmed", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(app, "Cannot rename this file", Toast.LENGTH_SHORT).show()
            }
        }
        _uiState.update { it.copy(renameTarget = null) }
    }

    fun requestDelete(entry: AddedVideoEntry) {
        _uiState.update { it.copy(deleteTarget = entry) }
    }

    fun dismissDelete() {
        _uiState.update { it.copy(deleteTarget = null) }
    }

    fun confirmDelete() {
        val target = _uiState.value.deleteTarget ?: return
        val app = getApplication<Application>()
        val uri = Uri.parse(target.uriString)
        val deleted = runCatching {
            DocumentsContract.deleteDocument(app.contentResolver, uri)
        }.getOrDefault(false)
        if (deleted) {
            libraryStore.removeVideo(target.uriString)
            historyStore.removeEntry(target.uriString)
            _uiState.update {
                it.copy(
                    addedVideos = libraryStore.getVideos(),
                    historyEntries = historyStore.getHistory()
                )
            }
            reloadActiveFolder()
            Toast.makeText(app, "File deleted", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(app, "Cannot delete this file", Toast.LENGTH_SHORT).show()
        }
        _uiState.update { it.copy(deleteTarget = null) }
    }

    fun requestRemoveVideoGroup(
        groupTitle: String,
        videos: List<AddedVideoEntry>,
        deletePhysically: Boolean
    ) {
        _uiState.update {
            it.copy(
                deleteGroupTarget =
                    GroupDeleteTarget(
                        groupTitle = groupTitle,
                        videos = videos,
                        deletePhysically = deletePhysically
                    )
            )
        }
    }

    fun dismissDeleteGroup() {
        _uiState.update { it.copy(deleteGroupTarget = null) }
    }

    fun confirmDeleteGroup() {
        val target = _uiState.value.deleteGroupTarget ?: return
        val app = getApplication<Application>()
        if (target.deletePhysically) {
            var deletedCount = 0
            target.videos.forEach { video ->
                val uri = Uri.parse(video.uriString)
                val deleted =
                    runCatching {
                        DocumentsContract.deleteDocument(app.contentResolver, uri)
                    }.getOrDefault(false)
                if (deleted) {
                    libraryStore.removeVideo(video.uriString)
                    historyStore.removeEntry(video.uriString)
                    deletedCount++
                }
            }
            _uiState.update {
                it.copy(
                    addedVideos = libraryStore.getVideos(),
                    historyEntries = historyStore.getHistory()
                )
            }
            reloadActiveFolder()
            val msg =
                when (deletedCount) {
                    0 -> "Cannot delete files"
                    target.videos.size -> "Deleted $deletedCount files"
                    else -> "Deleted $deletedCount of ${target.videos.size} files"
                }
            Toast.makeText(app, msg, Toast.LENGTH_SHORT).show()
        } else {
            target.videos.forEach { video ->
                libraryStore.removeVideo(video.uriString)
            }
            _uiState.update { it.copy(addedVideos = libraryStore.getVideos()) }
            Toast.makeText(
                app,
                "Removed ${target.videos.size} videos from list",
                Toast.LENGTH_SHORT
            ).show()
        }
        _uiState.update { it.copy(deleteGroupTarget = null) }
    }

    fun requestPlay(
        uri: Uri,
        title: String,
        onPlayImmediately: (Uri, String, Long) -> Unit
    ) {
        val existing = historyStore.getHistory().find { it.uriString == uri.toString() }
        if (existing != null && existing.positionMs > 3000L) {
            _uiState.update { it.copy(resumePromptTarget = existing.copy(title = title)) }
        } else {
            _uiState.update { it.copy(selectedTab = 0) }
            onPlayImmediately(uri, title, 0L)
        }
    }

    fun dismissResumePrompt() {
        _uiState.update { it.copy(resumePromptTarget = null) }
    }

    fun confirmResume(onPlay: (Uri, String, Long) -> Unit) {
        val entry = _uiState.value.resumePromptTarget ?: return
        _uiState.update { it.copy(selectedTab = 0, resumePromptTarget = null) }
        onPlay(Uri.parse(entry.uriString), entry.title, entry.positionMs)
    }

    fun confirmPlayFromStart(onPlay: (Uri, String, Long) -> Unit) {
        val entry = _uiState.value.resumePromptTarget ?: return
        _uiState.update { it.copy(selectedTab = 0, resumePromptTarget = null) }
        onPlay(Uri.parse(entry.uriString), entry.title, 0L)
    }

    fun setResumeOnStart(enabled: Boolean) {
        settingsPrefs.edit().putBoolean(KEY_RESUME_ON_START, enabled).apply()
        _uiState.update { it.copy(resumeOnStart = enabled) }
    }

    fun setGroupPrefixLength(length: Int) {
        settingsPrefs.edit().putInt(KEY_GROUP_PREFIX_LENGTH, length).apply()
        _uiState.update { it.copy(groupPrefixLength = length) }
    }

    companion object {
        private const val KEY_RESUME_ON_START = "resume_on_start"
        private const val KEY_GROUP_PREFIX_LENGTH = "group_prefix_length"
    }
}
