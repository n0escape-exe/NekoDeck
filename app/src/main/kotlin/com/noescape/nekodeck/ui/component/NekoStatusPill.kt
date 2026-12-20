package com.noescape.nekodeck.ui.component

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.media3.exoplayer.offline.Download
import coil3.compose.AsyncImage
import com.noescape.nekodeck.LocalAnimationsDisabled
import com.noescape.nekodeck.LocalDownloadUtil
import com.noescape.nekodeck.R
import com.noescape.nekodeck.ui.theme.LocalPowerSaveMode
import com.noescape.nekodeck.ui.theme.NekoMotion
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

enum class NekoStatusPhase { Pending, Success, Failure }

@Immutable
data class NekoStatus(
    val key: String,
    val phase: NekoStatusPhase,
    val title: String,
    val subtitle: String? = null,
    @param:DrawableRes val icon: Int? = null,
    val artworkUrl: String? = null,
    val progress: Float? = null,
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null,
    val downloadId: String? = null,
)

object NekoStatusPill {
    private val _events =
        MutableSharedFlow<NekoStatus>(extraBufferCapacity = 16, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    internal val events: SharedFlow<NekoStatus> = _events.asSharedFlow()

    fun pending(
        title: String,
        subtitle: String? = null,
        @DrawableRes icon: Int? = null,
        progress: Float? = null,
        key: String = title,
    ) {
        _events.tryEmit(NekoStatus(key, NekoStatusPhase.Pending, title, subtitle, icon, progress = progress))
    }

    fun success(
        title: String,
        subtitle: String? = null,
        @DrawableRes icon: Int? = null,
        artworkUrl: String? = null,
        actionLabel: String? = null,
        onAction: (() -> Unit)? = null,
        key: String = title,
    ) {
        _events.tryEmit(
            NekoStatus(key, NekoStatusPhase.Success, title, subtitle, icon, artworkUrl, null, actionLabel, onAction),
        )
    }

    fun failure(
        title: String,
        subtitle: String? = null,
        key: String = title,
    ) {
        _events.tryEmit(NekoStatus(key, NekoStatusPhase.Failure, title, subtitle, R.drawable.error))
    }

    // Title is resolved by the host from the download state.
    fun trackDownload(
        songId: String,
        songTitle: String,
        artworkUrl: String?,
    ) {
        _events.tryEmit(
            NekoStatus(
                key = "download:$songId",
                phase = NekoStatusPhase.Pending,
                title = "",
                subtitle = songTitle,
                icon = R.drawable.download,
                artworkUrl = artworkUrl,
                downloadId = songId,
            ),
        )
    }
}

private val PillHeight = 60.dp
private val PillMaxWidth = 440.dp
private val PillEdgeGap = 12.dp
private const val SWAP_POINT = 0.42f

@Composable
fun NekoStatusPillHost(
    bottomAnchor: () -> Dp,
    topAnchor: Dp,
    topAnchored: Boolean,
    onOpenDownloads: (inProgress: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val downloadUtil = LocalDownloadUtil.current
    val animationsDisabled = LocalAnimationsDisabled.current
    val powerSave = LocalPowerSaveMode.current
    val effects = !animationsDisabled && !powerSave

    var target by remember { mutableStateOf<NekoStatus?>(null) }
    var shown by remember { mutableStateOf<NekoStatus?>(null) }
    val presence = remember { Animatable(0f) }
    val sweep = remember { Animatable(0f) }
    val rim = remember { Animatable(0f) }
    val placement = remember { Animatable(if (topAnchored) 1f else 0f) }

    LaunchedEffect(Unit) {
        NekoStatusPill.events.collect { target = it }
    }

    val trackedId = target?.downloadId
    LaunchedEffect(trackedId) {
        val id = trackedId ?: return@LaunchedEffect
        var seen = false
        downloadUtil.getDownload(id).collect { download ->
            val current = target?.takeIf { it.downloadId == id } ?: return@collect
            if (download != null) seen = true
            target =
                when (download?.state) {
                    null -> if (seen) null else current
                    Download.STATE_REMOVING -> null
                    Download.STATE_COMPLETED -> current.copy(phase = NekoStatusPhase.Success, progress = null)
                    Download.STATE_FAILED -> current.copy(phase = NekoStatusPhase.Failure, progress = null)
                    Download.STATE_DOWNLOADING ->
                        current.copy(progress = download.percentDownloaded.takeIf { it >= 0f }?.div(100f))
                    else -> current
                }
        }
    }

    LaunchedEffect(target) {
        val status = target ?: return@LaunchedEffect
        val holdMillis =
            when (status.phase) {
                NekoStatusPhase.Pending -> if (status.downloadId != null) 600_000L else 120_000L
                NekoStatusPhase.Success -> if (status.actionLabel != null || status.downloadId != null) 4_500L else 2_800L
                NekoStatusPhase.Failure -> 4_000L
            }
        delay(holdMillis)
        if (target == status) target = null
    }

    LaunchedEffect(target) {
        val next = target ?: return@LaunchedEffect
        val current = shown ?: return@LaunchedEffect
        if (current.key == next.key && current.phase == next.phase) shown = next
    }

    val transitionKey = target?.let { it.key to it.phase }
    LaunchedEffect(transitionKey) {
        val next = target
        val previous = shown
        when {
            next == null -> {
                if (previous == null) return@LaunchedEffect
                presence.animateTo(0f, if (effects) tween(260, easing = FastOutSlowInEasing) else snap())
                sweep.snapTo(0f)
                rim.snapTo(0f)
                shown = null
            }

            !effects -> {
                shown = next
                presence.snapTo(1f)
                sweep.snapTo(0f)
                rim.snapTo(0f)
            }

            previous == null -> {
                shown = next
                coroutineScope {
                    launch { presence.animateTo(1f, NekoMotion.settleSpring()) }
                    if (next.phase != NekoStatusPhase.Pending) playPrismatic(sweep, rim) {}
                }
            }

            previous.key == next.key && previous.phase == next.phase -> {
                shown = next
                settle(presence, sweep, rim)
            }

            else -> {
                coroutineScope {
                    if (presence.value < 1f) launch { presence.animateTo(1f, NekoMotion.settleSpring()) }
                    playPrismatic(sweep, rim) { shown = target }
                }
            }
        }
    }

    LaunchedEffect(topAnchored) {
        placement.animateTo(if (topAnchored) 1f else 0f, NekoMotion.settleSpring())
    }

    val status = shown ?: return
    val bloom = { sin(PI.toFloat() * sweep.value).coerceAtLeast(0f) }
    val contentBlur = { maxOf(bloom(), (1f - presence.value).coerceIn(0f, 1f) * 0.8f) }
    val resolved = status.resolveDownloadText(onOpenDownloads)

    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        StatusPill(
            status = resolved,
            effects = effects,
            sweep = { sweep.value },
            bloom = bloom,
            rim = { rim.value },
            contentIntensity = contentBlur,
            modifier =
                Modifier
                    .padding(horizontal = PillEdgeGap)
                    .widthIn(max = PillMaxWidth)
                    .fillMaxWidth()
                    .pillPlacement(
                        bottomAnchor = bottomAnchor,
                        topAnchor = topAnchor,
                        placement = { placement.value },
                    ).graphicsLayer {
                        val p = presence.value
                        alpha = p.coerceIn(0f, 1f)
                        val scale = lerp(0.86f, 1f, p)
                        scaleX = scale
                        scaleY = scale
                        val direction = if (placement.value > 0.5f) -1f else 1f
                        translationY = (1f - p) * 28.dp.toPx() * direction
                    },
        )
    }
}

private suspend fun settle(
    presence: Animatable<Float, AnimationVector1D>,
    sweep: Animatable<Float, AnimationVector1D>,
    rim: Animatable<Float, AnimationVector1D>,
) {
    coroutineScope {
        if (presence.value < 1f) launch { presence.animateTo(1f, NekoMotion.settleSpring()) }
        if (sweep.value > 0f) {
            launch {
                sweep.animateTo(1f, tween(320, easing = LinearOutSlowInEasing))
                sweep.snapTo(0f)
            }
        }
        if (rim.value > 0f) launch { rim.animateTo(0f, tween(700, easing = LinearOutSlowInEasing)) }
    }
}

private suspend fun playPrismatic(
    sweep: Animatable<Float, AnimationVector1D>,
    rim: Animatable<Float, AnimationVector1D>,
    onSwap: () -> Unit,
) {
    coroutineScope {
        sweep.snapTo(0f)
        launch { rim.animateTo(1f, tween(320, easing = FastOutSlowInEasing)) }
        sweep.animateTo(SWAP_POINT, tween(380, easing = FastOutSlowInEasing))
        onSwap()
        sweep.animateTo(1f, tween(560, easing = LinearOutSlowInEasing))
        sweep.snapTo(0f)
        rim.animateTo(0f, tween(1100, easing = LinearOutSlowInEasing))
    }
}

private fun Modifier.pillPlacement(
    bottomAnchor: () -> Dp,
    topAnchor: Dp,
    placement: () -> Float,
): Modifier =
    layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        layout(constraints.maxWidth, constraints.maxHeight) {
            val bottomY = constraints.maxHeight - bottomAnchor().roundToPx() - placeable.height
            val topY = topAnchor.roundToPx()
            val y = lerp(bottomY.toFloat(), topY.toFloat(), placement().coerceIn(0f, 1f))
            placeable.place((constraints.maxWidth - placeable.width) / 2, y.toInt())
        }
    }

