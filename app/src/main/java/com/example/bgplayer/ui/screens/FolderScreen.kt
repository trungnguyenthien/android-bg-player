package com.example.bgplayer.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.bgplayer.AddedFolderEntry
import com.example.bgplayer.AddedVideoEntry
import com.example.bgplayer.ui.components.EmptyStateView
import com.example.bgplayer.ui.components.VideoCollectionView

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FolderScreen(
    folders: List<AddedFolderEntry>,
    selectedFolder: AddedFolderEntry?,
    folderVideos: List<AddedVideoEntry>,
    isRefreshingFolder: Boolean,
    groupPrefixLength: Int,
    onAddFolder: () -> Unit,
    onOpenFolder: (AddedFolderEntry) -> Unit,
    onRemoveFolder: (AddedFolderEntry) -> Unit,
    onRefreshFolder: () -> Unit,
    onPlay: (AddedVideoEntry) -> Unit,
    onRename: (AddedVideoEntry) -> Unit,
    onDelete: (AddedVideoEntry) -> Unit,
    onDeleteGroup: (String, List<AddedVideoEntry>) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize().padding(16.dp)) {
        if (selectedFolder == null) {
            if (folders.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Default.Folder,
                    title = "No Folders Yet",
                    subtitle = "Add a folder from your device to browse its videos.",
                    actionLabel = "ADD FOLDER",
                    onAction = onAddFolder
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(folders, key = { it.treeUriString }) { folder ->
                        val dismissState =
                            rememberSwipeToDismissBoxState(
                                confirmValueChange = { value ->
                                    if (value == SwipeToDismissBoxValue.StartToEnd) {
                                        onRemoveFolder(folder)
                                        false
                                    } else {
                                        false
                                    }
                                }
                            )
                        SwipeToDismissBox(
                            state = dismissState,
                            enableDismissFromEndToStart = false,
                            backgroundContent = {
                                Box(
                                    modifier =
                                        Modifier.fillMaxSize()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                MaterialTheme.colorScheme.primary.copy(
                                                    alpha = 0.25f
                                                )
                                            )
                                            .padding(horizontal = 16.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Remove folder",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        ) {
                            Card(
                                colors =
                                    CardDefaults.cardColors(containerColor = Color(0xFF181A24)),
                                modifier =
                                    Modifier.fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onOpenFolder(folder) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Folder,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        text = folder.name,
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
                }
            }
        } else {
            PullToRefreshBox(
                isRefreshing = isRefreshingFolder,
                onRefresh = onRefreshFolder,
                modifier = Modifier.fillMaxSize()
            ) {
                if (folderVideos.isEmpty()) {
                    EmptyStateView(
                        icon = Icons.Default.FolderOpen,
                        title = "Empty Folder",
                        subtitle = "No video files were found in this folder.",
                        actionLabel = "TRY AGAIN",
                        onAction = onRefreshFolder
                    )
                } else {
                    VideoCollectionView(
                        videos = folderVideos,
                        groupPrefixLength = groupPrefixLength,
                        onPlay = onPlay,
                        onRename = onRename,
                        onRemove = onDelete,
                        onRemoveGroup = onDeleteGroup
                    )
                }
            }
        }
    }
}
