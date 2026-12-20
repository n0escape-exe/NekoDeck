package com.noescape.nekodeck.ui.screens

import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.noescape.nekodeck.LocalPlayerAwareWindowInsets
import com.noescape.nekodeck.LocalPlayerConnection
import com.noescape.nekodeck.R
import com.noescape.nekodeck.playback.queues.YouTubeQueue
import com.noescape.nekodeck.ui.component.nekodeckGlassRim
import com.noescape.nekodeck.ui.component.pressScale
import com.noescape.nekodeck.ui.screens.search.onlineSearchResultRoute

private data class RadioStation(
    val title: String,
    val subtitle: String,
    val query: String,
    val startColor: Color,
    val endColor: Color,
)

private val DefaultRadioStations =
    listOf(
        RadioStation("Energy", "Upbeat & punchy mixes", "high energy pop hip hop radio", Color(0xFF1DB954), Color(0xFF0A3D22)),
        RadioStation("Relax", "Soft acoustic & ambient", "chill relax acoustic mix", Color(0xFF2196F3), Color(0xFF0A2E4D)),
        RadioStation("Late Night", "Deep beats after midnight", "late night vibes rnb lo-fi", Color(0xFF7B4DFF), Color(0xFF1D1040)),
        RadioStation("Focus", "Instrumental & deep work", "deep focus instrumental study beats", Color(0xFF00ACC1), Color(0xFF073238)),
        RadioStation("Workout", "High BPM gym anthems", "workout gym hype music mix", Color(0xFFFF5722), Color(0xFF4A1809)),
        RadioStation("Indie", "Fresh alternative discoveries", "indie alternative fresh radio", Color(0xFFE91E63), Color(0xFF470B22)),
        RadioStation("Lo-Fi", "Warm beats to unwind", "lofi hip hop beats radio", Color(0xFF8D6E63), Color(0xFF2E221F)),
        RadioStation("Throwbacks", "Classic hits on repeat", "2000s 2010s throwback hits radio", Color(0xFFFFA000), Color(0xFF4A2E00)),
    )

@Composable
fun RadioScreen(navController: NavController) {
    val playerConnection = LocalPlayerConnection.current
    val currentMetadata by (playerConnection?.mediaMetadata?.collectAsStateWithLifecycle() ?: return)
    val context = LocalContext.current
    val view = LocalView.current
    val colors = MaterialTheme.colorScheme
    val bottomPadding = LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateBottomPadding()

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier =
            Modifier
                .fillMaxSize()
                .background(colors.surface)
                .windowInsetsPadding(LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = bottomPadding + 24.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(span = { GridItemSpan(2) }, key = "radio_header") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(bottom = 4.dp)) {
                Text(
                    text = stringResource(R.string.nav_radio),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.onSurface,
                )
                Text(
                    text = "Endless stations & mood mixes",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
            }
        }

        item(span = { GridItemSpan(2) }, key = "radio_live_hero") {
            val heroShape = RoundedCornerShape(26.dp)
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(132.dp)
                        .pressScale(0.96f)
                        .clip(heroShape)
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    colors.primary,
                                    colors.primary.copy(alpha = 0.72f),
                                    colors.secondary,
                                ),
                            ),
                        ).nekodeckGlassRim(shape = heroShape, width = 1.dp, intensity = 0.75f)
                        .clickable {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            val seed = currentMetadata
                            if (seed != null) {
                                playerConnection.playQueue(YouTubeQueue.radio(seed))
                            } else {
                                Toast.makeText(context, "Play a song first to launch your personal station", Toast.LENGTH_SHORT).show()
                            }
                        }.padding(20.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(
                        modifier = Modifier.weight(1f).padding(end = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "LIVE FOR YOU",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.1.sp),
                            fontWeight = FontWeight.Bold,
                            color = colors.onPrimary.copy(alpha = 0.85f),
                        )
                        Text(
                            text = currentMetadata?.let { "${it.title} Radio" } ?: "Personal Station",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.onPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = currentMetadata?.let { "Based on ${it.artists.joinToString { a -> a.name }}" } ?: "Tap after playing any track",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onPrimary.copy(alpha = 0.82f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Box(
                        modifier =
                            Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(colors.onPrimary.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.radio),
                            contentDescription = null,
                            tint = colors.onPrimary,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }
            }
        }

        items(DefaultRadioStations, key = { it.title }) { station ->
            val cardShape = RoundedCornerShape(22.dp)
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(114.dp)
                        .pressScale(0.95f)
                        .clip(cardShape)
                        .background(Brush.linearGradient(listOf(station.startColor, station.endColor)))
                        .nekodeckGlassRim(shape = cardShape, width = 0.8.dp, intensity = 0.55f)
                        .clickable {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            navController.navigate(onlineSearchResultRoute(station.query))
                        }.padding(16.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.radio),
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.90f),
                        modifier = Modifier.size(20.dp),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = station.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = station.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        item(span = { GridItemSpan(2) }, key = "radio_footer_spacer") {
            Spacer(Modifier.height(4.dp))
        }
    }
}
