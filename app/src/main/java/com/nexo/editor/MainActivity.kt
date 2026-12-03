package com.nexo.editor

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.util.Locale

private val Background = Color(0xFF070B14)
private val Panel = Color(0xFF111A2A)
private val PanelRaised = Color(0xFF18243A)
private val Cyan = Color(0xFF40D9FF)
private val Blue = Color(0xFF527BFF)
private val Violet = Color(0xFF9C70FF)
private val Pink = Color(0xFFFF71C8)
private val TextMain = Color(0xFFF4F7FF)
private val TextMuted = Color(0xFF91A1BA)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(7, 11, 20)
        window.navigationBarColor = android.graphics.Color.rgb(7, 11, 20)
        setContent { NexoEditorApp() }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun NexoEditorApp() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    var videoUri by remember { mutableStateOf<Uri?>(null) }
    var clipName by remember { mutableStateOf("No media selected") }
    var durationMs by remember { mutableLongStateOf(0L) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var trimStartMs by remember { mutableLongStateOf(0L) }
    var trimEndMs by remember { mutableLongStateOf(0L) }
    var status by remember { mutableStateOf("Import a video to begin editing") }
    var isExporting by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(false) }
    var selectedWorkspace by remember { mutableStateOf("Edit") }

    val player = remember(context) { ExoPlayer.Builder(context).build() }
    DisposableEffect(player) { onDispose { player.release() } }

    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
                // Some document providers grant temporary access only; playback can still work for this session.
            }
            videoUri = uri
            clipName = uri.lastPathSegment?.substringAfterLast('/')?.take(34) ?: "Imported video"
            durationMs = 0L
            positionMs = 0L
            trimStartMs = 0L
            trimEndMs = 0L
            status = "Media imported • Preparing preview"
        }
    }

    LaunchedEffect(videoUri) {
        val uri = videoUri
        if (uri != null) {
            player.setMediaItem(MediaItem.fromUri(uri))
            player.prepare()
            player.playWhenReady = false
            isPlaying = false
            status = "Preview ready • Set your in/out points"
        } else {
            player.clearMediaItems()
        }
    }

    LaunchedEffect(player, videoUri) {
        while (isActive) {
            isPlaying = player.isPlaying
            if (videoUri != null) {
                val currentDuration = player.duration
                if (currentDuration > 0L && currentDuration != androidx.media3.common.C.TIME_UNSET) {
                    if (durationMs != currentDuration) {
                        durationMs = currentDuration
                        trimEndMs = currentDuration
                    }
                    positionMs = player.currentPosition.coerceIn(0L, currentDuration)
                }
            }
            delay(180L)
        }
    }

    fun exportTo(destination: Uri) {
        val source = videoUri
        if (source == null || durationMs <= 0L) {
            status = "Import a playable video before exporting"
            return
        }
        val start = trimStartMs.coerceIn(0L, durationMs)
        val end = trimEndMs.coerceIn(start + 1L, durationMs)
        if (end - start < 250L) {
            status = "Select a clip at least 0.25 seconds long"
            return
        }

        val outputFile = File(context.cacheDir, "nexo_${System.currentTimeMillis()}.mp4")
        isExporting = true
        status = "Rendering trimmed video • Keep Nexo Editor open"
        player.pause()
        isPlaying = false

        val listener = object : Transformer.Listener {
            override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                scope.launch {
                    try {
                        withContext(Dispatchers.IO) {
                            context.contentResolver.openOutputStream(destination, "w")?.use { output ->
                                FileInputStream(outputFile).use { input -> input.copyTo(output) }
                            } ?: error("Could not open the selected save location")
                        }
                        outputFile.delete()
                        isExporting = false
                        status = "Export complete • Saved to your selected location"
                    } catch (error: Exception) {
                        outputFile.delete()
                        isExporting = false
                        status = "Could not save export: ${error.localizedMessage ?: "storage error"}"
                    }
                }
            }

            override fun onError(
                composition: Composition,
                exportResult: ExportResult,
                exportException: ExportException
            ) {
                scope.launch {
                    outputFile.delete()
                    isExporting = false
                    status = "Export failed: ${exportException.localizedMessage ?: "unsupported media format"}"
                }
            }
        }

        try {
            val clippedMedia = MediaItem.Builder()
                .setUri(source)
                .setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(start)
                        .setEndPositionMs(end)
                        .build()
                )
                .build()
            val editedItem = EditedMediaItem.Builder(clippedMedia).build()
            Transformer.Builder(context).addListener(listener).build()
                .start(editedItem, outputFile.absolutePath)
        } catch (error: Exception) {
            outputFile.delete()
            isExporting = false
            status = "Could not start export: ${error.localizedMessage ?: "initialization error"}"
        }
    }

    val exportPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("video/mp4")) { uri ->
        if (uri != null) exportTo(uri) else status = "Export cancelled"
    }

    MaterialTheme(colorScheme = darkColorScheme(
        primary = Cyan,
        secondary = Violet,
        background = Background,
        surface = Panel,
        onPrimary = Background,
        onBackground = TextMain,
        onSurface = TextMain
    )) {
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF101A30), Background, Color(0xFF090D18))))) {
            Column(
                Modifier.fillMaxSize().systemBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Header()
                ProjectHeader(clipName)
                PreviewPanel(
                    player = player,
                    hasVideo = videoUri != null,
                    isPlaying = isPlaying,
                    onImport = { videoPicker.launch(arrayOf("video/*")) },
                    onPlayPause = {
                        if (videoUri == null) {
                            videoPicker.launch(arrayOf("video/*"))
                        } else if (player.isPlaying) {
                            player.pause()
                            isPlaying = false
                        } else {
                            if (player.currentPosition >= (durationMs - 150L).coerceAtLeast(0L)) player.seekTo(0L)
                            player.play()
                            isPlaying = true
                        }
                    }
                )
                StatusLine(status, isExporting)
                if (videoUri != null && durationMs > 0L) {
                    PlaybackSeekBar(positionMs, durationMs) { newPosition ->
                        player.seekTo(newPosition)
                        positionMs = newPosition
                    }
                    TrimPanel(
                        durationMs = durationMs,
                        trimStartMs = trimStartMs,
                        trimEndMs = trimEndMs,
                        positionMs = positionMs,
                        onSetIn = {
                            trimStartMs = positionMs.coerceAtMost((trimEndMs - 250L).coerceAtLeast(0L))
                            status = "In point set to ${formatTime(trimStartMs)}"
                        },
                        onSetOut = {
                            trimEndMs = positionMs.coerceAtLeast((trimStartMs + 250L).coerceAtMost(durationMs))
                            trimEndMs = trimEndMs.coerceAtMost(durationMs)
                            status = "Out point set to ${formatTime(trimEndMs)}"
                        },
                        onStartChange = { value -> trimStartMs = value.toLong().coerceIn(0L, (trimEndMs - 250L).coerceAtLeast(0L)) },
                        onEndChange = { value -> trimEndMs = value.toLong().coerceIn((trimStartMs + 250L).coerceAtMost(durationMs), durationMs) }
                    )
                } else {
                    EmptyTimeline(onImport = { videoPicker.launch(arrayOf("video/*")) })
                }
                WorkspaceSelector(selectedWorkspace) { selectedWorkspace = it }
                WorkspaceInfo(selectedWorkspace)
                ExportPanel(
                    isExporting = isExporting,
                    enabled = videoUri != null && durationMs > 0L,
                    onExport = { exportPicker.launch("Nexo-Editor-Export.mp4") }
                )
                Text(
                    "NEXO EDITOR • BUILT FOR CREATORS",
                    color = TextMuted,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp,
                    modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 12.dp)
                )
            }
        }
    }
}

