package com.noescape.nekodeck.ui.component.share

import android.graphics.Bitmap
import android.graphics.Canvas
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun ReplayVideoDialog(
    data: ReplayStatsData,
    onDismissRequest: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var isExporting by remember { mutableStateOf(false) }
    var exportJob by remember { mutableStateOf<Job?>(null) }
    var exportProgress by remember { mutableIntStateOf(0) }
    var lastFile by remember { mutableStateOf<File?>(null) }

    val renderer = remember(data) { ReplayVideoRenderer(data) }
    val previewBmp = remember { Bitmap.createBitmap(renderer.width, renderer.height, Bitmap.Config.ARGB_8888) }
    val previewCanvas = remember { Canvas(previewBmp) }
    var clockMs by remember { mutableLongStateOf(0L) }

    LaunchedEffect(isExporting) {
        if (isExporting) return@LaunchedEffect
        val startNs = withFrameNanos { it }
        while (isActive) {
            clockMs = ((withFrameNanos { it } - startNs) / 1_000_000L) % renderer.durationMs
        }
    }
    LaunchedEffect(clockMs) {
        renderer.render(previewCanvas, clockMs)
    }

    fun runExport(saveOnly: Boolean) {
        val existing = lastFile
        if (existing != null && existing.exists() && !saveOnly) {
            LyricsShareVideoExporter.shareVideoFile(context, existing, "NekoDeck Replay")
            return
        }
        isExporting = true
        exportProgress = 0
        exportJob =
            scope.launch {
                val out = ReplayVideoExporter.exportReplayVideo(context, data) { exportProgress = it }
                isExporting = false
                exportJob = null
                if (out == null) {
                    Toast.makeText(context, "Couldn't export replay video", Toast.LENGTH_SHORT).show()
                    return@launch
                }
                lastFile = out
                if (saveOnly) {
                    val ok = withContext(Dispatchers.IO) {
                        LyricsShareVideoExporter.saveVideoToGallery(context, out, "nekodeck_replay")
                    }
                    Toast.makeText(context, if (ok) "Saved to Movies/NekoDeck" else "Save failed", Toast.LENGTH_SHORT).show()
                } else {
                    LyricsShareVideoExporter.shareVideoFile(context, out, "NekoDeck Replay")
                }
            }
    }

    Dialog(
        onDismissRequest = { if (!isExporting) onDismissRequest() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = Color(0xFF0E0C10),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 24.dp)
                    .widthIn(max = 460.dp)
                    .border(0.8.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(28.dp)),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text("NekoDeck Replay", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.White)
                        Text("15s animated recap · 9:16 Story", fontSize = 12.sp, color = Color.White.copy(alpha = 0.56f))
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.10f),
                        modifier = Modifier.clickable(enabled = !isExporting) { onDismissRequest() },
                    ) {
                        Text("Close", fontSize = 12.sp, color = Color.White, modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp))
                    }
                }

                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color.Black),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        bitmap = previewBmp.asImageBitmap(),
                        contentDescription = "Replay video preview",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.height(340.dp).aspectRatio(9f / 16f),
                    )
                }

                if (isExporting) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Exporting replay… $exportProgress%", fontSize = 12.sp, color = Color.White.copy(alpha = 0.72f))
                        LinearProgressIndicator(
                            progress = { exportProgress / 100f },
                            modifier = Modifier.fillMaxWidth().clip(CircleShape),
                            color = Color.White,
                            trackColor = Color.White.copy(alpha = 0.14f),
                        )
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = {
                            if (isExporting) {
                                exportJob?.cancel()
                                exportJob = null
                                isExporting = false
                            } else {
                                runExport(saveOnly = true)
                            }
                        },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Text(if (isExporting) "Cancel" else "Save", fontWeight = FontWeight.SemiBold, color = Color.White)
                    }
                    Button(
                        onClick = { runExport(saveOnly = false) },
                        enabled = !isExporting,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF0A080A)),
                        modifier = Modifier.weight(1.4f).height(48.dp),
                    ) {
                        Text(if (isExporting) "Exporting…" else "Share Replay", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
