package com.noescape.nekodeck.desktop

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import moe.rukamori.archivetune.innertube.YouTube
import moe.rukamori.archivetune.innertube.models.SongItem
import moe.rukamori.archivetune.innertube.models.YouTubeClient
import moe.rukamori.archivetune.innertube.models.YouTubeLocale
import moe.rukamori.archivetune.innertube.NetworkGatekeeperControl
import moe.rukamori.archivetune.innertube.NewPipeUtils
import moe.rukamori.archivetune.lrclib.LrcLib
import org.jetbrains.skia.Image as SkiaImage
import java.io.File
import java.net.URI
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

@Serializable
data class DesktopTrack(
    val id: String,
    val title: String,
    val artist: String,
    val durationSec: Int = 0,
    val thumbnailUrl: String? = null,
    val album: String? = null,
)

data class LyricLine(
    val timeMs: Long,
    val text: String,
)

enum class DesktopTab(val label: String) {
    HOME("Home"),
    EXPLORE("Explore"),
    RADIO("Radio"),
    LIBRARY("Library"),
    SEARCH("Search"),
    SETTINGS("Settings"),
}

enum class DesktopPlayerStyle(val label: String) {
    IMMERSIVE("Immersive"),
    SLANT("Slant"),
    EDITORIAL("Editorial"),
    CLASSIC("Classic"),
}

data class ResolvedStream(
    val url: String,
    val userAgent: String?,
)

class DesktopViewModel {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val player =
        MpvPlayer(
            scope = scope,
            onTrackEnded = { scope.launch { playNext() } },
        )

    private val _activeTab = MutableStateFlow(DesktopTab.HOME)
    val activeTab: StateFlow<DesktopTab> = _activeTab.asStateFlow()

    private val _isPlayerExpanded = MutableStateFlow(false)
    val isPlayerExpanded: StateFlow<Boolean> = _isPlayerExpanded.asStateFlow()

    private val _playerStyle = MutableStateFlow(DesktopPlayerStyle.IMMERSIVE)
    val playerStyle: StateFlow<DesktopPlayerStyle> = _playerStyle.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchResults = MutableStateFlow<List<DesktopTrack>>(emptyList())
    val searchResults: StateFlow<List<DesktopTrack>> = _searchResults.asStateFlow()

    private val _homeTracks = MutableStateFlow<List<DesktopTrack>>(emptyList())
    val homeTracks: StateFlow<List<DesktopTrack>> = _homeTracks.asStateFlow()

    private val _queue = MutableStateFlow<List<DesktopTrack>>(emptyList())
    val queue: StateFlow<List<DesktopTrack>> = _queue.asStateFlow()

    private val _currentIndex = MutableStateFlow(-1)
    private val _currentTrack = MutableStateFlow<DesktopTrack?>(null)
    val currentTrack: StateFlow<DesktopTrack?> = _currentTrack.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _lyrics = MutableStateFlow<List<LyricLine>>(emptyList())
    val lyrics: StateFlow<List<LyricLine>> = _lyrics.asStateFlow()

    private val _isLoadingLyrics = MutableStateFlow(false)
    val isLoadingLyrics: StateFlow<Boolean> = _isLoadingLyrics.asStateFlow()

