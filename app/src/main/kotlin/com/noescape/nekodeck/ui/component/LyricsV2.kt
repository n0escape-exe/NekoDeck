/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.noescape.nekodeck.ui.component

import android.os.SystemClock
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.media3.common.Player
import kotlinx.coroutines.isActive
import com.noescape.nekodeck.LocalAnimationsDisabled
import com.noescape.nekodeck.LocalPlayerConnection
import com.noescape.nekodeck.R
import com.noescape.nekodeck.constants.PlayerBackgroundStyle
import com.noescape.nekodeck.constants.PlayerBackgroundStyleKey
import com.noescape.nekodeck.lyrics.LyricsSourceFormat
import com.noescape.nekodeck.lyrics.LyricsSyncType
import com.noescape.nekodeck.lyrics.LyricsUtils.providedTranslationTextForEntry
import com.noescape.nekodeck.lyrics.PreparedLyricsLine
import com.noescape.nekodeck.lyrics.PreparedLyricsTrack
import com.noescape.nekodeck.lyrics.PreparedLyricsWord
import com.noescape.nekodeck.lyrics.toLyricsEntries
import com.noescape.nekodeck.ui.component.shimmer.ShimmerHost
import com.noescape.nekodeck.ui.component.shimmer.TextPlaceholder
import com.noescape.nekodeck.ui.theme.LocalVisualEffects
import com.noescape.nekodeck.ui.theme.NekoMotion
import com.noescape.nekodeck.ui.theme.VisualEffects
import com.noescape.nekodeck.ui.theme.rememberArchiveTuneLyricsFontFamily
import com.noescape.nekodeck.ui.utils.smoothFadingEdge
import com.noescape.nekodeck.utils.rememberEnumPreference
import com.noescape.nekodeck.viewmodels.LyricsRenderScreenState
import com.noescape.nekodeck.viewmodels.LyricsRenderViewModel
import kotlin.math.abs
import kotlin.math.sin

// ──────────────────────────────────────────────────────────────────────
// Constants
// ──────────────────────────────────────────────────────────────────────

/** Lead time offset for LRC-style line-synced lyrics (ms). */
private const val LRC_LEAD_MS = 300L

/** Lead time offset for word-synced lyrics (ms). */
private const val WORD_SYNC_LEAD_MS = 0L

private fun isRtlText(text: String): Boolean {
    for (ch in text) {
        when (Character.getDirectionality(ch)) {
            Character.DIRECTIONALITY_RIGHT_TO_LEFT,
            Character.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC,
            Character.DIRECTIONALITY_RIGHT_TO_LEFT_EMBEDDING,
            Character.DIRECTIONALITY_RIGHT_TO_LEFT_OVERRIDE,
            -> return true

            Character.DIRECTIONALITY_LEFT_TO_RIGHT,
            Character.DIRECTIONALITY_LEFT_TO_RIGHT_EMBEDDING,
            Character.DIRECTIONALITY_LEFT_TO_RIGHT_OVERRIDE,
            -> return false
        }
    }
    return false
}