@Composable
private fun Header() {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text("NEXO", color = TextMain, fontSize = 27.sp, fontWeight = FontWeight.Black, letterSpacing = 4.sp)
            Text("EDITOR  /  CREATIVE STUDIO", color = Cyan, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.8.sp)
        }
        NexoOrb()
    }
}

@Composable
private fun NexoOrb() {
    val transition = rememberInfiniteTransition(label = "nexo-orb")
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(9000, easing = FastOutSlowInEasing)),
        label = "orb-rotation"
    )
    val pulse by transition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(1800), repeatMode = RepeatMode.Reverse),
        label = "orb-pulse"
    )
    Box(
        Modifier.size(58.dp).graphicsLayer { rotationZ = rotation; scaleX = pulse; scaleY = pulse }
            .shadow(16.dp, CircleShape)
            .background(Brush.sweepGradient(listOf(Cyan, Blue, Violet, Pink, Cyan)), CircleShape)
            .padding(2.dp)
            .background(Color(0xFF111B2E), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        androidx.compose.foundation.Canvas(Modifier.size(35.dp)) {
            drawCircle(Brush.linearGradient(listOf(Cyan, Violet)), radius = size.minDimension * 0.43f)
            drawCircle(Color(0xFF111B2E), radius = size.minDimension * 0.22f)
            drawCircle(Color.White.copy(alpha = 0.9f), radius = size.minDimension * 0.055f, center = androidx.compose.ui.geometry.Offset(size.width * 0.64f, size.height * 0.32f))
        }
    }
}