    private val likedFile = File(System.getProperty("user.home"), ".config/nekodeck/liked.json")
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true }

    private val _likedTracks = MutableStateFlow<List<DesktopTrack>>(loadLiked())
    val likedTracks: StateFlow<List<DesktopTrack>> = _likedTracks.asStateFlow()

    private val artworkCache = ConcurrentHashMap<String, ImageBitmap>()

    init {
        NetworkGatekeeperControl.allowConnections()
        val sysLocale = Locale.getDefault()
        YouTube.locale =
            YouTubeLocale(
                gl = sysLocale.country.takeIf { it.length == 2 } ?: "US",
                hl = sysLocale.language.takeIf { it.length == 2 } ?: "en",
            )
        player.start()
        scope.launch {
            withContext(Dispatchers.IO) {
                runCatching {
                    NewPipeUtils.getSignatureTimestamp("dQw4w9WgXcQ")
                }.onFailure { err ->
                    System.err.println("[NekoDeck Desktop] NewPipe warm-up warning: ${err.message}")
                }
                runCatching {
                    val vd = YouTube.visitorData().getOrNull()
                    if (!vd.isNullOrBlank()) {
                        YouTube.visitorData = vd
                    }
                }.onFailure { err ->
                    System.err.println("[NekoDeck Desktop] visitorData warning: ${err.message}")
                }
            }
            loadHome()
        }
    }

    fun selectTab(tab: DesktopTab) {
        _isPlayerExpanded.value = false
        _activeTab.value = tab
    }

    fun setPlayerExpanded(expanded: Boolean) {
        _isPlayerExpanded.value = expanded
    }

    fun setPlayerStyle(style: DesktopPlayerStyle) {
        _playerStyle.value = style
    }

    fun clearLiked() {
        _likedTracks.value = emptyList()
        saveLiked(emptyList())
    }

    fun updateSearchQuery(q: String) {
        _searchQuery.value = q
    }

    fun loadHome() {
        scope.launch {
            _statusMessage.value = "Loading trending music…"
            var lastError: String? = null
            val tracks =
                withContext(Dispatchers.IO) {
                    val fromHome =
                        YouTube.home()
                            .onFailure { err ->
                                lastError = err.message
                                System.err.println("[NekoDeck Desktop] YouTube.home() failed: ${err.stackTraceToString()}")
                            }
                            .getOrNull()
                            ?.sections
                            ?.flatMap { it.items }
                            ?.filterIsInstance<SongItem>()
                            ?.distinctBy { it.id }
                            ?.take(24)
                            ?.map { it.toDesktopTrack() }
                            .orEmpty()

                    if (fromHome.isNotEmpty()) {
                        fromHome
                    } else {
                        YouTube.search(
                            query = "top songs 2026",
                            filter = YouTube.SearchFilter.FILTER_SONG,
                            useAccountContext = false,
                        ).onFailure { err ->
                            lastError = err.message
                            System.err.println("[NekoDeck Desktop] YouTube.search fallback failed: ${err.stackTraceToString()}")
                        }.getOrNull()
                            ?.items
                            ?.filterIsInstance<SongItem>()
                            ?.distinctBy { it.id }
                            ?.map { it.toDesktopTrack() }
                            .orEmpty()
                    }
                }
            _homeTracks.value = tracks
            _statusMessage.value =
                if (tracks.isEmpty()) {
                    "Couldn't load feed${lastError?.let { ": $it" } ?: ""}. Check your internet connection or use Search."
                } else {
                    null
                }
        }
    }

    fun search(query: String = _searchQuery.value) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        _searchQuery.value = trimmed
        _isPlayerExpanded.value = false
        _activeTab.value = DesktopTab.SEARCH
        scope.launch {
            _isSearching.value = true
            _statusMessage.value = null
            var lastError: String? = null
            val tracks =
                withContext(Dispatchers.IO) {
                    YouTube.search(
                        query = trimmed,
                        filter = YouTube.SearchFilter.FILTER_SONG,
                        useAccountContext = false,
                    ).onFailure { err ->
                        lastError = err.message
                        System.err.println("[NekoDeck Desktop] YouTube.search(\"$trimmed\") failed: ${err.stackTraceToString()}")
                    }.getOrNull()
                        ?.items
                        ?.filterIsInstance<SongItem>()
                        ?.map { it.toDesktopTrack() }
                        .orEmpty()
                }
            _searchResults.value = tracks
            _isSearching.value = false
            if (tracks.isEmpty()) {
                _statusMessage.value =
                    lastError?.let { "Search error: $it" } ?: "No songs found for \"$trimmed\"."
            }
        }
    }

    fun playFromList(track: DesktopTrack, list: List<DesktopTrack>) {
        val idx = list.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        _queue.value = list
        _currentIndex.value = idx
        playTrack(track)
    }

    fun playRadio(stationQuery: String) {
        scope.launch {
            _isLoading.value = true
            _statusMessage.value = "Tuning into $stationQuery…"
            val tracks =
                withContext(Dispatchers.IO) {
                    YouTube.search(
                        query = stationQuery,
                        filter = YouTube.SearchFilter.FILTER_SONG,
                        useAccountContext = false,
                    ).onFailure { err ->
                        System.err.println("[NekoDeck Desktop] Radio fetch failed: ${err.stackTraceToString()}")
                    }.getOrNull()
                        ?.items
                        ?.filterIsInstance<SongItem>()
                        ?.map { it.toDesktopTrack() }
                        .orEmpty()
                }
            if (tracks.isNotEmpty()) {
                _queue.value = tracks
                _currentIndex.value = 0
                playTrack(tracks.first())
            } else {
                _isLoading.value = false
                _statusMessage.value = "Couldn't load station."
            }
        }
    }

    fun playNext() {
        val q = _queue.value
        if (q.isEmpty()) return
        val next = (_currentIndex.value + 1).coerceAtMost(q.lastIndex)
        if (next != _currentIndex.value) {
            _currentIndex.value = next
            playTrack(q[next])
        }
    }

    fun playPrevious() {
        val q = _queue.value
        if (q.isEmpty()) return
        if (player.positionMs.value > 4000L) {
            player.seekTo(0L)
            return
        }
        val prev = (_currentIndex.value - 1).coerceAtLeast(0)
        _currentIndex.value = prev
        playTrack(q[prev])
    }

    fun toggleLike(track: DesktopTrack) {
        val current = _likedTracks.value.toMutableList()
        val existingIdx = current.indexOfFirst { it.id == track.id }
        if (existingIdx >= 0) {
            current.removeAt(existingIdx)
        } else {
            current.add(0, track)
        }
        _likedTracks.value = current
        saveLiked(current)
    }

    private fun playTrack(track: DesktopTrack) {
        _currentTrack.value = track
        _isLoading.value = true
        _statusMessage.value = "Streaming ${track.title}…"
        fetchLyrics(track)

        scope.launch {
            val stream = withContext(Dispatchers.IO) { resolveAudioStream(track.id) }
            _isLoading.value = false
            if (stream != null) {
                _statusMessage.value = null
                player.playUrl(stream.url, userAgent = stream.userAgent)
            } else {
                _statusMessage.value = "Stream unavailable for \"${track.title}\"."
            }
        }
    }

    private fun fetchLyrics(track: DesktopTrack) {
        _lyrics.value = emptyList()
        _isLoadingLyrics.value = true
        scope.launch {
            val raw =
                withContext(Dispatchers.IO) {
                    LrcLib.getLyrics(
                        title = track.title,
                        artist = track.artist,
                        duration = if (track.durationSec > 0) track.durationSec else -1,
                        album = track.album,
                    ).getOrNull()
                }
            _lyrics.value = raw?.let(::parseLrc).orEmpty()
            _isLoadingLyrics.value = false
        }
    }

    suspend fun loadArtwork(url: String?): ImageBitmap? {
        if (url.isNullOrBlank()) return null
        artworkCache[url]?.let { return it }
        return withContext(Dispatchers.IO) {
            runCatching {
                val bytes = URI(url).toURL().openStream().use { it.readBytes() }
                val img = SkiaImage.makeFromEncoded(bytes).toComposeImageBitmap()
                if (artworkCache.size > 80) artworkCache.clear()
                artworkCache[url] = img
                img
            }.getOrNull()
        }
    }

    private suspend fun resolveAudioStream(videoId: String): ResolvedStream? {
        val signatureTimestamp = runCatching { NewPipeUtils.getSignatureTimestamp(videoId).getOrNull() }.getOrNull()
        val clients =
            listOf(
                YouTubeClient.IOS,
                YouTubeClient.WEB_REMIX,
                YouTubeClient.ANDROID_VR_NO_AUTH,
                YouTubeClient.ANDROID_VR_1_65_10,
                YouTubeClient.TVHTML5_SIMPLY_EMBEDDED_PLAYER,
            )
        for (client in clients) {
            val response =
                runCatching {
                    YouTube.player(
                        videoId = videoId,
                        client = client,
                        signatureTimestamp = signatureTimestamp,
                        setLogin = false,
                    ).getOrNull()
                }.getOrNull() ?: continue

            val audioFormats =
                response.streamingData?.adaptiveFormats
                    ?.filter { it.isAudio }
                    ?.sortedByDescending { it.bitrate }
                    .orEmpty()
            val allFormats = audioFormats + response.streamingData?.formats.orEmpty()

            val direct = allFormats.firstOrNull { !it.url.isNullOrBlank() && it.isAudio }?.url
                ?: allFormats.firstOrNull { !it.url.isNullOrBlank() }?.url
            if (!direct.isNullOrBlank()) {
                return ResolvedStream(url = direct, userAgent = client.userAgent)
            }

            for (format in allFormats) {
                val resolved =
                    runCatching {
                        NewPipeUtils.getStreamUrl(format, videoId, client).getOrNull()
                    }.getOrNull()
                if (!resolved.isNullOrBlank()) {
                    return ResolvedStream(url = resolved, userAgent = client.userAgent)
                }
            }
        }
        return null
    }

    private fun parseLrc(raw: String): List<LyricLine> {
        val regex = Regex("""\[(\d+):(\d+)(?:\.(\d+))?]\s*(.*)""")
        val lines = mutableListOf<LyricLine>()
        for (line in raw.lineSequence()) {
            val m = regex.matchEntire(line.trim())
            if (m != null) {
                val min = m.groupValues[1].toLongOrNull() ?: 0L
                val sec = m.groupValues[2].toLongOrNull() ?: 0L
                val fracStr = m.groupValues[3]
                val ms =
                    when (fracStr.length) {
                        0 -> 0L
                        1 -> (fracStr.toLongOrNull() ?: 0L) * 100L
                        2 -> (fracStr.toLongOrNull() ?: 0L) * 10L
                        else -> fracStr.take(3).toLongOrNull() ?: 0L
                    }
                val text = m.groupValues[4].trim()
                if (text.isNotEmpty()) lines.add(LyricLine((min * 60L + sec) * 1000L + ms, text))
            }
        }
        if (lines.isEmpty()) {
            return raw.lineSequence()
                .map { it.trim() }
                .filter { it.isNotEmpty() && !it.startsWith("[") && !it.startsWith("<") }
                .mapIndexed { idx, txt -> LyricLine(idx * 1000L, txt) }
                .toList()
        }
        return lines.sortedBy { it.timeMs }
    }

    private fun SongItem.toDesktopTrack() =
        DesktopTrack(
            id = id,
            title = title,
            artist = artists.joinToString { it.name },
            durationSec = duration ?: 0,
            thumbnailUrl = thumbnail,
            album = album?.name,
        )

    private fun loadLiked(): List<DesktopTrack> =
        runCatching {
            if (!likedFile.exists()) return emptyList()
            json.decodeFromString<List<DesktopTrack>>(likedFile.readText())
        }.getOrElse { emptyList() }

    private fun saveLiked(list: List<DesktopTrack>) {
        runCatching {
            likedFile.parentFile?.mkdirs()
            likedFile.writeText(json.encodeToString(list))
        }
    }

    fun release() {
        player.release()
    }
}
