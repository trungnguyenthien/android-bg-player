package com.example.bgplayer.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Movie
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.bgplayer.AddedVideoEntry
import com.example.bgplayer.ui.components.EmptyStateView
import com.example.bgplayer.ui.components.VideoCollectionView

@Composable
fun VideoScreen(
    videos: List<AddedVideoEntry>,
    groupPrefixLength: Int,
    onAddVideo: () -> Unit,
    onPlay: (AddedVideoEntry) -> Unit,
    onRename: (AddedVideoEntry) -> Unit,
    onRemove: (AddedVideoEntry) -> Unit,
    onRemoveGroup: (String, List<AddedVideoEntry>) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize().padding(16.dp)) {
        if (videos.isEmpty()) {
            EmptyStateView(
                icon = Icons.Default.Movie,
                title = "No Videos Yet",
                subtitle = "Add local video files to build your personal playlist.",
                actionLabel = "ADD VIDEO",
                onAction = onAddVideo
            )
        } else {
            VideoCollectionView(
                videos = videos,
                groupPrefixLength = groupPrefixLength,
                onPlay = onPlay,
                onRename = onRename,
                onRemove = onRemove,
                onRemoveGroup = onRemoveGroup
            )
        }
    }
}