// ──────────────────────────────────────────────────────────────────────
// Main Composable
// ──────────────────────────────────────────────────────────────────────

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun LyricsV2(
    lyricsState: LyricsRenderScreenState,
    sliderPositionProvider: () -> Long?,
    lyricsSyncOffset: Int,
    modifier: Modifier = Modifier,
    textColorOverride: Color? = null,
    lyricsLineBlurOverride: Boolean? = null,
    lyricsRenderViewModel: LyricsRenderViewModel = hiltViewModel(),
) {
    val playerConnection = LocalPlayerConnection.current ?: return
    val player = playerConnection.player
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val mediaMetadata by playerConnection.mediaMetadata.collectAsStateWithLifecycle()

    val preparedLyrics = (lyricsState as? LyricsRenderScreenState.Success)?.lyrics
    val preferences = preparedLyrics?.preferences
    val lyricsClick = preferences?.clickEnabled ?: true
    val lyricsScroll = preferences?.scrollEnabled ?: true
    val lyricsTextSize = preferences?.textSizeSp ?: 26f
    val lyricsLineSpacing = preferences?.lineSpacing ?: 1.3f
    val lyricsLineBlurPreference = preferences?.lineBlurEnabled ?: true
    val bounceFactor = preferences?.v2BounceFactor ?: 1f
    val glowFactor = preferences?.v2GlowFactor ?: 1f
    val fillTransitionWidth = preferences?.v2FillTransitionWidthDp ?: 8f
    val lrcBounceEnabled = preferences?.v2LrcBounceEnabled ?: true
    val motionDisabled = LocalAnimationsDisabled.current
    val lyricsFontFamily = rememberArchiveTuneLyricsFontFamily()
    val playerBackground by rememberEnumPreference(PlayerBackgroundStyleKey, PlayerBackgroundStyle.DEFAULT)

    // ── Text colour derived from background style ──
    val textColor =
        textColorOverride ?: if (playerBackground == PlayerBackgroundStyle.DEFAULT) {
            MaterialTheme.colorScheme.onBackground
        } else {
            Color.White
        }
    val refractiveEffects = LocalVisualEffects.current == VisualEffects.Refractive
    val lyricsLineBlur = (lyricsLineBlurOverride ?: lyricsLineBlurPreference) && refractiveEffects && !motionDisabled

    val inactiveAlpha = 0.35f

    // ── Selection mode state ──
    var isSelectionModeActive by rememberSaveable { mutableStateOf(false) }
    val selectedIndices = remember { mutableStateListOf<Int>() }
    var showMaxSelectionToast by remember { mutableStateOf(false) }
    val maxSelectionLimit = Int.MAX_VALUE
    var showShareDialog by remember { mutableStateOf(false) }
    var shareDialogData by remember { mutableStateOf<Triple<String, String, String>?>(null) }
    var showShareImageDialog by remember { mutableStateOf(false) }
    var showShareVideoDialog by remember { mutableStateOf(false) }
    var shareVideoLines by remember {
        mutableStateOf<List<com.noescape.nekodeck.ui.component.share.ShareVideoLine>>(emptyList())
    }

    val showTranslations = preparedLyrics?.hasTranslations == true && preferences?.showTranslations == true
    val isSynced = preparedLyrics?.syncType != null && preparedLyrics.syncType != LyricsSyncType.PLAIN
    val isWordSyncedFormat = preparedLyrics?.syncType == LyricsSyncType.WORD

    val entriesWithWords = remember(preparedLyrics) { preparedLyrics?.toLyricsEntries().orEmpty() }

    // ── Playback position tracking ──
    val leadMs =
        when {
            preparedLyrics?.sourceFormat == LyricsSourceFormat.TTML -> WORD_SYNC_LEAD_MS
            isWordSyncedFormat -> WORD_SYNC_LEAD_MS
            else -> LRC_LEAD_MS
        }
    val latestSliderPositionProvider = rememberUpdatedState(sliderPositionProvider)
    val playbackPositionMs = lyricsRenderViewModel.playbackPositionMs.collectAsStateWithLifecycle()
    val playbackPositionProvider: () -> Long =
        remember(playbackPositionMs, lyricsSyncOffset) {
            { playbackPositionMs.value + lyricsSyncOffset.toLong() }
        }
    val currentPositionProvider: () -> Long =
        remember(playbackPositionProvider, leadMs) {
            { playbackPositionProvider() + leadMs }
        }
    val currentLineIndex by remember(entriesWithWords, isSynced, currentPositionProvider) {
        derivedStateOf {
            if (isSynced) activeLyricsIndex(entriesWithWords, currentPositionProvider()) { it.time } else -1
        }
    }

    DisposableEffect(player, lyricsRenderViewModel) {
        val listener =
            object : Player.Listener {
                override fun onEvents(player: Player, events: Player.Events) {
                    if (
                        events.contains(Player.EVENT_POSITION_DISCONTINUITY) ||
                        events.contains(Player.EVENT_MEDIA_ITEM_TRANSITION) ||
                        events.contains(Player.EVENT_IS_PLAYING_CHANGED) ||
                        events.contains(Player.EVENT_PLAYBACK_PARAMETERS_CHANGED)
                    ) {
                        lyricsRenderViewModel.onPlaybackPositionChanged(
                            latestSliderPositionProvider.value() ?: player.currentPosition,
                        )
                    }
                }
            }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }

    LaunchedEffect(player, lifecycleOwner, lyricsRenderViewModel, isSynced) {
        if (!isSynced) return@LaunchedEffect
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            lyricsRenderViewModel.onPlaybackPositionChanged(
                latestSliderPositionProvider.value() ?: player.currentPosition,
            )
            while (isActive) {
                withFrameNanos {
                    val sliderPosition = latestSliderPositionProvider.value()
                    lyricsRenderViewModel.onPlaybackFrame(
                        positionMs = sliderPosition ?: player.currentPosition,
                        sampleTimeNanos = SystemClock.elapsedRealtimeNanos(),
                        playbackSpeed = player.playbackParameters.speed,
                        isAdvancing = player.isPlaying && sliderPosition == null,
                        durationMs = player.duration,
                    )
                }
            }
        }
    }

    val songId = mediaMetadata?.id
    val listState = key(songId) { rememberLazyListState() }
    val follow =
        rememberLyricsFollow(
            listState = listState,
            sessionKey = entriesWithWords,
            activeIndex = if (entriesWithWords.isEmpty()) -1 else currentLineIndex.coerceAtLeast(0),
            autoFollow = isSynced && lyricsScroll && !isSelectionModeActive,
            reduceMotion = motionDisabled,
        )
    val isManualScrolling = follow.browsing || !lyricsScroll || isSelectionModeActive

    LaunchedEffect(songId) {
        isSelectionModeActive = false
        selectedIndices.clear()
    }

    BackHandler(enabled = isSelectionModeActive) {
        isSelectionModeActive = false
        selectedIndices.clear()
    }

    LaunchedEffect(showMaxSelectionToast) {
        if (showMaxSelectionToast) {
            Toast
                .makeText(
                    context,
                    context.getString(R.string.max_selection_limit, maxSelectionLimit),
                    Toast.LENGTH_SHORT,
                ).show()
            showMaxSelectionToast = false
        }
    }

    // ── Keep screen alive ──
    val activity = context as? android.app.Activity
    DisposableEffect(Unit) {
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // ── Render ──
    BoxWithConstraints(
        contentAlignment = Alignment.TopCenter,
        modifier =
            modifier
                .fillMaxSize()
                .padding(bottom = 12.dp),
    ) {
        if (lyricsState is LyricsRenderScreenState.Loading) {
            if (motionDisabled) {
                Text(stringResource(R.string.loading), color = textColor, modifier = Modifier.align(Alignment.Center))
            } else {
                ShimmerHost {
                    repeat(6) {
                        TextPlaceholder()
                    }
                }
            }
            return@BoxWithConstraints
        }

        if (lyricsState !is LyricsRenderScreenState.Success) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.lyrics_not_found),
                    style = MaterialTheme.typography.bodyLarge,
                    color = textColor.copy(alpha = 0.6f),
                    textAlign = TextAlign.Center,
                )
            }
            return@BoxWithConstraints
        }

        if (entriesWithWords.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.lyrics_not_found),
                    style = MaterialTheme.typography.bodyLarge,
                    color = textColor.copy(alpha = 0.6f),
                    textAlign = TextAlign.Center,
                )
            }
            return@BoxWithConstraints
        }

        LazyColumn(
            state = listState,
            modifier =
                Modifier
                    .fillMaxSize()
                    .nestedScroll(follow)
                    .then(
                        if (refractiveEffects && !motionDisabled) Modifier.smoothFadingEdge(vertical = 56.dp) else Modifier,
                    ),
            contentPadding = if (isSynced && lyricsScroll) PaddingValues(vertical = maxHeight / 2) else PaddingValues(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            itemsIndexed(
                items = entriesWithWords,
                key = { index, entry -> "${index}_${entry.time}" },
                contentType = { _, entry ->
                    when {
                        entry.isInstrumental -> "instrumental"
                        entry.words != null && isSynced -> "wordSynced"
                        else -> "lineSynced"
                    }
                },
            ) { index, item ->
                // ── Instrumental break icon ──
                if (item.isInstrumental && isSynced) {
                    val startTimeMs = item.time
                    val endTimeMs = item.time + item.durationMs
                    val isActive by remember(playbackPositionProvider, startTimeMs, endTimeMs) {
                        derivedStateOf { playbackPositionProvider() in startTimeMs until endTimeMs }
                    }
                    val instrAlpha by animateFloatAsState(
                        targetValue = lyricLineAlpha(index, currentLineIndex, isSynced, isManualScrolling),
                        animationSpec = if (motionDisabled) snap() else NekoMotion.settleSpring(),
                        label = "v2InstrumentalAlpha",
                    )
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = 12.dp,
                                    end = 12.dp,
                                    top = (lyricsLineSpacing * 8).dp,
                                    bottom = (lyricsLineSpacing * 8).dp,
                                ).graphicsLayer {
                                    alpha = if (isActive) 1f else instrAlpha
                                }.then(
                                    if (lyricsClick && item.time >= 0L) {
                                        Modifier.clickable {
                                            player.seekTo((item.time - lyricsSyncOffset.toLong()).coerceAtLeast(0L))
                                            follow.resume()
                                        }
                                    } else {
                                        Modifier
                                    },
                                ),
                    ) {
                        InstrumentalBreakItem(
                            durationMs = item.durationMs,
                            currentPositionProvider = playbackPositionProvider,
                            startTimeMs = startTimeMs,
                            textColor = textColor,
                            inactiveAlpha = inactiveAlpha,
                        )
                    }
                    return@itemsIndexed
                }

                // ── Agent-based positioning ──
                // v1 or null -> Start, v2 -> End, others -> Center
                val textAlign =
                    when (item.agent?.lowercase()) {
                        "v1", null -> TextAlign.Start
                        "v2" -> TextAlign.End
                        else -> TextAlign.Center
                    }
                val horizontalAlignment =
                    when (item.agent?.lowercase()) {
                        "v1", null -> Alignment.Start
                        "v2" -> Alignment.End
                        else -> Alignment.CenterHorizontally
                    }

                val isActive = isSynced && index == currentLineIndex
                val isSelected = selectedIndices.contains(index)

                val blurInactiveLine =
                    lyricsLineBlur && isSynced && !isManualScrolling && abs(index - currentLineIndex) == 2
                val lineBounce = if (item.words == null && lrcBounceEnabled && refractiveEffects) bounceFactor else 0f
                val focus = animateFloatAsState(
                    targetValue = if (motionDisabled || !isSynced || isActive || isManualScrolling) 1f else 0f,
                    animationSpec =
                        when {
                            motionDisabled -> snap()
                            lineBounce > 0f && isActive -> NekoMotion.buttonSpring()
                            else -> NekoMotion.settleSpring()
                        },
                    label = "lyricLineFocus",
                )
                val animatedLineAlpha by animateFloatAsState(
                    targetValue = lyricLineAlpha(index, currentLineIndex, isSynced, isManualScrolling),
                    animationSpec = if (motionDisabled) snap() else NekoMotion.settleSpring(),
                    label = "v2LineAlpha",
                )
                val lineTransformOrigin =
                    remember(item.agent) {
                        when (item.agent?.lowercase()) {
                            "v2" -> {
                                androidx.compose.ui.graphics
                                    .TransformOrigin(1f, 0.5f)
                            }

                            "v1", null -> {
                                androidx.compose.ui.graphics
                                    .TransformOrigin(0f, 0.5f)
                            }

                            else -> {
                                androidx.compose.ui.graphics
                                    .TransformOrigin(0.5f, 0.5f)
                            }
                        }
                    }

                // Background vocal detection
                val isAllBackground = item.words?.all { it.isBackground || it.text.isBlank() } == true
                val baseLayoutDirection = LocalLayoutDirection.current
                val lineIsRtl = remember(item.isRtl, item.text) { item.isRtl ?: isRtlText(item.text) }
                val lineLayoutDirection =
                    if (item.isRtl != null || lineIsRtl) {
                        if (lineIsRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
                    } else {
                        baseLayoutDirection
                    }

                CompositionLocalProvider(LocalLayoutDirection provides lineLayoutDirection) {
                    Column(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .background(
                                    color =
                                        if (isSelected && isSelectionModeActive) {
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                                        } else {
                                            Color.Transparent
                                        },
                                    shape = RoundedCornerShape(8.dp),
                                ).padding(
                                    start = if (isAllBackground) 24.dp else 12.dp,
                                    end = 12.dp,
                                    top = (lyricsLineSpacing * 8).dp,
                                    bottom = (lyricsLineSpacing * 8).dp,
                                ).then(
                                    if (blurInactiveLine) {
                                        Modifier.blur(1.5.dp, BlurredEdgeTreatment.Unbounded)
                                    } else {
                                        Modifier
                                    },
                                ).graphicsLayer {
                                    val emphasis = focus.value
                                    scaleX = 0.96f + 0.04f * emphasis
                                    scaleY = scaleX
                                    if (isSynced && !isManualScrolling && !motionDisabled) {
                                        translationY = -(2f + lineBounce).dp.toPx() * emphasis
                                    }
                                    alpha = animatedLineAlpha.coerceIn(0f, 1f)
                                    if (!isActive) compositingStrategy = CompositingStrategy.ModulateAlpha
                                    transformOrigin = lineTransformOrigin
                                }.combinedClickable(
                                    enabled = true,
                                    onClick = {
                                        if (isSelectionModeActive) {
                                            if (isSelected) {
                                                selectedIndices.remove(index)
                                                if (selectedIndices.isEmpty()) {
                                                    isSelectionModeActive = false
                                                }
                                            } else {
                                                if (selectedIndices.size < maxSelectionLimit) {
                                                    selectedIndices.add(index)
                                                } else {
                                                    showMaxSelectionToast = true
                                                }
                                            }
                                        } else if (lyricsClick && isSynced && item.time >= 0L) {
                                            player.seekTo((item.time - lyricsSyncOffset.toLong()).coerceAtLeast(0L))
                                            follow.resume()
                                        }
                                    },
                                    onLongClick = {
                                        if (!isSelectionModeActive) {
                                            isSelectionModeActive = true
                                            selectedIndices.add(index)
                                        } else if (!isSelected && selectedIndices.size < maxSelectionLimit) {
                                            selectedIndices.add(index)
                                        } else if (!isSelected) {
                                            showMaxSelectionToast = true
                                        }
                                    },
                                ),
                        horizontalAlignment = horizontalAlignment,
                    ) {
                        val romanizedText = item.providerRomanizedText
                        val translationText =
                            remember(showTranslations, item.providerTranslationText, item.text) {
                                if (showTranslations) providedTranslationTextForEntry(item) else null
                            }
                        val supplementaryBaseTextStyle = MaterialTheme.typography.bodyMedium
                        val supplementaryTextStyle =
                            remember(supplementaryBaseTextStyle, lyricsTextSize, lyricsFontFamily, isAllBackground) {
                                supplementaryBaseTextStyle.copy(
                                    fontSize = (lyricsTextSize * 0.55f).sp,
                                    lineHeight = (lyricsTextSize * 0.75f).sp,
                                    fontWeight = FontWeight.Normal,
                                    fontStyle = if (isAllBackground) FontStyle.Italic else FontStyle.Normal,
                                    fontFamily = lyricsFontFamily ?: supplementaryBaseTextStyle.fontFamily,
                                )
                            }

                        if (romanizedText != null) {
                            Text(
                                text = romanizedText,
                                style = supplementaryTextStyle,
                                color = textColor.copy(alpha = if (isActive) 0.76f else 0.42f),
                                textAlign = textAlign,
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = (lyricsTextSize * 0.18f).dp),
                            )
                        }

                        if (item.words != null && isSynced && preparedLyrics != null) {
                            TimedLyricsLine(
                                line = preparedLyrics.lines[index],
                                isActive = isActive,
                                currentPositionProvider = currentPositionProvider,
                                textColor = textColor,
                                baseFontSize = lyricsTextSize,
                                textAlign = textAlign,
                                lyricsFontFamily = lyricsFontFamily,
                                isRtl = lineIsRtl,
                                bounceFactor = bounceFactor,
                                glowFactor = glowFactor,
                                fillTransitionWidth = fillTransitionWidth,
                                lineSpacing = lyricsLineSpacing,
                            )
                        } else {
                            Text(
                                text = item.text,
                                style =
                                    MaterialTheme.typography.headlineMedium.copy(
                                        fontSize = if (isAllBackground) (lyricsTextSize * 0.82f).sp else lyricsTextSize.sp,
                                        fontWeight = if (isSynced) FontWeight.Bold else FontWeight.SemiBold,
                                        fontStyle = if (isAllBackground) FontStyle.Italic else FontStyle.Normal,
                                        lineHeight = (lyricsTextSize * lyricsLineSpacing).sp,
                                        fontFamily = lyricsFontFamily ?: MaterialTheme.typography.headlineMedium.fontFamily,
                                    ),
                                color = textColor,
                                textAlign = textAlign,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        if (translationText != null) {
                            Text(
                                text = translationText,
                                style = supplementaryTextStyle,
                                color = textColor.copy(alpha = if (isActive) 0.76f else 0.42f),
                                textAlign = textAlign,
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(top = (lyricsTextSize * 0.3f).dp),
                            )
                        }
                    }
                }
            }

            // Bottom spacer for overscroll
            item {
                Spacer(modifier = Modifier.height(300.dp))
            }
        }

        // ── Resume auto-scroll button ──
        if (follow.browsing && isSynced && lyricsScroll && !isSelectionModeActive) {
            androidx.compose.material3.FilledTonalButton(
                onClick = follow::resume,
                modifier =
                    Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 16.dp),
                shapes = ButtonDefaults.shapes(),
            ) {
                Text(
                    text = "Resume",
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
        if (isSelectionModeActive) {
            mediaMetadata?.let { metadata ->
                Box(
                    modifier =
                        Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier =
                                Modifier
                                    .size(48.dp)
                                    .background(
                                        color = Color.Black.copy(alpha = 0.3f),
                                        shape = CircleShape,
                                    ).clickable {
                                        isSelectionModeActive = false
                                        selectedIndices.clear()
                                    },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.close),
                                contentDescription = stringResource(R.string.cancel),
                                tint = Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                        }

                        Box(
                            modifier =
                                Modifier
                                    .height(48.dp)
                                    .background(
                                        color = Color.White.copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(24.dp),
                                    ).clickable {
                                        selectedIndices.clear()
                                        entriesWithWords.indices.forEach { idx ->
                                            if (entriesWithWords[idx].text.isNotBlank()) {
                                                selectedIndices.add(idx)
                                            }
                                        }
                                    }.padding(horizontal = 18.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "All",
                                color = Color.White,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }

                        Row(
                            modifier =
                                Modifier
                                    .background(
                                        color =
                                            if (selectedIndices.isNotEmpty()) {
                                                Color.White.copy(alpha = 0.9f)
                                            } else {
                                                Color.White.copy(alpha = 0.5f)
                                            },
                                        shape = RoundedCornerShape(24.dp),
                                    ).clickable(enabled = selectedIndices.isNotEmpty()) {
                                        if (selectedIndices.isNotEmpty()) {
                                            val sortedIndices = selectedIndices.sorted()
                                            val selectedLyricsText =
                                                sortedIndices
                                                    .mapNotNull { entriesWithWords.getOrNull(it)?.text }
                                                    .joinToString("\n")

                                            if (selectedLyricsText.isNotBlank()) {
                                                shareVideoLines =
                                                    sortedIndices.mapNotNull { idx ->
                                                        val entry = entriesWithWords.getOrNull(idx) ?: return@mapNotNull null
                                                        val nextTime = entriesWithWords.getOrNull(idx + 1)?.time
                                                        val start = entry.time.takeIf { it >= 0L && isSynced }
                                                        val end = nextTime?.takeIf { start != null && it > start }
                                                        com.noescape.nekodeck.ui.component.share.ShareVideoLine(
                                                            text = entry.text,
                                                            startMs = start,
                                                            endMs = end,
                                                        )
                                                    }
                                                shareDialogData =
                                                    Triple(
                                                        selectedLyricsText,
                                                        metadata.title ?: "",
                                                        metadata.artists.joinToString { it.name },
                                                    )
                                                showShareDialog = true
                                            }
                                            isSelectionModeActive = false
                                            selectedIndices.clear()
                                        }
                                    }.padding(horizontal = 24.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.share),
                                contentDescription = stringResource(R.string.share_selected),
                                tint = Color.Black,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = stringResource(R.string.share),
                                color = Color.Black,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showShareDialog && shareDialogData != null) {
        val (lyricsText, songTitle, artists) = shareDialogData!!
        BasicAlertDialog(onDismissRequest = { showShareDialog = false }) {
            Card(
                shape = RoundedCornerShape(28.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                colors =
                    CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ),
                modifier =
                    Modifier
                        .padding(16.dp)
                        .fillMaxWidth(0.85f),
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = stringResource(R.string.share_lyrics),
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    shareLyricsAsText(
                                        context = context,
                                        payload = LyricsSharePayload(lyricsText, songTitle, artists),
                                        songId = mediaMetadata?.id,
                                    )
                                    showShareDialog = false
                                }.padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.share),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = stringResource(R.string.share_as_text),
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }

                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    shareDialogData = Triple(lyricsText, songTitle, artists)
                                    showShareImageDialog = true
                                    showShareDialog = false
                                }.padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.share),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = stringResource(R.string.share_as_image),
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }

                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    shareDialogData = Triple(lyricsText, songTitle, artists)
                                    showShareVideoDialog = true
                                    showShareDialog = false
                                }.padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.share),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Share as video (music + lyrics)",
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }

                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp, bottom = 4.dp),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        Text(
                            text = stringResource(R.string.cancel),
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Medium,
                            modifier =
                                Modifier
                                    .clickable { showShareDialog = false }
                                    .padding(vertical = 8.dp, horizontal = 12.dp),
                        )
                    }
                }
            }
        }
    }

    if (showShareImageDialog && shareDialogData != null) {
        val (lyricsText, songTitle, artists) = shareDialogData!!
        LyricsShareImageDialog(
            mediaMetadata = mediaMetadata,
            payload = LyricsSharePayload(lyricsText, songTitle, artists),
            onDismissRequest = { showShareImageDialog = false },
        )
    }

    if (showShareVideoDialog && shareDialogData != null) {
        val (_, songTitle, artists) = shareDialogData!!
        com.noescape.nekodeck.ui.component.share.LyricsShareVideoDialog(
            mediaMetadata = mediaMetadata,
            songTitle = songTitle,
            artists = artists,
            lines = shareVideoLines,
            onDismissRequest = { showShareVideoDialog = false },
        )
    }
}

