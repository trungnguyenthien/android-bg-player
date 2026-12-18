package com.example.bgplayer.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.bgplayer.AddedFolderEntry
import com.example.bgplayer.AddedVideoEntry
import com.example.bgplayer.HistoryEntry

@Composable
fun ResumePlaybackDialog(
    entry: HistoryEntry,
    onResume: () -> Unit,
    onPlayFromStart: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Resume Playback?") },
        text = {
            Text("Continue \"${entry.title}\" from ${formatDuration(entry.positionMs)}?")
        },
        confirmButton = {
            TextButton(onClick = onResume) {
                Text("Resume", color = MaterialTheme.colorScheme.primary)
            }
        },
        dismissButton = {
            TextButton(onClick = onPlayFromStart) {
                Text("Play from Start")
            }
        }
    )
}

@Composable
fun RenameFileDialog(
    initialName: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var renameText by remember(initialName) { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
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
            TextButton(onClick = { onConfirm(renameText) }) {
                Text("Rename")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun DeleteFileDialog(
    entry: AddedVideoEntry,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delete File") },
        text = {
            Text("Delete \"${entry.title}\" permanently from device storage?")
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Delete", color = MaterialTheme.colorScheme.primary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun RemoveFolderDialog(
    folder: AddedFolderEntry,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Remove Folder") },
        text = {
            Text(
                "Remove \"${folder.name}\" from the folder list? Files on your device will not be deleted."
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Remove", color = MaterialTheme.colorScheme.primary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun DeleteVideoGroupDialog(
    groupTitle: String,
    count: Int,
    deletePhysically: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (deletePhysically) "Delete Video Group" else "Remove Video Group") },
        text = {
            Text(
                if (deletePhysically) {
                    "Delete $count videos in \"$groupTitle...\" permanently from device storage?"
                } else {
                    "Remove $count videos in \"$groupTitle...\" from your video list?"
                }
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    if (deletePhysically) "Delete" else "Remove",
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
