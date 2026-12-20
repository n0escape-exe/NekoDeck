/*
 * Neko Taste Home Card — Compact, interactive on-device learning summary & quick mix
 * displayed on HomeScreen, linking to the full NekoTasteScreen.
 */
package com.noescape.nekodeck.ui.component

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.noescape.nekodeck.LocalPlayerConnection
import com.noescape.nekodeck.R
import com.noescape.nekodeck.extensions.toMediaItem
import com.noescape.nekodeck.ml.LearnedRecommendation
import com.noescape.nekodeck.ml.TasteFlowMode
import com.noescape.nekodeck.playback.queues.ListQueue
import com.noescape.nekodeck.playback.queues.YouTubeQueue
import com.noescape.nekodeck.ui.theme.withTabularNumbers
import com.noescape.nekodeck.viewmodels.NekoTasteViewModel

private val TasteHomeCardShape = NekoDeckContinuousShape(28.dp)
private val TasteHomePillShape = NekoDeckContinuousShape(50)
private val TasteHomeThumbShape = NekoDeckContinuousShape(14.dp)

@Composable
fun NekoTasteHomeCard(
    onOpenTasteScreen: () -> Unit,
    onPlayRecommendation: (LearnedRecommendation, List<LearnedRecommendation>) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: NekoTasteViewModel = hiltViewModel(),
) {
    val snapshot by viewModel.snapshot.collectAsStateWithLifecycle()
    val playerConnection = LocalPlayerConnection.current
    val currentMedia = playerConnection?.mediaMetadata?.collectAsStateWithLifecycle()?.value
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val isDark = colors.surface.luminance() < 0.5f

    LaunchedEffect(currentMedia?.id) {
        if (currentMedia != null) {
            viewModel.retrain()
        }
    }

    if (!snapshot.isReady && !snapshot.isTraining) return

    val bannerBrush =
        Brush.linearGradient(
            colors =
                if (isDark) {
                    listOf(
                        colors.primaryContainer.copy(alpha = 0.34f),
                        colors.surfaceContainerHigh.copy(alpha = 0.88f),
                        colors.secondaryContainer.copy(alpha = 0.24f),
                    )
                } else {
                    listOf(
                        colors.primaryContainer.copy(alpha = 0.56f),
                        colors.surfaceContainerLowest.copy(alpha = 0.96f),
                        colors.secondaryContainer.copy(alpha = 0.36f),
                    )
                },
        )

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .clip(TasteHomeCardShape)
                .background(bannerBrush, TasteHomeCardShape)
                .nekodeckGlassRim(shape = TasteHomeCardShape, width = 0.9.dp, intensity = if (isDark) 0.72f else 0.90f)
                .padding(horizontal = 18.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f).clickable(onClick = onOpenTasteScreen),
            ) {
                Icon(
                    painter = painterResource(R.drawable.auto_awesome),
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(20.dp),
                )
                Column {
                    Text(
                        text = "TASTE",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.0.sp),
                        color = colors.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = snapshot.currentWindow.label,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Icon(
                painter = painterResource(R.drawable.arrow_forward),
                contentDescription = "Open Taste Profile",
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(18.dp).clickable(onClick = onOpenTasteScreen),
            )
        }

        if (playerConnection != null) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TasteFlowMode.entries.forEach { mode ->
                    Row(
                        modifier =
                            Modifier
                                .pressScale(0.94f)
                                .clip(TasteHomePillShape)
                                .background(colors.primaryContainer.copy(alpha = if (isDark) 0.76f else 0.84f))
                                .clickable {
                                    viewModel.launchSmartFlow(
                                        mode = mode,
                                        onEmpty = {
                                            val seed = currentMedia
                                            if (seed != null) {
                                                playerConnection.playQueue(YouTubeQueue.radio(seed))
                                            } else {
                                                Toast.makeText(
                                                    context,
                                                    "Play a song first to start NekoDeck Flow",
                                                    Toast.LENGTH_SHORT,
                                                ).show()
                                            }
                                        },
                                    ) { title, songs ->
                                        playerConnection.playQueue(
                                            ListQueue(
                                                title = title,
                                                items = songs.map { it.toMediaItem() },
                                                startIndex = 0,
                                            ),
                                        )
                                    }
                                }.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.play),
                            contentDescription = null,
                            tint = colors.onPrimaryContainer,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onPrimaryContainer,
                        )
                    }
                }
            }
        }

        val previewRecs = snapshot.recommendations.take(3)
        if (previewRecs.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                previewRecs.forEach { rec ->
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clickable { onPlayRecommendation(rec, snapshot.recommendations) }
                                .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier =
                                Modifier
                                    .size(38.dp)
                                    .clip(TasteHomeThumbShape)
                                    .background(colors.surfaceContainerHighest),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (rec.song.song.thumbnailUrl != null) {
                                AsyncImage(
                                    model = rec.song.song.thumbnailUrl,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                Icon(
                                    painter = painterResource(R.drawable.music_note),
                                    contentDescription = null,
                                    tint = colors.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = rec.song.song.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = rec.song.artists.joinToString { it.name }.ifBlank { rec.reasonTag },
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            text = "${rec.matchPercent}%",
                            style = MaterialTheme.typography.labelMedium.withTabularNumbers(),
                            color = colors.primary,
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                }
            }
        }
    }
}