@Composable
private fun ProjectHeader(clipName: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Column {
            Text("Your project", color = TextMain, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            Text("${clipName.take(32)}", color = TextMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Surface(color = Color(0xFF17344A), shape = RoundedCornerShape(50), border = BorderStroke(1.dp, Cyan.copy(alpha = 0.45f))) {
            Text("FHD  •  30 FPS", color = Cyan, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp))
        }
    }
}

@Composable
private fun PreviewPanel(
    player: ExoPlayer,
    hasVideo: Boolean,
    isPlaying: Boolean,
    onImport: () -> Unit,
    onPlayPause: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(23.dp),
        border = BorderStroke(1.dp, Brush.linearGradient(listOf(Cyan.copy(alpha = 0.8f), Violet.copy(alpha = 0.65f), Pink.copy(alpha = 0.35f)))),
        colors = CardDefaults.cardColors(containerColor = Color.Black)
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).background(Color(0xFF080D18)), contentAlignment = Alignment.Center) {
            if (hasVideo) {
                AndroidView(
                    factory = { ctx -> PlayerView(ctx).apply { useController = false; resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT } },
                    update = { it.player = player },
                    modifier = Modifier.fillMaxSize()
                )
                Surface(
                    onClick = onPlayPause,
                    shape = CircleShape,
                    color = Color(0xBB111B2D),
                    border = BorderStroke(1.dp, Cyan.copy(alpha = 0.7f)),
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp)
                ) {
                    androidx.compose.material3.Icon(
                        if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = Cyan,
                        modifier = Modifier.padding(9.dp).size(25.dp)
                    )
                }
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    NexoOrb()
                    Text("YOUR CREATIVE CANVAS", color = TextMain, fontWeight = FontWeight.Bold, fontSize = 12.sp, letterSpacing = 1.4.sp)
                    Text("Import a clip and bring your idea to life", color = TextMuted, fontSize = 10.sp)
                    Button(onClick = onImport, colors = ButtonDefaults.buttonColors(containerColor = Cyan, contentColor = Background), shape = RoundedCornerShape(13.dp)) {
                        androidx.compose.material3.Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(5.dp))
                        Text("Import video", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusLine(status: String, busy: Boolean) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (busy) CircularProgressIndicator(Modifier.size(14.dp), color = Cyan, strokeWidth = 2.dp)
        else Box(Modifier.size(7.dp).background(Cyan, CircleShape))
        Text(status, color = TextMuted, fontSize = 10.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun PlaybackSeekBar(positionMs: Long, durationMs: Long, onSeek: (Long) -> Unit) {
    Column(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(15.dp)).padding(horizontal = 13.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("PLAYBACK", color = TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
            Text("${formatTime(positionMs)} / ${formatTime(durationMs)}", color = Cyan, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
        }
        Slider(
            value = positionMs.toFloat().coerceIn(0f, durationMs.toFloat().coerceAtLeast(1f)),
            onValueChange = { onSeek(it.toLong()) },
            valueRange = 0f..durationMs.toFloat().coerceAtLeast(1f),
            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Cyan, inactiveTrackColor = PanelRaised)
        )
    }
}

@Composable
private fun TrimPanel(
    durationMs: Long,
    trimStartMs: Long,
    trimEndMs: Long,
    positionMs: Long,
    onSetIn: () -> Unit,
    onSetOut: () -> Unit,
    onStartChange: (Float) -> Unit,
    onEndChange: (Float) -> Unit
) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, Color(0xFF263A59))) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("PRECISION TRIM", color = TextMain, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp)
                Text("${formatTime(trimEndMs - trimStartMs)} selected", color = Cyan, fontSize = 10.sp)
            }
            TrimRangeBar(trimStartMs, trimEndMs, durationMs)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("IN  ${formatTime(trimStartMs)}", color = Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text("OUT  ${formatTime(trimEndMs)}", color = Violet, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
            Text("Start point", color = TextMuted, fontSize = 9.sp)
            Slider(
                value = trimStartMs.toFloat().coerceIn(0f, durationMs.toFloat()),
                onValueChange = onStartChange,
                valueRange = 0f..(durationMs - 250L).coerceAtLeast(1L).toFloat(),
                colors = SliderDefaults.colors(thumbColor = Cyan, activeTrackColor = Cyan, inactiveTrackColor = PanelRaised)
            )
            Text("End point", color = TextMuted, fontSize = 9.sp)
            Slider(
                value = trimEndMs.toFloat().coerceIn(1f, durationMs.toFloat()),
                onValueChange = onEndChange,
                valueRange = 250f.coerceAtMost(durationMs.toFloat())..durationMs.toFloat().coerceAtLeast(251f),
                colors = SliderDefaults.colors(thumbColor = Violet, activeTrackColor = Violet, inactiveTrackColor = PanelRaised)
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onSetIn, modifier = Modifier.weight(1f), shape = RoundedCornerShape(11.dp), border = BorderStroke(1.dp, Cyan.copy(alpha = 0.6f))) {
                    Text("Set IN at ${formatTime(positionMs)}", color = Cyan, fontSize = 9.sp)
                }
                OutlinedButton(onClick = onSetOut, modifier = Modifier.weight(1f), shape = RoundedCornerShape(11.dp), border = BorderStroke(1.dp, Violet.copy(alpha = 0.6f))) {
                    Text("Set OUT", color = Violet, fontSize = 9.sp)
                }
            }
        }
    }
}