@Composable
private fun NekoStatus.resolveDownloadText(onOpenDownloads: (Boolean) -> Unit): NekoStatus {
    if (downloadId == null) return this
    val resolvedTitle =
        when (phase) {
            NekoStatusPhase.Pending -> {
                val percent = progress?.let { " · ${(it * 100).toInt()}%" }.orEmpty()
                stringResource(R.string.downloading) + percent
            }
            NekoStatusPhase.Success -> stringResource(R.string.status_downloaded)
            NekoStatusPhase.Failure -> stringResource(R.string.status_download_failed)
        }
    val viewLabel = stringResource(R.string.status_view)
    return copy(
        title = resolvedTitle,
        actionLabel = if (phase == NekoStatusPhase.Success) viewLabel else null,
        onAction = { onOpenDownloads(phase == NekoStatusPhase.Pending) },
    )
}

@Composable
private fun StatusPill(
    status: NekoStatus,
    effects: Boolean,
    sweep: () -> Float,
    bloom: () -> Float,
    rim: () -> Float,
    contentIntensity: () -> Float,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier =
            modifier
                .height(PillHeight)
                .shadow(18.dp, CircleShape, ambientColor = Color.Black, spotColor = Color.Black)
                .clip(CircleShape)
                .background(colors.surfaceContainerHigh)
                .border(0.5.dp, colors.onSurface.copy(alpha = 0.08f), CircleShape)
                .prismaticAurora(
                    cornerRadius = PillHeight / 2,
                    rimWidth = 5.dp,
                    useShader = effects,
                    sweep = sweep,
                    bloom = bloom,
                    rim = rim,
                ).then(
                    if (status.onAction != null) Modifier.clickable(onClick = status.onAction) else Modifier,
                ).semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxSize()
                    .prismaticContent(
                        enabled = effects,
                        maxBlur = 10.dp,
                        maxChroma = 3.dp,
                        intensity = contentIntensity,
                    ).padding(start = 10.dp, end = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start,
        ) {
            StatusBadge(status)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = status.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                status.subtitle?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            StatusTrailing(status)
        }
    }
}

