package com.noescape.nekodeck.desktop

import androidx.compose.ui.graphics.Color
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
import moe.rukamori.archivetune.betterlyrics.BetterLyrics
import moe.rukamori.archivetune.innertube.NetworkGatekeeperControl
import moe.rukamori.archivetune.innertube.NewPipeUtils
import moe.rukamori.archivetune.innertube.YouTube
import moe.rukamori.archivetune.innertube.models.SongItem
import moe.rukamori.archivetune.innertube.models.YouTubeClient
import moe.rukamori.archivetune.innertube.models.YouTubeLocale
import moe.rukamori.archivetune.kugou.KuGou
import moe.rukamori.archivetune.lrclib.LrcLib
import moe.rukamori.archivetune.simpmusic.SimpMusicLyrics
import org.jetbrains.skia.Image as SkiaImage
import java.io.File
import java.net.URI
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.random.Random

@Serializable
data class DesktopTrack(
    val id: String,
    val title: String,
    val artist: String,
    val durationSec: Int = 0,
    val thumbnailUrl: String? = null,
    val album: String? = null,
)

@Serializable
data class DesktopPlaylist(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val tracks: List<DesktopTrack> = emptyList(),
)

@Serializable
data class HistoryEntry(
    val track: DesktopTrack,
    val playedAtMs: Long = System.currentTimeMillis(),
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

enum class LibrarySection(val label: String) {
    LIKED("Liked"),
    PLAYLISTS("Playlists"),
    QUEUE("Queue"),
    HISTORY("History"),
    CRATE("Crate"),
}

enum class DesktopPlayerStyle(val label: String) {
    IMMERSIVE_EXTENDED("Immersive+"),
    IMMERSIVE("Immersive"),
    SLANT("Slant"),
    EDITORIAL("Editorial"),
    CLASSIC("Classic"),
}

enum class RepeatMode(val label: String) {
    OFF("Off"),
    ALL("All"),
    ONE("One"),
}

enum class EqPreset(val label: String, val mpvFilter: String) {
    FLAT("Flat", ""),
    BASS_BOOST("Bass", "lavfi=[equalizer=f=60:t=q:w=1:g=6,equalizer=f=150:t=q:w=1:g=4]"),
    VOCAL("Vocal", "lavfi=[equalizer=f=1000:t=q:w=1.2:g=4,equalizer=f=3000:t=q:w=1.2:g=3]"),
    TREBLE("Treble", "lavfi=[equalizer=f=4000:t=q:w=1:g=4,equalizer=f=10000:t=q:w=1:g=5]"),
    LATE_NIGHT("Night", "lavfi=[equalizer=f=80:t=q:w=1:g=3,equalizer=f=6000:t=q:w=1:g=-3]"),
    ROCK("Rock", "lavfi=[equalizer=f=60:t=q:w=1:g=5,equalizer=f=1000:t=q:w=1:g=-2,equalizer=f=8000:t=q:w=1:g=4]"),
}

enum class AccentPalette(val label: String, val primary: Color, val onPrimary: Color, val secondary: Color) {
    ICE("Ice", Color(0xFFB8D6FF), Color(0xFF0A1628), Color(0xFF9AD9FF)),
    BLOSSOM("Blossom", Color(0xFFFFB5C8), Color(0xFF2B0A14), Color(0xFFFFD6E0)),
    EMERALD("Emerald", Color(0xFF86EFAC), Color(0xFF052E16), Color(0xFF5EEAD4)),
    AMBER("Amber", Color(0xFFFCD34D), Color(0xFF2E1A00), Color(0xFFFDBA74)),
    LAVENDER("Lavender", Color(0xFFD0BCFF), Color(0xFF1F1238), Color(0xFFE9DDFF)),
    MONO("Mono", Color(0xFFEAEAEF), Color(0xFF101014), Color(0xFFB4B4BE)),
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
            onTrackEnded = { scope.launch { onTrackFinished() } },
        )

    private val _activeTab = MutableStateFlow(DesktopTab.HOME)
    val activeTab: StateFlow<DesktopTab> = _activeTab.asStateFlow()

    private val _librarySection = MutableStateFlow(LibrarySection.LIKED)
    val librarySection: StateFlow<LibrarySection> = _librarySection.asStateFlow()

    private val _isPlayerExpanded = MutableStateFlow(false)
    val isPlayerExpanded: StateFlow<Boolean> = _isPlayerExpanded.asStateFlow()

    private val _playerStyle = MutableStateFlow(DesktopPlayerStyle.IMMERSIVE_EXTENDED)
    val playerStyle: StateFlow<DesktopPlayerStyle> = _playerStyle.asStateFlow()

    private val _accentPalette = MutableStateFlow(AccentPalette.ICE)
    val accentPalette: StateFlow<AccentPalette> = _accentPalette.asStateFlow()

    private val _shuffleEnabled = MutableStateFlow(false)
    val shuffleEnabled: StateFlow<Boolean> = _shuffleEnabled.asStateFlow()

    private val _repeatMode = MutableStateFlow(RepeatMode.OFF)
    val repeatMode: StateFlow<RepeatMode> = _repeatMode.asStateFlow()

    private val _autoRadioEnabled = MutableStateFlow(true)
    val autoRadioEnabled: StateFlow<Boolean> = _autoRadioEnabled.asStateFlow()

    private val _eqPreset = MutableStateFlow(EqPreset.FLAT)
    val eqPreset: StateFlow<EqPreset> = _eqPreset.asStateFlow()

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

    private val _lyricsProviderName = MutableStateFlow<String?>(null)
    val lyricsProviderName: StateFlow<String?> = _lyricsProviderName.asStateFlow()

    private val _isLoadingLyrics = MutableStateFlow(false)
    val isLoadingLyrics: StateFlow<Boolean> = _isLoadingLyrics.asStateFlow()

    private val configDir = File(System.getProperty("user.home"), ".config/nekodeck")
    private val likedFile = File(configDir, "liked.json")
    private val playlistsFile = File(configDir, "playlists.json")
    private val historyFile = File(configDir, "history.json")
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true }

    private val _likedTracks = MutableStateFlow<List<DesktopTrack>>(loadJson(likedFile, emptyList()))
    val likedTracks: StateFlow<List<DesktopTrack>> = _likedTracks.asStateFlow()

    private val _playlists = MutableStateFlow<List<DesktopPlaylist>>(loadJson(playlistsFile, emptyList()))
    val playlists: StateFlow<List<DesktopPlaylist>> = _playlists.asStateFlow()

    private val _history = MutableStateFlow<List<HistoryEntry>>(loadJson(historyFile, emptyList()))
    val history: StateFlow<List<HistoryEntry>> = _history.asStateFlow()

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
                runCatching { NewPipeUtils.getSignatureTimestamp("dQw4w9WgXcQ") }
                runCatching {
                    val vd = YouTube.visitorData().getOrNull()
                    if (!vd.isNullOrBlank()) YouTube.visitorData = vd
                }
            }
            loadHome()
        }
    }

    fun selectTab(tab: DesktopTab) {
        _isPlayerExpanded.value = false
        _activeTab.value = tab
    }

    fun selectLibrarySection(section: LibrarySection) {
        _librarySection.value = section
    }

    fun setPlayerExpanded(expanded: Boolean) {
        _isPlayerExpanded.value = expanded
    }

    fun setPlayerStyle(style: DesktopPlayerStyle) {
        _playerStyle.value = style
    }

    fun setAccentPalette(palette: AccentPalette) {
        _accentPalette.value = palette
    }

    fun toggleShuffle() {
        _shuffleEnabled.value = !_shuffleEnabled.value
    }

    fun cycleRepeat() {
        val entries = RepeatMode.entries
        _repeatMode.value = entries[(_repeatMode.value.ordinal + 1) % entries.size]
    }

    fun toggleAutoRadio() {
        _autoRadioEnabled.value = !_autoRadioEnabled.value
    }

    fun setEqPreset(preset: EqPreset) {
        _eqPreset.value = preset
        player.setAudioFilter(preset.mpvFilter)
    }

    fun cycleEqPreset() {
        val entries = EqPreset.entries
        setEqPreset(entries[(_eqPreset.value.ordinal + 1) % entries.size])
    }

    fun updateSearchQuery(q: String) {
        _searchQuery.value = q
    }

    fun createPlaylist(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val updated = _playlists.value + DesktopPlaylist(name = trimmed)
        _playlists.value = updated
        saveJson(playlistsFile, updated)
    }

    fun deletePlaylist(playlistId: String) {
        val updated = _playlists.value.filterNot { it.id == playlistId }
        _playlists.value = updated
        saveJson(playlistsFile, updated)
    }

    fun addTrackToPlaylist(playlistId: String, track: DesktopTrack) {
        val updated =
            _playlists.value.map { pl ->
                if (pl.id == playlistId && pl.tracks.none { it.id == track.id }) {
                    pl.copy(tracks = pl.tracks + track)
                } else {
                    pl
                }
            }
        _playlists.value = updated
        saveJson(playlistsFile, updated)
    }

    fun clearLiked() {
        _likedTracks.value = emptyList()
        saveJson(likedFile, emptyList<DesktopTrack>())
    }

    fun clearHistory() {
        _history.value = emptyList()
        saveJson(historyFile, emptyList<HistoryEntry>())
    }

    fun loadHome() {
        scope.launch {
            _statusMessage.value = "Loading trending music…"
            var lastError: String? = null
            val tracks =
                withContext(Dispatchers.IO) {
                    val fromHome =
                        YouTube.home()
                            .onFailure { lastError = it.message }
                            .getOrNull()
                            ?.sections
                            ?.flatMap { it.items }
                            ?.filterIsInstance<SongItem>()
                            ?.distinctBy { it.id }
                            ?.take(28)
                            ?.map { it.toDesktopTrack() }
                            .orEmpty()

                    if (fromHome.isNotEmpty()) {
                        fromHome
                    } else {
                        YouTube.search("top songs 2026", YouTube.SearchFilter.FILTER_SONG, useAccountContext = false)
                            .onFailure { lastError = it.message }
                            .getOrNull()
                            ?.items
                            ?.filterIsInstance<SongItem>()
                            ?.distinctBy { it.id }
                            ?.map { it.toDesktopTrack() }
                            .orEmpty()
                    }
                }
            _homeTracks.value = tracks
            _statusMessage.value =
                if (tracks.isEmpty()) "Couldn't load feed${lastError?.let { ": $it" } ?: ""}." else null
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
                    YouTube.search(trimmed, YouTube.SearchFilter.FILTER_SONG, useAccountContext = false)
                        .onFailure { lastError = it.message }
                        .getOrNull()
                        ?.items
                        ?.filterIsInstance<SongItem>()
                        ?.map { it.toDesktopTrack() }
                        .orEmpty()
                }
            _searchResults.value = tracks
            _isSearching.value = false
            if (tracks.isEmpty()) _statusMessage.value = lastError?.let { "Search error: $it" } ?: "No songs found for \"$trimmed\"."
        }
    }

    fun playFromList(track: DesktopTrack, list: List<DesktopTrack>) {
        val idx = list.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        _queue.value = list
        _currentIndex.value = idx
        playTrack(track)
    }

    fun enqueue(track: DesktopTrack) {
        _queue.value = _queue.value + track
        _statusMessage.value = "Added \"${track.title}\" to queue"
    }

    fun playRadio(stationQuery: String) {
        scope.launch {
            _isLoading.value = true
            _statusMessage.value = "Tuning into $stationQuery…"
            val tracks =
                withContext(Dispatchers.IO) {
                    YouTube.search(stationQuery, YouTube.SearchFilter.FILTER_SONG, useAccountContext = false)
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

    private fun onTrackFinished() {
        val q = _queue.value
        if (q.isEmpty()) return
        if (_repeatMode.value == RepeatMode.ONE) {
            playTrack(q[_currentIndex.value.coerceIn(0, q.lastIndex)])
            return
        }
        playNext(allowAutoRadio = true)
    }

    fun playNext(allowAutoRadio: Boolean = false) {
        val q = _queue.value
        if (q.isEmpty()) return
        if (_shuffleEnabled.value && q.size > 1) {
            var next = Random.nextInt(q.size)
            if (next == _currentIndex.value) next = (next + 1) % q.size
            _currentIndex.value = next
            playTrack(q[next])
            return
        }
        if (_currentIndex.value < q.lastIndex) {
            _currentIndex.value += 1
            playTrack(q[_currentIndex.value])
        } else if (_repeatMode.value == RepeatMode.ALL) {
            _currentIndex.value = 0
            playTrack(q[0])
        } else if (allowAutoRadio && _autoRadioEnabled.value) {
            val seed = _currentTrack.value
            if (seed != null) {
                playRadio("${seed.artist} radio mix")
            }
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
        if (existingIdx >= 0) current.removeAt(existingIdx) else current.add(0, track)
        _likedTracks.value = current
        saveJson(likedFile, current)
    }

    private fun recordHistory(track: DesktopTrack) {
        val updated = (listOf(HistoryEntry(track)) + _history.value).take(200)
        _history.value = updated
        saveJson(historyFile, updated)
    }

    private fun playTrack(track: DesktopTrack) {
        _currentTrack.value = track
        _isLoading.value = true
        _statusMessage.value = "Streaming ${track.title}…"
        recordHistory(track)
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
        _lyricsProviderName.value = null
        _isLoadingLyrics.value = true
        scope.launch {
            val dur = if (track.durationSec > 0) track.durationSec else -1
            val found =
                withContext(Dispatchers.IO) {
                    runCatching {
                        SimpMusicLyrics.getLyrics(track.id, duration = track.durationSec.coerceAtLeast(0)).getOrNull()
                    }.getOrNull()?.takeIf { it.isNotBlank() }?.let { return@withContext "SimpMusic" to it }

                    runCatching {
                        LrcLib.getLyrics(track.title, track.artist, dur, track.album).getOrNull()
                    }.getOrNull()?.takeIf { it.isNotBlank() }?.let { return@withContext "LrcLib" to it }

                    runCatching {
                        KuGou.getLyrics(track.title, track.artist, dur).getOrNull()
                    }.getOrNull()?.takeIf { it.isNotBlank() }?.let { return@withContext "KuGou" to it }

                    runCatching {
                        BetterLyrics.getLyrics(track.title, track.artist, track.album, dur).getOrNull()
                    }.getOrNull()?.takeIf { it.isNotBlank() }?.let { return@withContext "BetterLyrics" to it }

                    null
                }
            if (found != null) {
                _lyricsProviderName.value = found.first
                _lyrics.value = parseLyrics(found.second)
            }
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
                if (artworkCache.size > 100) artworkCache.clear()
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

            val direct =
                allFormats.firstOrNull { !it.url.isNullOrBlank() && it.isAudio }?.url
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

    private fun parseLyrics(raw: String): List<LyricLine> {
        if (raw.contains("<tt", ignoreCase = true) || raw.contains("<p begin=", ignoreCase = true)) {
            val ttmlLines = parseTtml(raw)
            if (ttmlLines.isNotEmpty()) return ttmlLines
        }
        return parseLrc(raw)
    }

    private fun parseTtml(raw: String): List<LyricLine> {
        val pRegex = Regex("""<p[^>]*begin="([^"]+)"[^>]*>(.*?)</p>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
        val tagRegex = Regex("""<[^>]+>""")
        val lines = mutableListOf<LyricLine>()
        for (m in pRegex.findAll(raw)) {
            val timeMs = parseTtmlTime(m.groupValues[1]) ?: continue
            val text =
                m.groupValues[2]
                    .replace(tagRegex, "")
                    .replace("&amp;", "&")
                    .replace("&apos;", "'")
                    .replace("&quot;", "\"")
                    .replace("&lt;", "<")
                    .replace("&gt;", ">")
                    .replace(Regex("""\s+"""), " ")
                    .trim()
            if (text.isNotEmpty()) lines.add(LyricLine(timeMs, text))
        }
        return lines.sortedBy { it.timeMs }
    }

    private fun parseTtmlTime(s: String): Long? {
        val parts = s.trim().split(":")
        return runCatching {
            when (parts.size) {
                3 -> {
                    val h = parts[0].toDouble()
                    val m = parts[1].toDouble()
                    val sec = parts[2].toDouble()
                    ((h * 3600 + m * 60 + sec) * 1000).toLong()
                }
                2 -> ((parts[0].toDouble() * 60 + parts[1].toDouble()) * 1000).toLong()
                1 -> (parts[0].removeSuffix("s").toDouble() * 1000).toLong()
                else -> null
            }
        }.getOrNull()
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

    private inline fun <reified T> loadJson(file: File, fallback: T): T =
        runCatching {
            if (!file.exists()) return fallback
            json.decodeFromString<T>(file.readText())
        }.getOrElse { fallback }

    private inline fun <reified T> saveJson(file: File, value: T) {
        runCatching {
            file.parentFile?.mkdirs()
            file.writeText(json.encodeToString(value))
        }
    }

    fun release() {
        player.release()
    }
}