@Composable
private fun TrimRangeBar(startMs: Long, endMs: Long, durationMs: Long) {
    val total = durationMs.coerceAtLeast(1L).toFloat()
    val startFraction = (startMs / total).coerceIn(0f, 1f)
    val endFraction = (endMs / total).coerceIn(startFraction, 1f)
    Row(Modifier.fillMaxWidth().height(26.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF27344B))) {
        if (startFraction > 0f) Spacer(Modifier.weight(startFraction))
        Box(Modifier.weight((endFraction - startFraction).coerceAtLeast(0.02f)).fillMaxSize().background(Brush.horizontalGradient(listOf(Cyan, Blue, Violet))))
        if (endFraction < 1f) Spacer(Modifier.weight((1f - endFraction).coerceAtLeast(0.01f)))
    }
}

@Composable
private fun EmptyTimeline(onImport: () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, Color(0xFF263A59))) {
        Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("TIMELINE", color = TextMain, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                Text("00:00 / 00:00", color = TextMuted, fontSize = 10.sp)
            }
            TrackPlaceholder("VIDEO TRACK", Cyan)
            TrackPlaceholder("AUDIO TRACK", Violet)
            OutlinedButton(onClick = onImport, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, Cyan.copy(alpha = 0.6f))) {
                androidx.compose.material3.Icon(Icons.Default.VideoLibrary, contentDescription = null, tint = Cyan)
                Spacer(Modifier.width(7.dp))
                Text("Add media to timeline", color = TextMain)
            }
        }
    }
}