// ──────────────────────────────────────────────────────────────────────
// Line-level composable: renders words with fluid fill animation
// ──────────────────────────────────────────────────────────────────────

@Composable
internal fun TimedLyricsLine(
    line: PreparedLyricsLine,
    isActive: Boolean,
    currentPositionProvider: () -> Long,
    textColor: Color,
    baseFontSize: Float,
    textAlign: TextAlign,
    lyricsFontFamily: FontFamily?,
    isRtl: Boolean,
    bounceFactor: Float,
    glowFactor: Float,
    fillTransitionWidth: Float,
    lineSpacing: Float,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        val baseStyle = MaterialTheme.typography.headlineMedium
        val style =
            baseStyle.copy(
                fontSize = baseFontSize.sp,
                lineHeight = (baseFontSize * lineSpacing).sp,
                fontWeight = FontWeight.Bold,
                fontFamily = lyricsFontFamily ?: baseStyle.fontFamily,
                textAlign = textAlign,
            )
        if (line.main.text.isNotBlank() || line.main.words.isNotEmpty()) {
            TimedLyricsTrack(
                track = line.main,
                style = style,
                color = textColor,
                isActive = isActive,
                isRtl = isRtl,
                currentPositionProvider = currentPositionProvider,
                bounceFactor = bounceFactor,
                glowFactor = glowFactor,
                fillTransitionWidth = fillTransitionWidth,
            )
        }
        line.backgrounds.forEach { track ->
            Spacer(Modifier.height(4.dp))
            TimedLyricsTrack(
                track = track,
                style = style.copy(
                    fontSize = (baseFontSize * 0.68f).sp,
                    lineHeight = (baseFontSize * lineSpacing * 0.68f).sp,
                    fontStyle = FontStyle.Italic,
                ),
                color = textColor.copy(alpha = 0.78f),
                isActive = isActive,
                isRtl = isRtl,
                currentPositionProvider = currentPositionProvider,
                bounceFactor = bounceFactor,
                glowFactor = glowFactor,
                fillTransitionWidth = fillTransitionWidth,
            )
        }
    }
}

