package com.noescape.nekodeck.desktop

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.net.StandardProtocolFamily
import java.net.UnixDomainSocketAddress
import java.nio.ByteBuffer
import java.nio.channels.SocketChannel
import java.nio.charset.StandardCharsets
import java.util.concurrent.atomic.AtomicInteger

class MpvPlayer(
    private val scope: CoroutineScope,
    private val onTrackEnded: () -> Unit,
) {
    private val socketPath = "/tmp/nekodeck-mpv-${ProcessHandle.current().pid()}.sock"
    private var process: Process? = null
    private var pollJob: Job? = null
    private val requestId = AtomicInteger(1)
    private val json = Json { ignoreUnknownKeys = true }

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _positionMs = MutableStateFlow(0L)
    val positionMs: StateFlow<Long> = _positionMs.asStateFlow()

    private val _durationMs = MutableStateFlow(0L)
    val durationMs: StateFlow<Long> = _durationMs.asStateFlow()

    private val _volume = MutableStateFlow(0.85f)
    val volume: StateFlow<Float> = _volume.asStateFlow()

    private var lastObservedPos = 0.0
    private var hasActiveFile = false

    val isAvailable: Boolean by lazy {
        runCatching {
            ProcessBuilder("which", "mpv").start().waitFor() == 0
        }.getOrDefault(false)
    }

    fun start() {
        if (process?.isAlive == true) return
        File(socketPath).delete()
        val pb =
            ProcessBuilder(
                "mpv",
                "--no-video",
                "--idle=yes",
                "--ytdl=no",
                "--audio-display=no",
                "--no-terminal",
                "--force-window=no",
                "--input-ipc-server=$socketPath",
                "--volume=${(_volume.value * 100).toInt()}",
            )
        pb.redirectErrorStream(true)
        process = runCatching { pb.start() }.onFailure {
            System.err.println("[NekoDeck Desktop] Failed to start mpv: ${it.message}")
        }.getOrNull() ?: return

        pollJob?.cancel()
        pollJob =
            scope.launch(Dispatchers.IO) {
                repeat(30) {
                    if (File(socketPath).exists()) return@repeat
                    delay(80)
                }
                while (isActive && process?.isAlive == true) {
                    if (hasActiveFile) {
                        val pos = getProperty("time-pos")?.doubleOrNull
                        val dur = getProperty("duration")?.doubleOrNull
                        val paused = getProperty("pause")?.booleanOrNull
                        val eof = getProperty("eof-reached")?.booleanOrNull

                        if (pos != null && pos >= 0.0) {
                            _positionMs.value = (pos * 1000.0).toLong()
                            lastObservedPos = pos
                        }
                        if (dur != null && dur > 0.0) {
                            _durationMs.value = (dur * 1000.0).toLong()
                        }
                        if (paused != null) {
                            _isPlaying.value = !paused
                        }
                        if (eof == true && lastObservedPos > 1.0) {
                            hasActiveFile = false
                            _isPlaying.value = false
                            onTrackEnded()
                        }
                    }
                    delay(200)
                }
            }
    }

    fun playUrl(url: String, userAgent: String? = null) {
        start()
        scope.launch(Dispatchers.IO) {
            repeat(25) {
                if (File(socketPath).exists()) return@repeat
                delay(60)
            }
            if (!userAgent.isNullOrBlank()) {
                val safeUa = jsonEscape(userAgent)
                sendCommand("""{"command":["set_property","user-agent","$safeUa"],"request_id":${requestId.getAndIncrement()}}""")
            }
            val safeUrl = jsonEscape(url)
            val loadRes = sendCommand("""{"command":["loadfile","$safeUrl","replace"],"request_id":${requestId.getAndIncrement()}}""")
            if (loadRes?.contains("\"success\"") != true) {
                System.err.println("[NekoDeck Desktop] mpv loadfile response: $loadRes")
            }
            sendCommand("""{"command":["set_property","pause",false],"request_id":${requestId.getAndIncrement()}}""")
            sendCommand("""{"command":["set_property","volume",${(_volume.value * 100).toInt()}],"request_id":${requestId.getAndIncrement()}}""")
            hasActiveFile = true
            lastObservedPos = 0.0
            _positionMs.value = 0L
            _durationMs.value = 0L
            _isPlaying.value = true
        }
    }

    fun togglePlayPause() {
        val nextPause = _isPlaying.value
        _isPlaying.value = !nextPause
        scope.launch(Dispatchers.IO) {
            sendCommand("""{"command":["set_property","pause",$nextPause],"request_id":${requestId.getAndIncrement()}}""")
        }
    }

    fun seekTo(ms: Long) {
        val secs = (ms / 1000.0).coerceAtLeast(0.0)
        _positionMs.value = ms.coerceAtLeast(0L)
        scope.launch(Dispatchers.IO) {
            sendCommand("""{"command":["seek",$secs,"absolute"],"request_id":${requestId.getAndIncrement()}}""")
        }
    }

    fun setVolume(value: Float) {
        val clamped = value.coerceIn(0f, 1f)
        _volume.value = clamped
        scope.launch(Dispatchers.IO) {
            sendCommand("""{"command":["set_property","volume",${(clamped * 100).toInt()}],"request_id":${requestId.getAndIncrement()}}""")
        }
    }

    fun setAudioFilter(filter: String) {
        scope.launch(Dispatchers.IO) {
            if (filter.isBlank()) {
                sendCommand("""{"command":["set_property","af",""],"request_id":${requestId.getAndIncrement()}}""")
            } else {
                val safe = jsonEscape(filter)
                sendCommand("""{"command":["set_property","af","$safe"],"request_id":${requestId.getAndIncrement()}}""")
            }
        }
    }

    fun stop() {
        hasActiveFile = false
        _isPlaying.value = false
        _positionMs.value = 0L
        scope.launch(Dispatchers.IO) {
            sendCommand("""{"command":["stop"],"request_id":${requestId.getAndIncrement()}}""")
        }
    }

    fun release() {
        pollJob?.cancel()
        runCatching { sendCommand("""{"command":["quit"]}""") }
        process?.destroy()
        process = null
        File(socketPath).delete()
    }

    private fun getProperty(name: String): kotlinx.serialization.json.JsonPrimitive? {
        return runCatching {
            val raw = sendCommand("""{"command":["get_property","$name"],"request_id":${requestId.getAndIncrement()}}""")
                ?: return null
            val obj = json.parseToJsonElement(raw) as? JsonObject ?: return null
            val data = obj["data"]
            if (data == null || data is JsonNull) null else data.jsonPrimitive
        }.getOrNull()
    }

    private fun sendCommand(payload: String): String? {
        return runCatching {
            if (!File(socketPath).exists()) return null
            val address = UnixDomainSocketAddress.of(socketPath)
            SocketChannel.open(StandardProtocolFamily.UNIX).use { channel ->
                channel.connect(address)
                val out = ByteBuffer.wrap("$payload\n".toByteArray(StandardCharsets.UTF_8))
                while (out.hasRemaining()) channel.write(out)

                val buf = ByteBuffer.allocate(4096)
                val read = channel.read(buf)
                if (read <= 0) return null
                buf.flip()
                val text = StandardCharsets.UTF_8.decode(buf).toString()
                text.lineSequence().firstOrNull { it.contains("\"error\"") }
            }
        }.getOrNull()
    }

    private fun jsonEscape(value: String): String =
        value.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r")
}