@Composable
private fun TrackPlaceholder(label: String, color: Color) {
    Row(Modifier.fillMaxWidth().height(34.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF202D43)).padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(6.dp).background(color, CircleShape))
        Spacer(Modifier.width(8.dp))
        Text(label, color = TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
    }
}

@Composable
private fun WorkspaceSelector(selected: String, onSelect: (String) -> Unit) {
    val options = listOf("Edit", "Audio", "Text", "Effects", "Canvas")
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("WORKSPACE", color = TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(options.size) { index ->
                val item = options[index]
                val active = selected == item
                Surface(
                    onClick = { onSelect(item) },
                    color = if (active) Color(0xFF17364B) else Panel,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, if (active) Cyan else Color(0xFF293750))
                ) {
                    Text(item, color = if (active) Cyan else TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 15.dp, vertical = 11.dp))
                }
            }
        }
    }
}

@Composable
private fun WorkspaceInfo(workspace: String) {
    val details = when (workspace) {
        "Audio" -> "Audio mixing, music layers and voice-over tools are planned for the next editing-engine milestone."
        "Text" -> "Titles, captions, animated typography and subtitle tracks are planned for the next milestone."
        "Effects" -> "Visual effects, LUT filters, transitions and keyframe controls are planned for the next milestone."
        "Canvas" -> "Aspect-ratio presets, crop controls and background canvas tools are planned for the next milestone."
        else -> "Import a video, scrub the preview, set precise in/out points and export a trimmed MP4."
    }
    Surface(color = Color(0xFF11182A), shape = RoundedCornerShape(13.dp), border = BorderStroke(1.dp, Color(0xFF273650))) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            androidx.compose.material3.Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Cyan, modifier = Modifier.size(18.dp))
            Text(details, color = TextMuted, fontSize = 10.sp, lineHeight = 15.sp)
        }
    }
}

@Composable
private fun ExportPanel(isExporting: Boolean, enabled: Boolean, onExport: () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = PanelRaised), shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, Violet.copy(alpha = 0.45f))) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("EXPORT VIDEO", color = TextMain, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                    Text("MP4 • Source resolution • Source frame rate", color = TextMuted, fontSize = 9.sp)
                }
                androidx.compose.material3.Icon(Icons.Default.FileDownload, contentDescription = null, tint = Cyan, modifier = Modifier.size(23.dp))
            }
            if (isExporting) {
                androidx.compose.material3.LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = Cyan, trackColor = Color(0xFF2B3650))
            }
            Button(
                onClick = onExport,
                enabled = enabled && !isExporting,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(13.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Cyan, contentColor = Background)
            ) {
                if (isExporting) CircularProgressIndicator(Modifier.size(17.dp), color = Background, strokeWidth = 2.dp)
                else androidx.compose.material3.Icon(Icons.Default.FileDownload, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (isExporting) "Rendering..." else "Export trimmed video", fontWeight = FontWeight.Bold)
            }
            Text("Export availability depends on the selected video's codec and your phone's hardware.", color = TextMuted, fontSize = 9.sp)
        }
    }
}

private fun formatTime(milliseconds: Long): String {
    val seconds = (milliseconds.coerceAtLeast(0L) / 1000L)
    val minutes = seconds / 60L
    val remainingSeconds = seconds % 60L
    val tenths = (milliseconds.coerceAtLeast(0L) % 1000L) / 100L
    return String.format(Locale.US, "%02d:%02d.%d", minutes, remainingSeconds, tenths)
}