private data class LyricRun(val text: String, val timing: PreparedLyricsWord? = null)

private fun PreparedLyricsTrack.toLyricRuns(): List<LyricRun> {
    if (words.isEmpty()) return emptyList()
    val tokens = words.map { it.text.trim() }
    val latestStarts = IntArray(words.size) { -1 }
    var end = text.length
    for (index in words.indices.reversed()) {
        val word = words[index]
        val token = tokens[index]
        if (token.isEmpty() || word.endMs <= word.startMs) continue
        val start = text.lastIndexOf(token, end - token.length)
        if (start >= 0) {
            latestStarts[index] = start
            end = start
        }
    }
    val runs = mutableListOf<LyricRun>()
    fun addUntimed(text: String) {
        text.split('\n').forEachIndexed { index, fragment ->
            if (index > 0) runs.add(LyricRun("\n"))
            fragment.toLyricsWrappingUnits().forEach { runs.add(LyricRun(it)) }
        }
    }
    var searchStart = 0
    var renderedEnd = 0
    for (wordIndex in words.indices) {
        if (latestStarts[wordIndex] < 0) continue
        val token = tokens[wordIndex]
        val start = text.indexOf(token, searchStart)
        if (start < 0) continue
        searchStart = start + token.length
        // Untimed TTML fragments can contain the same word. Only paint a uniquely matched span.
        if (start != latestStarts[wordIndex]) continue
        if (start > renderedEnd) {
            addUntimed(text.substring(renderedEnd, start))
        }
        runs.add(LyricRun(token, words[wordIndex]))
        renderedEnd = searchStart
    }
    if (renderedEnd == 0) return emptyList()
    if (renderedEnd < text.length) {
        addUntimed(text.substring(renderedEnd))
    }
    return runs
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TimedLyricsTrack(
    track: PreparedLyricsTrack,
    style: TextStyle,
    color: Color,
    isActive: Boolean,
    isRtl: Boolean,
    currentPositionProvider: () -> Long,
    bounceFactor: Float,
    glowFactor: Float,
    fillTransitionWidth: Float,
) {
    val runs = remember(track) { track.toLyricRuns() }
    if (runs.isEmpty()) {
        Text(track.text, modifier = Modifier.fillMaxWidth(), color = color, style = style)
        return
    }
    val reduceMotion = LocalAnimationsDisabled.current
    val enhancedEffects = !reduceMotion && LocalVisualEffects.current == VisualEffects.Refractive
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement =
            when (style.textAlign) {
                TextAlign.Center -> Arrangement.Center
                TextAlign.End -> Arrangement.End
                else -> Arrangement.Start
            },
    ) {
        runs.forEach { run ->
            if (run.text == "\n") {
                Spacer(Modifier.fillMaxWidth())
            } else if (!isActive || run.timing == null) {
                Text(run.text, color = color, style = style)
            } else {
                TimedLyricWord(
                    text = run.text,
                    timing = run.timing,
                    style = style,
                    color = color,
                    positionProvider = currentPositionProvider,
                    reduceMotion = reduceMotion,
                    bounceFactor = if (enhancedEffects) bounceFactor else 0f,
                    glowFactor = if (enhancedEffects) glowFactor else 0f,
                    edgeWidthDp = if (enhancedEffects) fillTransitionWidth else 0f,
                    isRtl = isRtl,
                )
            }
        }
    }
}

