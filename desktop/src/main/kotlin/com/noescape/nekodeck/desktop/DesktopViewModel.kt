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
import moe.rukamori.archivetune.lrclib.LrcLib
import org.jetbrains.skia.Image as SkiaImage
import java.io.File
import java.net.URI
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
    SEARCH("Search"),
    RADIO("Radio"),
    LIBRARY("Library"),
    LYRICS("Lyrics"),
}

class DesktopViewModel {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val player =
        MpvPlayer(
            scope = scope,
            onTrackEnded = { scope.launch { playNext() } },
        )

    private val _activeTab = MutableStateFlow(DesktopTab.HOME)
    val activeTab: StateFlow<DesktopTab> = _activeTab.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchResults = MutableStateFlow<List<DesktopTrack>>(emptyList())
    val searchResults: StateFlow<List<DesktopTrack>> = _searchResults.asStateFlow()

    private val _homeTracks = MutableStateFlow<List<DesktopTrack>>(emptyList())
    val homeTracks: StateFlow<List<DesktopTrack>> = _homeTracks.asStateFlow()

    private val _queue = MutableStateFlow<List<DesktopTrack>>(emptyList())
    val queue: StateFlow<List<DesktopTrack>> = _queue.asStateFlow()

    private val _currentIndex = MutableStateFlow(-1)
    val currentTrack: StateFlow<DesktopTrack?> = MutableStateFlow<DesktopTrack?>(null)
    private val _currentTrack = currentTrack as MutableStateFlow<DesktopTrack?>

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
        player.start()
        loadHome()
    }

    fun selectTab(tab: DesktopTab) {
        _activeTab.value = tab
    }

    fun updateSearchQuery(q: String) {
        _searchQuery.value = q
    }

    fun loadHome() {
        scope.launch {
            _statusMessage.value = "Loading trending music…"
            val result =
                withContext(Dispatchers.IO) {
                    YouTube.home().map { page ->
                        page.sections
                            .flatMap { it.items }
                            .filterIsInstance<SongItem>()
                            .distinctBy { it.id }
                            .take(24)
                            .map { it.toDesktopTrack() }
                    }.getOrElse {
                        YouTube.search("top hits 2026", YouTube.SearchFilter.FILTER_SONG).getOrNull()
                            ?.items
                            ?.filterIsInstance<SongItem>()
                            ?.map { it.toDesktopTrack() }
                            .orEmpty()
                    }
                }
            _homeTracks.value = result
            _statusMessage.value = if (result.isEmpty()) "Search above to start streaming." else null
        }
    }

    fun search(query: String = _searchQuery.value) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        _searchQuery.value = trimmed
        _activeTab.value = DesktopTab.SEARCH
        scope.launch {
            _isSearching.value = true
            _statusMessage.value = null
            val tracks =
                withContext(Dispatchers.IO) {
                    YouTube.search(trimmed, YouTube.SearchFilter.FILTER_SONG)
                        .getOrNull()
                        ?.items
                        ?.filterIsInstance<SongItem>()
                        ?.map { it.toDesktopTrack() }
                        .orEmpty()
                }
            _searchResults.value = tracks
            _isSearching.value = false
            if (tracks.isEmpty()) _statusMessage.value = "No songs found for \"$trimmed\"."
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
                    YouTube.search(stationQuery, YouTube.SearchFilter.FILTER_SONG)
                        .getOrNull()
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

    fun isLiked(trackId: String): Boolean = _likedTracks.value.any { it.id == trackId }

    private fun playTrack(track: DesktopTrack) {
        _currentTrack.value = track
        _isLoading.value = true
        _statusMessage.value = "Streaming ${track.title}…"
        fetchLyrics(track)

        scope.launch {
            val streamUrl = withContext(Dispatchers.IO) { resolveAudioStreamUrl(track.id) }
            _isLoading.value = false
            if (streamUrl != null) {
                _statusMessage.value = null
                player.playUrl(streamUrl)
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

    private suspend fun resolveAudioStreamUrl(videoId: String): String? {
        val clients =
            listOf(
                YouTubeClient.ANDROID_VR_NO_AUTH,
                YouTubeClient.IOS,
                YouTubeClient.TVHTML5_SIMPLY_EMBEDDED_PLAYER,
                YouTubeClient.WEB_REMIX,
            )
        for (client in clients) {
            val url =
                runCatching {
                    val response = YouTube.player(videoId = videoId, client = client, setLogin = false).getOrNull()
                    response
                        ?.streamingData
                        ?.adaptiveFormats
                        ?.filter { it.isAudio && !it.url.isNullOrBlank() }
                        ?.maxByOrNull { it.bitrate }
                        ?.url
                        ?: response
                            ?.streamingData
                            ?.formats
                            ?.firstOrNull { !it.url.isNullOrBlank() }
                            ?.url
                }.getOrNull()
            if (!url.isNullOrBlank()) return url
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
