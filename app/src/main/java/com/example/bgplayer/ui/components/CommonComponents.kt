package com.example.bgplayer.ui.components

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.bgplayer.AddedVideoEntry
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun EmptyStateView(
    icon: ImageVector,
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
fun VideoCollectionView(
    videos: List<AddedVideoEntry>,
    isGridView: Boolean,
    groupPrefixLength: Int = 20,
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
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF181A24)),
                    modifier =
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable {
                            onPlay(video)
                        }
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
    } else if (groupPrefixLength <= 0) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(videos, key = { it.uriString }) { video ->
                VideoSwipeRow(
                    video = video,
                    onPlay = onPlay,
                    onRename = onRename,
                    onRemove = onRemove
                )
            }
        }
    } else {
        val grouped =
            remember(videos, groupPrefixLength) {
                videos.groupBy { it.title.take(groupPrefixLength) }
            }
        val expandedGroups = remember { mutableStateMapOf<String, Boolean>() }
        LazyColumn {
            grouped.entries.forEachIndexed { groupIndex, (prefix, groupVideos) ->
                if (groupIndex > 0) {
                    item(key = "spacer_$groupIndex") {
                        Spacer(Modifier.height(8.dp))
                    }
                }
                if (groupVideos.size > 1) {
                    val isExpanded = expandedGroups[prefix] ?: false
                    item(key = "group_$prefix") {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF1F2230)),
                            modifier =
                                Modifier.fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        expandedGroups[prefix] = !isExpanded
                                    }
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
                                    text = "$prefix... (${groupVideos.size})",
                                    color = Color.White,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector =
                                        if (isExpanded) Icons.Default.ExpandLess
                                        else Icons.Default.ExpandMore,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                    if (isExpanded) {
                        itemsIndexed(groupVideos, key = { _, it -> it.uriString }) {
                            childIndex,
                            video
                            ->
                            val suffix =
                                video.title.drop(groupPrefixLength).ifEmpty { video.title }
                            Column(modifier = Modifier.padding(start = 16.dp)) {
                                if (childIndex > 0) {
                                    HorizontalDivider(
                                        thickness = 0.5.dp,
                                        color = Color(0xFF262938)
                                    )
                                }
                                VideoSwipeRow(
                                    video = video,
                                    displayTitle = "...$suffix",
                                    onPlay = onPlay,
                                    onRename = onRename,
                                    onRemove = onRemove,
                                    isGroupedChild = true
                                )
                            }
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
    modifier: Modifier = Modifier,
    isGroupedChild: Boolean = false
) {
    val rowShape = if (isGroupedChild) RectangleShape else RoundedCornerShape(10.dp)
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
                        .clip(rowShape)
                        .background(bgColor)
                        .padding(horizontal = 16.dp),
                contentAlignment =
                    if (isDelete) Alignment.CenterStart
                    else Alignment.CenterEnd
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
            shape = rowShape,
            colors = CardDefaults.cardColors(containerColor = Color(0xFF181A24)),
            modifier =
                Modifier.fillMaxWidth()
                    .clip(rowShape)
                    .clickable { onPlay(video) }
        ) {
            Row(
                modifier =
                    if (isGroupedChild) {
                        Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    } else {
                        Modifier.padding(12.dp)
                    },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Movie,
                    contentDescription = null,
                    tint =
                        if (isGroupedChild) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                    modifier = Modifier.size(if (isGroupedChild) 20.dp else 28.dp)
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = displayTitle,
                    color = Color.White,
                    style =
                        if (isGroupedChild) {
                            MaterialTheme.typography.bodyMedium
                        } else {
                            MaterialTheme.typography.bodyLarge
                        },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun VideoThumbnail(uri: Uri, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val thumbnail by
        produceState<ImageBitmap?>(initialValue = null, uri) {
            value =
                withContext(Dispatchers.IO) {
                    runCatching {
                        val bmp =
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                context.contentResolver.loadThumbnail(
                                    uri,
                                    android.util.Size(320, 180),
                                    null
                                )
                            } else {
                                @Suppress("DEPRECATION")
                                MediaStore.Video.Thumbnails.getThumbnail(
                                    context.contentResolver,
                                    ContentUris.parseId(uri),
                                    MediaStore.Video.Thumbnails.MINI_KIND,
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
                imageVector = Icons.Default.Movie,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                modifier = Modifier.size(32.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaybackProgressBar(
    currentPosMs: Long,
    totalDurMs: Long,
    isDragging: Boolean,
    sliderPosMs: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    sliderHeight: Dp = 24.dp,
    timeTextColor: Color = Color(0xFFAAAAAA),
    modifier: Modifier = Modifier
) {
    val maxDur = totalDurMs.coerceAtLeast(1L).toFloat()
    val displayPos = if (isDragging) sliderPosMs.toLong() else currentPosMs
    val playedColor = MaterialTheme.colorScheme.primary
    Column(modifier = modifier.fillMaxWidth()) {
        Slider(
            value = (if (isDragging) sliderPosMs else currentPosMs.toFloat()).coerceIn(0f, maxDur),
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            valueRange = 0f..maxDur,
            thumb = {
                Box(
                    modifier =
                        Modifier.size(12.dp)
                            .clip(CircleShape)
                            .background(playedColor)
                )
            },
            track = { sliderState ->
                val fraction =
                    if (sliderState.valueRange.endInclusive > 0f) {
                        (sliderState.value / sliderState.valueRange.endInclusive).coerceIn(0f, 1f)
                    } else {
                        0f
                    }
                Box(
                    modifier =
                        Modifier.fillMaxWidth()
                            .height(2.dp)
                            .clip(RoundedCornerShape(1.dp))
                            .background(Color(0xFF3A3D4D))
                ) {
                    Box(
                        modifier =
                            Modifier.fillMaxWidth(fraction)
                                .height(2.dp)
                                .background(playedColor)
                    )
                }
            },
            modifier = Modifier.fillMaxWidth().height(sliderHeight)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = formatDuration(displayPos),
                style = MaterialTheme.typography.labelSmall,
                color = timeTextColor
            )
            Text(
                text = formatDuration(totalDurMs),
                style = MaterialTheme.typography.labelSmall,
                color = timeTextColor
            )
        }
    }
}

fun formatDuration(durationMs: Long): String {
    val totalSeconds = (durationMs / 1000).coerceAtLeast(0)
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}

fun resolveUriDisplayName(context: Context, uri: Uri): String {
    if (uri.scheme == "content") {
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        cursor.getString(idx)?.let { return it }
                    }
                }
            }
        }
    }
    return uri.lastPathSegment ?: "Video"
}