@Composable
private fun TimedLyricWord(
    text: String,
    timing: PreparedLyricsWord,
    style: TextStyle,
    color: Color,
    positionProvider: () -> Long,
    reduceMotion: Boolean,
    bounceFactor: Float,
    glowFactor: Float,
    edgeWidthDp: Float,
    isRtl: Boolean,
) {
    val phase by remember(timing, positionProvider, reduceMotion) {
        derivedStateOf {
            val position = positionProvider()
            when {
                position < timing.startMs -> 0
                reduceMotion || position >= timing.endMs -> 2
                else -> 1
            }
        }
    }
    val isFilling = phase == 1
    fun progress(): Float =
        ((positionProvider() - timing.startMs).toFloat() / (timing.endMs - timing.startMs)).coerceIn(0f, 1f)

    Box(
        modifier =
            if (isFilling && bounceFactor > 0f) {
                Modifier.graphicsLayer {
                    val emphasis = sin(progress() * Math.PI).toFloat()
                    scaleX = 1f + 0.015f * bounceFactor * emphasis
                    scaleY = scaleX
                    translationY = -3.dp.toPx() * bounceFactor * emphasis
                }
            } else {
                Modifier
            },
    ) {
        Text(text, color = if (phase == 2) color else color.copy(alpha = color.alpha * 0.45f), style = style)
        if (isFilling) {
            Text(
                text = text,
                color = color,
                style =
                    if (glowFactor > 0f) {
                        style.copy(
                            shadow = Shadow(
                                color = color.copy(alpha = (color.alpha * 0.30f * glowFactor).coerceIn(0f, 1f)),
                                offset = Offset.Zero,
                                blurRadius = 8f * glowFactor,
                            ),
                        )
                    } else {
                        style
                    },
                modifier =
                    Modifier.clearAndSetSemantics {}
                        .then(
                            if (edgeWidthDp > 0f) {
                                Modifier.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                                    .drawWithContent {
                                        drawContent()
                                        val edge = edgeWidthDp.dp.toPx()
                                        val filled = (size.width + 2 * edge) * progress() - edge
                                        val center = if (isRtl) size.width - filled else filled
                                        drawRect(
                                            brush =
                                                if (isRtl) {
                                                    Brush.horizontalGradient(0f to Color.Transparent, 1f to Color.Black, startX = center - edge, endX = center + edge)
                                                } else {
                                                    Brush.horizontalGradient(0f to Color.Black, 1f to Color.Transparent, startX = center - edge, endX = center + edge)
                                                },
                                            blendMode = BlendMode.DstIn,
                                        )
                                    }
                            } else {
                                Modifier.drawWithContent {
                                    val filled = size.width * progress()
                                    clipRect(
                                        left = if (isRtl) size.width - filled else 0f,
                                        right = if (isRtl) size.width else filled,
                                    ) { this@drawWithContent.drawContent() }
                                }
                            },
                        ),
            )
        }
    }
}

