package com.example.bgplayer

import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.bgplayer.ui.BgPlayerApp
import com.example.bgplayer.ui.components.resolveUriDisplayName
import com.example.bgplayer.ui.theme.DrStrangeTheme
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController by mutableStateOf<MediaController?>(null)
    private var pendingUri by mutableStateOf<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingIntent(intent)

        setContent {
            DrStrangeTheme {
                var showSplash by remember { mutableStateOf(intent?.action != Intent.ACTION_VIEW) }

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
                            }
                    )
                    if (showSplash) {
                        Image(
                                painter = painterResource(id = R.drawable.splash_bg),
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
        val sessionToken = SessionToken(this, ComponentName(this, PlaybackService::class.java))
        val future = MediaController.Builder(this, sessionToken).buildAsync()
        controllerFuture = future
        future.addListener(
                {
                    val controller = future.get()
                    mediaController = controller
                    pendingUri?.let { uri ->
                        pendingUri = null
                        playUri(uri, resolveUriDisplayName(this, uri))
                    }
                            ?: run {
                                val resumeOnStart =
                                        getSharedPreferences("bg_player_settings", MODE_PRIVATE)
                                                .getBoolean("resume_on_start", false)
                                if (resumeOnStart && controller.mediaItemCount == 0) {
                                    PlaybackHistoryStore(this).getHistory().firstOrNull()?.let {
                                            last ->
                                        preparePausedUri(
                                                Uri.parse(last.uriString),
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
                playUri(uri, resolveUriDisplayName(this, uri))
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
}
