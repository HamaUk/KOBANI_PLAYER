package com.aistudio.kurdiptv.kpqmz.ui

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.content.ContextWrapper
import android.net.Uri
import android.os.Build
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.delay

fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@OptIn(UnstableApi::class)
@Composable
fun VideoPlayerScreen(
    channelId: Int,
    viewModel: MainViewModel,
    bufferSizeMb: Int,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var showTimerDialog by remember { mutableStateOf(false) }
    var sleepTimerMinutes by remember { mutableStateOf(0) }
    var currentChannel by remember { mutableStateOf<com.aistudio.kurdiptv.kpqmz.data.Channel?>(null) }
    var channelList by remember { mutableStateOf<List<com.aistudio.kurdiptv.kpqmz.data.Channel>>(emptyList()) }
    var showDrawer by remember { mutableStateOf(false) }
    var isAudioOnly by remember { mutableStateOf(false) }
    var resizeMode by remember { mutableStateOf(AspectRatioFrameLayout.RESIZE_MODE_FIT) }
    
    // Parental Control State
    val parentalPin by viewModel.parentalPin.collectAsState()
    var pinToUnlock by remember { mutableStateOf("") }
    var isUnlocked by remember { mutableStateOf(false) }
    var requiresPin by remember { mutableStateOf(false) }

    // Pinch-to-zoom state
    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    // Single ExoPlayer instance optimized for fast channel switching
    val exoPlayer = remember {
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                DefaultLoadControl.DEFAULT_MIN_BUFFER_MS,
                DefaultLoadControl.DEFAULT_MAX_BUFFER_MS,
                DefaultLoadControl.DEFAULT_BUFFER_FOR_PLAYBACK_MS,
                DefaultLoadControl.DEFAULT_BUFFER_FOR_PLAYBACK_AFTER_REBUFFER_MS
            )
            .setTargetBufferBytes(bufferSizeMb * 1024 * 1024)
            .build()
            
        val mediaSourceFactory = DefaultMediaSourceFactory(context)

        ExoPlayer.Builder(context)
            .setMediaSourceFactory(mediaSourceFactory)
            .setLoadControl(loadControl)
            .build()
    }

    DisposableEffect(Unit) {
        onDispose {
            exoPlayer.release()
        }
    }

    LaunchedEffect(channelId) {
        if (currentChannel == null) {
            currentChannel = viewModel.getChannelById(channelId)
        }
        currentChannel?.let {
            viewModel.getChannelsForPlaylist(it.playlistId).collect { list ->
                channelList = list
            }
        }
    }

    // Play stream seamlessly when currentChannel changes
    LaunchedEffect(currentChannel?.streamUrl) {
        currentChannel?.let { channel ->
            requiresPin = viewModel.isAdultChannel(channel) && parentalPin != null
            if (!requiresPin || isUnlocked) {
                // Save to Watch History
                viewModel.addWatchHistory(channel.id)
                
                channel.streamUrl.let { url ->
                    exoPlayer.setMediaItem(MediaItem.fromUri(Uri.parse(url)))
                    exoPlayer.prepare()
                    exoPlayer.playWhenReady = true
                }
            } else {
                exoPlayer.stop()
                exoPlayer.clearMediaItems()
            }
        }
    }

    // Radio Mode toggler
    LaunchedEffect(isAudioOnly) {
        val params = exoPlayer.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, isAudioOnly)
            .build()
        exoPlayer.trackSelectionParameters = params
    }

    LaunchedEffect(sleepTimerMinutes) {
        if (sleepTimerMinutes > 0) {
            delay(sleepTimerMinutes * 60 * 1000L)
            exoPlayer.playWhenReady = false
            sleepTimerMinutes = 0
            onBack()
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
            // The Player View
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        player = exoPlayer
                        layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        useController = true
                        keepScreenOn = true
                        setShowBuffering(PlayerView.SHOW_BUFFERING_ALWAYS)
                        this.resizeMode = resizeMode
                    }
                },
                update = { view ->
                    view.resizeMode = resizeMode
                    if (isAudioOnly) {
                        view.visibility = android.view.View.INVISIBLE
                    } else {
                        view.visibility = android.view.View.VISIBLE
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        translationX = offsetX,
                        translationY = offsetY
                    )
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            scale = (scale * zoom).coerceIn(1f, 5f)
                            if (scale > 1f) {
                                offsetX += pan.x * scale
                                offsetY += pan.y * scale
                            } else {
                                offsetX = 0f
                                offsetY = 0f
                            }
                        }
                    }
            )
            
            // Radio Mode Overlay
            if (isAudioOnly) {
                Box(modifier = Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack, // We will just use arrow back as an icon placeholder
                            contentDescription = "Radio Mode",
                            tint = Color.White,
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Radio Mode Active", color = Color.White, style = MaterialTheme.typography.headlineMedium)
                        Text(currentChannel?.name ?: "Unknown Channel", color = Color.LightGray, style = MaterialTheme.typography.titleMedium)
                    }
                }
            }

            // Glassmorphic Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .background(Color.Black.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                    .align(Alignment.TopStart),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }
                
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Quick Zap Prev
                    IconButton(onClick = { 
                        val idx = channelList.indexOf(currentChannel)
                        if (idx > 0) currentChannel = channelList[idx - 1]
                    }) {
                        Text("PREV", color = Color.White, style = MaterialTheme.typography.labelMedium)
                    }
                    // Quick Zap Next
                    IconButton(onClick = { 
                        val idx = channelList.indexOf(currentChannel)
                        if (idx < channelList.size - 1 && idx != -1) currentChannel = channelList[idx + 1]
                    }) {
                        Text("NEXT", color = Color.White, style = MaterialTheme.typography.labelMedium)
                    }
                    
                    IconButton(onClick = { isAudioOnly = !isAudioOnly }) {
                        Text(
                            text = if (isAudioOnly) "VIDEO" else "RADIO",
                            color = if (isAudioOnly) MaterialTheme.colorScheme.primary else Color.White,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                    IconButton(onClick = {
                        resizeMode = if (resizeMode == AspectRatioFrameLayout.RESIZE_MODE_FIT) {
                            AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                        } else {
                            AspectRatioFrameLayout.RESIZE_MODE_FIT
                        }
                    }) {
                        Text(
                            text = if (resizeMode == AspectRatioFrameLayout.RESIZE_MODE_FIT) "FIT" else "ZOOM",
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                    IconButton(onClick = { showTimerDialog = true }) {
                        Text(
                            text = "TIMER",
                            color = if (sleepTimerMinutes > 0) MaterialTheme.colorScheme.primary else Color.White,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                    IconButton(onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            context.findActivity()?.enterPictureInPictureMode(PictureInPictureParams.Builder().build())
                        }
                    }) {
                        Text(
                            text = "PiP",
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                    IconButton(onClick = { showDrawer = !showDrawer }) {
                        Text(
                            text = "CHANNELS",
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }

            // Glassmorphic Channels Drawer
            if (showDrawer) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(300.dp)
                        .align(Alignment.CenterEnd)
                        .background(Color.Black.copy(alpha = 0.8f))
                ) {
                    androidx.compose.foundation.lazy.LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        item {
                            Text("Quick Zap", color = Color.White, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(bottom = 16.dp))
                        }
                        items(channelList.size) { index ->
                            val channel = channelList[index]
                            Text(
                                text = channel.name,
                                color = if (channel.id == currentChannel?.id) MaterialTheme.colorScheme.primary else Color.White,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        currentChannel = channel
                                        showDrawer = false
                                    }
                                    .padding(vertical = 12.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showTimerDialog) {
        AlertDialog(
            onDismissRequest = { showTimerDialog = false },
            title = { Text("Sleep Timer") },
            text = {
                Column {
                    listOf(0, 15, 30, 45, 60, 90, 120).forEach { mins ->
                        Text(
                            text = if (mins == 0) "Off" else "$mins minutes",
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    sleepTimerMinutes = mins
                                    showTimerDialog = false
                                }
                                .padding(16.dp),
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTimerDialog = false }) {
                    Text("Close")
                }
            }
        )
    }

    if (requiresPin && !isUnlocked) {
        AlertDialog(
            onDismissRequest = { onBack() },
            title = { Text("Parental PIN Required") },
            text = {
                Column {
                    Text("This channel contains adult content. Please enter your PIN to unlock it.")
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = pinToUnlock,
                        onValueChange = { pinToUnlock = it },
                        singleLine = true,
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.NumberPassword)
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (pinToUnlock == parentalPin) {
                        isUnlocked = true
                        requiresPin = false
                        pinToUnlock = ""
                        // Trigger reload manually
                        currentChannel?.streamUrl?.let { url ->
                            exoPlayer.setMediaItem(MediaItem.fromUri(Uri.parse(url)))
                            exoPlayer.prepare()
                            exoPlayer.playWhenReady = true
                        }
                    } else {
                        pinToUnlock = ""
                    }
                }) {
                    Text("Unlock")
                }
            },
            dismissButton = {
                TextButton(onClick = { onBack() }) {
                    Text("Cancel")
                }
            }
        )
    }
}