// ──────────────────────────────────────────────────────────────────────
// Instrumental break icon: music-note filled bottom-to-top over the gap
// ──────────────────────────────────────────────────────────────────────

@Composable
internal fun InstrumentalBreakItem(
    durationMs: Long,
    currentPositionProvider: () -> Long,
    startTimeMs: Long,
    textColor: Color,
    inactiveAlpha: Float,
) {
    val musicNotePath =
        remember {
            androidx.compose.ui.graphics.vector
                .PathParser()
                .parsePathString(
                    "M10 21q-1.65 0-2.825-1.175T6 17t1.175-2.825T10 13q.575 0 1.063.138t.937.412V4" +
                        "q0-.425.288-.712T13 3h4q.425 0 .713.288T18 4v2q0 .425-.288.713T17 7h-3v10" +
                        "q0 1.65-1.175 2.825T10 21",
                ).toPath()
        }

    val reduceMotion = LocalAnimationsDisabled.current
    androidx.compose.foundation.Canvas(modifier = Modifier.size(48.dp)) {
        val currentPositionMs = currentPositionProvider()
        val fillFraction =
            if (reduceMotion) {
                if (currentPositionMs >= startTimeMs) 1f else 0f
            } else if (durationMs > 0L) {
                ((currentPositionMs - startTimeMs).toDouble() / durationMs.toDouble())
                    .toFloat()
                    .coerceIn(0f, 1f)
            } else {
                0f
            }
        val scaleX = size.width / 24f
        val scaleY = size.height / 24f
        val pivot = androidx.compose.ui.geometry.Offset.Zero

        withTransform(
            transformBlock = { scale(scaleX, scaleY, pivot) },
        ) {
            drawPath(path = musicNotePath, color = textColor.copy(alpha = inactiveAlpha))
        }

        if (fillFraction > 0f) {
            val clipTop = size.height * (1f - fillFraction)
            clipRect(
                left = 0f,
                top = clipTop,
                right = size.width,
                bottom = size.height,
            ) {
                withTransform(
                    transformBlock = { scale(scaleX, scaleY, pivot) },
                ) {
                    drawPath(path = musicNotePath, color = textColor)
                }
            }
        }
    }
}