@Composable
private fun StatusBadge(status: NekoStatus) {
    val colors = MaterialTheme.colorScheme
    AnimatedContent(
        targetState = status.phase,
        transitionSpec = {
            (fadeIn(tween(140)) + scaleIn(NekoMotion.iconPopSpring(), initialScale = 0.6f)) togetherWith
                fadeOut(tween(100))
        },
        label = "statusBadge",
    ) { phase ->
        Box(
            modifier =
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        if (phase == NekoStatusPhase.Failure) {
                            colors.errorContainer
                        } else {
                            colors.onSurface.copy(alpha = 0.10f)
                        },
                    ),
            contentAlignment = Alignment.Center,
        ) {
            when {
                phase == NekoStatusPhase.Pending && status.artworkUrl != null -> {
                    AsyncImage(
                        model = status.artworkUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                phase == NekoStatusPhase.Failure -> {
                    Icon(
                        painter = painterResource(R.drawable.error),
                        contentDescription = null,
                        tint = colors.onErrorContainer,
                        modifier = Modifier.size(20.dp),
                    )
                }

                phase == NekoStatusPhase.Success -> {
                    Icon(
                        painter = painterResource(R.drawable.check),
                        contentDescription = null,
                        tint = colors.onSurface,
                        modifier = Modifier.size(20.dp),
                    )
                }

                else -> {
                    Icon(
                        painter = painterResource(status.icon ?: R.drawable.info),
                        contentDescription = null,
                        tint = colors.onSurface,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusTrailing(status: NekoStatus) {
    val colors = MaterialTheme.colorScheme
    when {
        status.phase == NekoStatusPhase.Pending -> {
            val progress = status.progress
            Spacer(Modifier.width(8.dp))
            if (progress != null) {
                CircularProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.size(20.dp),
                    color = colors.onSurfaceVariant,
                    strokeWidth = 2.dp,
                    trackColor = colors.onSurface.copy(alpha = 0.10f),
                )
            } else {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = colors.onSurfaceVariant,
                    strokeWidth = 2.dp,
                )
            }
            Spacer(Modifier.width(8.dp))
        }

        status.actionLabel != null && status.onAction != null -> {
            Spacer(Modifier.width(8.dp))
            Box(
                modifier =
                    Modifier
                        .height(38.dp)
                        .clip(CircleShape)
                        .background(colors.onSurface.copy(alpha = 0.10f))
                        .clickable(onClick = status.onAction)
                        .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = status.actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                )
            }
        }
    }
}
