package com.zx.downloader

import android.Manifest
import android.annotation.SuppressLint
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import kotlinx.coroutines.delay
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume

// Monochrome dark palette matching ZX Grade
private val BgRoot = Color(0xFF111113)
private val BgSurface = Color(0xFF1A1A1E)
private val BgChip = Color(0xFF232329)
private val BorderLine = Color(0xFF2E2E36)
private val TextInk = Color(0xFFF3F3F5)
private val TextMuted = Color(0xFF9A9AA6)
private val AccentWhite = Color(0xFFFFFFFF)
private val AccentOk = Color(0xFF6BCB77)
private val AccentWarn = Color(0xFFE0B45D)
private val AccentErr = Color(0xFFE05D5D)

private const val PREFS_NAME = "zx_downloader_prefs"
private const val KEY_AUTO_UPDATE = "auto_update_interval"
private const val KEY_LAST_UPDATE = "last_update_ms"
private const val KEY_USE_ARIA2 = "use_aria2"
private const val KEY_EMBED_THUMB = "embed_thumb"
private const val KEY_HISTORY = "download_history"
private const val COOKIES_FILENAME = "cookies.txt"

private const val VERSION_LABEL = "v0.5.0-alpha"
private const val DEVELOPER_LABEL = "Developer by zx-image"

// Preview caps to protect data quota
private const val AUTO_PLAY_MAX_SECONDS = 300L // 5 minutes
private const val LONG_CLIP_PREVIEW_MS = 30_000L // 30 seconds clip for videos > 5 min

enum class DownloadMode(val label: String) {
    VIDEO("Video (MP4)"),
    AUDIO("Audio (MP3/M4A)")
}

data class VideoQualityOption(val id: String, val label: String, val selector: String)

private val DEFAULT_VIDEO_QUALITIES = listOf(
    VideoQualityOption("best", "Terbaik", "bestvideo+bestaudio/best"),
    VideoQualityOption("4320", "8K", "bestvideo[height<=4320]+bestaudio/best[height<=4320]/best"),
    VideoQualityOption("2160", "4K", "bestvideo[height<=2160]+bestaudio/best[height<=2160]/best"),
    VideoQualityOption("1440", "2K", "bestvideo[height<=1440]+bestaudio/best[height<=1440]/best"),
    VideoQualityOption("1080", "1080p", "bestvideo[height<=1080]+bestaudio/best[height<=1080]/best"),
    VideoQualityOption("720", "720p", "bestvideo[height<=720]+bestaudio/best[height<=720]/best"),
    VideoQualityOption("480", "480p", "bestvideo[height<=480]+bestaudio/best[height<=480]/best")
)

enum class AudioQuality(val label: String, val ext: String) {
    MP3("MP3", "mp3"),
    M4A("M4A", "m4a")
}

enum class UpdateInterval(val label: String, val millis: Long) {
    OFF("Nonaktif", -1L),
    DAILY("Harian", 24L * 60L * 60L * 1000L),
    WEEKLY("Mingguan", 7L * 24L * 60L * 60L * 1000L),
    MONTHLY("Bulanan", 30L * 24L * 60L * 60L * 1000L)
}

data class HistoryItem(
    val id: String,
    val url: String,
    val label: String,
    val status: String,
    val timestamp: String
)

data class MediaPreview(
    val sourceUrl: String,
    val platform: String,
    val title: String,
    val uploader: String,
    val durationSec: Long,
    val videoWidth: Int,
    val videoHeight: Int,
    val maxFps: Int,
    val hasHdr: Boolean,
    val videoExts: List<String>,
    val audioExts: List<String>,
    val thumbnailUrl: String?,
    val previewStreamUrl: String?,
    val previewHeight: Int,
    val httpHeaders: Map<String, String>,
    val availableQualities: List<VideoQualityOption>,
    val directSniffed: Boolean = false
) {
    val aspectRatio: Float
        get() = if (videoWidth > 0 && videoHeight > 0) {
            (videoWidth.toFloat() / videoHeight.toFloat()).coerceIn(9f / 16f, 21f / 9f)
        } else {
            16f / 9f
        }

    val isVertical: Boolean
        get() = videoWidth > 0 && videoHeight > 0 && videoHeight > videoWidth
}

class MainActivity : ComponentActivity() {
    private val sharedUrlState = mutableStateOf("")

    private val storagePermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestLegacyPermsIfNeeded()
        handleIncomingIntent(intent)

        val app = application as ZxDownloaderApp
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    background = BgRoot,
                    surface = BgSurface,
                    primary = AccentWhite,
                    onPrimary = BgRoot,
                    onBackground = TextInk,
                    onSurface = TextInk
                )
            ) {
                Surface(modifier = Modifier.fillMaxSize(), color = BgRoot) {
                    var showSplash by remember { mutableStateOf(true) }
                    Box(modifier = Modifier.fillMaxSize()) {
                        ZxDownloaderScreen(
                            app = app,
                            incomingUrl = sharedUrlState.value,
                            onIncomingConsumed = { sharedUrlState.value = "" }
                        )
                        AnimatedVisibility(
                            visible = showSplash,
                            exit = fadeOut(animationSpec = tween(durationMillis = 360))
                        ) {
                            AnimatedSplashOverlay(onFinished = { showSplash = false })
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val raw = intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
            val url = Regex("https?://\\S+").find(raw)?.value ?: raw.trim()
            if (url.isNotBlank()) {
                sharedUrlState.value = url
            }
        }
    }

    private fun requestLegacyPermsIfNeeded() {
        val perms = mutableListOf<String>()
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED
            ) {
                perms.add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                perms.add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        if (perms.isNotEmpty()) {
            storagePermLauncher.launch(perms.toTypedArray())
        }
    }
}

@Composable
private fun ZxDownloaderScreen(
    app: ZxDownloaderApp,
    incomingUrl: String,
    onIncomingConsumed: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val engineState by app.engineState.collectAsState()
    val prefs = remember { context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }
    val cookiesFile = remember { File(context.filesDir, COOKIES_FILENAME) }

    var urlInput by remember { mutableStateOf("") }
    var mode by remember { mutableStateOf(DownloadMode.VIDEO) }
    var qualityOptions by remember { mutableStateOf(DEFAULT_VIDEO_QUALITIES) }
    var selectedQuality by remember { mutableStateOf(DEFAULT_VIDEO_QUALITIES.first()) }
    var audioQuality by remember { mutableStateOf(AudioQuality.MP3) }

    var isFetchingPreview by remember { mutableStateOf(false) }
    var preview by remember { mutableStateOf<MediaPreview?>(null) }
    var isClipPlaying by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(true) }
    var previewError by remember { mutableStateOf<String?>(null) }
    var showIgFallbackButton by remember { mutableStateOf(false) }
    var isCachingPreview by remember { mutableStateOf(false) }
    var cachedPreviewPath by remember { mutableStateOf<String?>(null) }

    var isDownloading by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    var statusText by remember { mutableStateOf("Tempel tautan untuk preview & unduh") }
    var currentProcessId by remember { mutableStateOf<String?>(null) }

    var showSettings by remember { mutableStateOf(false) }
    var showIgWarningDialog by remember { mutableStateOf(false) }
    var showIgLoginWebView by remember { mutableStateOf(false) }
    var isUpdating by remember { mutableStateOf(false) }
    var updateStatus by remember { mutableStateOf("") }
    var updateInterval by remember {
        mutableStateOf(
            runCatching {
                UpdateInterval.valueOf(prefs.getString(KEY_AUTO_UPDATE, UpdateInterval.DAILY.name)!!)
            }.getOrDefault(UpdateInterval.DAILY)
        )
    }
    var useAria2 by remember { mutableStateOf(prefs.getBoolean(KEY_USE_ARIA2, false)) }
    var embedThumb by remember { mutableStateOf(prefs.getBoolean(KEY_EMBED_THUMB, true)) }
    var cookiesVersion by remember { mutableStateOf(0) }
    val cookiesStatus = remember(cookiesVersion) { formatCookiesStatus(cookiesFile) }
    val hasCookies = remember(cookiesVersion) { cookiesFile.exists() && cookiesFile.length() > 0L }

    val history = remember { mutableStateListOf<HistoryItem>().apply { addAll(loadHistory(prefs)) } }

    val cookiesPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    cookiesFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                } ?: error("Tidak bisa membaca file")
                cookiesVersion++
                Toast.makeText(context, "cookies.txt berhasil diimpor", Toast.LENGTH_SHORT).show()
            }.onFailure { err ->
                Toast.makeText(context, "Gagal impor cookies: ${err.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun pushHistory(url: String, label: String, status: String) {
        val ts = SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(Date())
        history.add(0, HistoryItem(UUID.randomUUID().toString(), url, label, status, ts))
        if (history.size > 30) history.removeAt(history.lastIndex)
        saveHistory(prefs, history)
    }

    fun isInstagramUrl(url: String): Boolean {
        val lower = url.lowercase(Locale.ROOT)
        return lower.contains("instagram.com") || lower.contains("instagr.am")
    }

    fun isAuthFailure(raw: String?): Boolean {
        val msg = raw.orEmpty()
        return msg.contains("empty media response", ignoreCase = true) ||
            msg.contains("login required", ignoreCase = true) ||
            msg.contains("rate-limit", ignoreCase = true) ||
            msg.contains("requested content is not available", ignoreCase = true)
    }

    fun friendlyErrorMessage(raw: String?): String {
        val msg = raw.orEmpty()
        if (isAuthFailure(msg)) {
            return "Akses ditolak Instagram. Coba Hubungkan Akun IG di Pengaturan (tanpa file manual)."
        }
        return msg.take(120).ifBlank { "Gagal memproses tautan" }
    }

    fun runYtDlpUpdate(silent: Boolean) {
        if (isUpdating) return
        isUpdating = true
        if (!silent) updateStatus = "Memeriksa pembaruan yt-dlp..."
        scope.launch {
            val resultText = withContext(Dispatchers.IO) {
                try {
                    val status = YoutubeDL.getInstance().updateYoutubeDL(
                        context,
                        YoutubeDL.UpdateChannel._STABLE
                    )
                    prefs.edit().putLong(KEY_LAST_UPDATE, System.currentTimeMillis()).apply()
                    app.refreshVersion()
                    when (status) {
                        YoutubeDL.UpdateStatus.DONE -> "yt-dlp berhasil diperbarui"
                        YoutubeDL.UpdateStatus.ALREADY_UP_TO_DATE -> "yt-dlp sudah versi terbaru"
                        else -> "Status update: ${status?.name ?: "selesai"}"
                    }
                } catch (e: Throwable) {
                    "Gagal update yt-dlp: ${e.message}"
                }
            }
            isUpdating = false
            updateStatus = resultText
            if (!silent) {
                Toast.makeText(context, resultText, Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun fetchPreview(rawUrl: String) {
        val cleanUrl = rawUrl.trim()
        if (cleanUrl.isBlank() || (!cleanUrl.startsWith("http://") && !cleanUrl.startsWith("https://"))) {
            statusText = "Masukkan tautan valid (diawali http/https)"
            return
        }
        if (engineState !is EngineState.Ready) {
            statusText = "Engine masih disiapkan, tunggu sebentar..."
            return
        }
        if (isFetchingPreview) return

        isFetchingPreview = true
        isClipPlaying = false
        previewError = null
        showIgFallbackButton = false
        preview = null
        cachedPreviewPath = null
        isCachingPreview = false
        runCatching { File(context.cacheDir, "zx_preview_cache.mp4").delete() }
        statusText = "Mengambil info & preview..."

        scope.launch {
            val res = withContext(Dispatchers.IO) {
                try {
                    val req = YoutubeDLRequest(cleanUrl).apply {
                        addOption("-J")
                        addOption("--no-playlist")
                        addOption("--no-warnings")
                        if (cookiesFile.exists() && cookiesFile.length() > 0L) {
                            addOption("--cookies", cookiesFile.absolutePath)
                        }
                    }
                    val response = YoutubeDL.getInstance().execute(req)
                    val out = response.out.trim()
                    if (out.isBlank()) error("Respons info kosong")
                    Result.success(parseMediaPreview(cleanUrl, out))
                } catch (e: Throwable) {
                    Result.failure(e)
                }
            }

            if (res.isSuccess) {
                val info = res.getOrThrow()
                isFetchingPreview = false
                preview = info
                qualityOptions = info.availableQualities
                selectedQuality = info.availableQualities.first()
                isClipPlaying = (info.durationSec == 0L || info.durationSec <= AUTO_PLAY_MAX_SECONDS) &&
                    info.previewStreamUrl != null
                statusText = if (info.durationSec > AUTO_PLAY_MAX_SECONDS) {
                    "Video panjang (${formatDuration(info.durationSec)}) · ketuk putar cuplikan 30 dtk"
                } else {
                    "Preview siap · pilih resolusi lalu download"
                }
            } else {
                val errMsg = res.exceptionOrNull()?.message
                // Automatic Hidden WebView Sniffer fallback for Instagram (no login needed)
                if (isInstagramUrl(cleanUrl)) {
                    statusText = "Mencoba jalur cadangan Instagram (tanpa login)..."
                    val sniffedUrl = sniffInstagramVideoUrl(context, cleanUrl)
                    isFetchingPreview = false
                    if (!sniffedUrl.isNullOrBlank()) {
                        val fallbackPreview = MediaPreview(
                            sourceUrl = cleanUrl,
                            platform = "Instagram (WebView)",
                            title = "Video Instagram",
                            uploader = "instagram.com",
                            durationSec = 0L,
                            videoWidth = 720,
                            videoHeight = 1280,
                            maxFps = 0,
                            hasHdr = false,
                            videoExts = listOf("MP4"),
                            audioExts = listOf("M4A"),
                            thumbnailUrl = null,
                            previewStreamUrl = sniffedUrl,
                            previewHeight = 720,
                            httpHeaders = mapOf(
                                "User-Agent" to DEFAULT_MOBILE_UA,
                                "Referer" to "https://www.instagram.com/"
                            ),
                            availableQualities = listOf(
                                VideoQualityOption("best", "Terbaik", "direct")
                            ),
                            directSniffed = true
                        )
                        preview = fallbackPreview
                        qualityOptions = fallbackPreview.availableQualities
                        selectedQuality = fallbackPreview.availableQualities.first()
                        isClipPlaying = true
                        statusText = "Berhasil lewat jalur cadangan IG · siap preview & download"
                        return@launch
                    }
                    showIgFallbackButton = true
                } else {
                    isFetchingPreview = false
                }
                val friendly = friendlyErrorMessage(errMsg)
                previewError = friendly
                statusText = "Gagal cek preview: $friendly"
            }
        }
    }

    LaunchedEffect(incomingUrl) {
        if (incomingUrl.isNotBlank()) {
            urlInput = incomingUrl
            onIncomingConsumed()
            if (engineState is EngineState.Ready) {
                fetchPreview(incomingUrl)
            } else {
                statusText = "Tautan siap — tekan Preview saat engine siap"
            }
        }
    }

    LaunchedEffect(engineState) {
        if (engineState is EngineState.Ready && updateInterval.millis > 0L) {
            val last = prefs.getLong(KEY_LAST_UPDATE, 0L)
            val elapsed = System.currentTimeMillis() - last
            if (elapsed >= updateInterval.millis) {
                runYtDlpUpdate(silent = true)
            }
        }
    }

    fun startDownload() {
        val cleanUrl = urlInput.trim()
        if (cleanUrl.isBlank() || (!cleanUrl.startsWith("http://") && !cleanUrl.startsWith("https://"))) {
            statusText = "Masukkan tautan valid (diawali http/https)"
            return
        }
        if (engineState !is EngineState.Ready && preview?.directSniffed != true) {
            statusText = "Engine masih disiapkan, tunggu sebentar..."
            return
        }
        if (isDownloading) return

        isClipPlaying = false

        val pid = "zx_${System.currentTimeMillis()}"
        currentProcessId = pid
        isDownloading = true
        progress = 0f
        statusText = "Menganalisis tautan..."

        val formatLabel = if (mode == DownloadMode.VIDEO) {
            "MP4 ${selectedQuality.label}"
        } else {
            audioQuality.label
        }

        val currentPreview = preview
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                try {
                    val outDir = File(
                        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                        "ZXDownloader"
                    )
                    if (!outDir.exists()) outDir.mkdirs()

                    // Direct download path if sniffed via Hidden WebView Sniffer
                    if (mode == DownloadMode.VIDEO &&
                        currentPreview?.directSniffed == true &&
                        currentPreview.sourceUrl == cleanUrl &&
                        !currentPreview.previewStreamUrl.isNullOrBlank()
                    ) {
                        val destFile = File(outDir, "IG_${System.currentTimeMillis()}.mp4")
                        downloadDirectFile(
                            urlString = currentPreview.previewStreamUrl,
                            headers = currentPreview.httpHeaders,
                            dest = destFile
                        ) { p ->
                            progress = p
                            statusText = "Mengunduh ${(p * 100).toInt()}% (jalur langsung IG)"
                        }
                        MediaScannerConnection.scanFile(context, arrayOf(destFile.absolutePath), null, null)
                        return@withContext Result.success("Selesai tersimpan di Download/ZXDownloader")
                    }

                    val request = YoutubeDLRequest(cleanUrl).apply {
                        addOption("--no-mtime")
                        addOption("--no-playlist")
                        addOption("-o", "${outDir.absolutePath}/%(title).80s [%(id)s].%(ext)s")
                        if (cookiesFile.exists() && cookiesFile.length() > 0L) {
                            addOption("--cookies", cookiesFile.absolutePath)
                        }
                        if (useAria2) {
                            addOption("--downloader", "libaria2c.so")
                            addOption("--external-downloader-args", "aria2c:--summary-interval=1")
                        }
                        if (mode == DownloadMode.VIDEO) {
                            addOption("-f", selectedQuality.selector)
                            addOption("--merge-output-format", "mp4")
                        } else {
                            addOption("-x")
                            addOption("--audio-format", audioQuality.ext)
                            addOption("--audio-quality", "0")
                            if (embedThumb) {
                                addOption("--embed-thumbnail")
                                addOption("--add-metadata")
                            }
                        }
                    }

                    YoutubeDL.getInstance().execute(request, pid) { p, etaSeconds, line ->
                        if (p >= 0f) progress = (p / 100f).coerceIn(0f, 1f)
                        val etaText = if (etaSeconds > 0) " · sisa ${etaSeconds}d" else ""
                        statusText = when {
                            p > 0f -> "Mengunduh ${p.toInt()}%$etaText"
                            line.isNotBlank() -> line.take(64)
                            else -> "Memproses..."
                        }
                    }

                    val files = outDir.listFiles()?.map { it.absolutePath }?.toTypedArray()
                    if (!files.isNullOrEmpty()) {
                        MediaScannerConnection.scanFile(context, files, null, null)
                    }

                    Result.success("Selesai tersimpan di Download/ZXDownloader")
                } catch (e: Throwable) {
                    val msg = e.message ?: "Gagal mengunduh"
                    if (msg.contains("cancel", ignoreCase = true) || msg.contains("destroy", ignoreCase = true)) {
                        Result.failure(Exception("Dibatalkan"))
                    } else {
                        Result.failure(e)
                    }
                }
            }

            isDownloading = false
            currentProcessId = null
            result.onSuccess { msg ->
                progress = 1f
                statusText = msg
                showIgFallbackButton = false
                pushHistory(cleanUrl, formatLabel, "Selesai")
                Toast.makeText(context, "Download selesai", Toast.LENGTH_SHORT).show()
            }.onFailure { err ->
                val isCancel = err.message == "Dibatalkan"
                if (!isCancel && isInstagramUrl(cleanUrl) && isAuthFailure(err.message)) {
                    showIgFallbackButton = true
                }
                statusText = if (isCancel) "Unduhan dibatalkan" else "Gagal: ${friendlyErrorMessage(err.message)}"
                pushHistory(cleanUrl, formatLabel, if (isCancel) "Batal" else "Gagal")
            }
        }
    }

    fun cancelDownload() {
        val pid = currentProcessId ?: return
        runCatching { YoutubeDL.getInstance().destroyProcessById(pid) }
        statusText = "Membatalkan unduhan..."
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 16.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.zx_logo),
                    contentDescription = "ZX Logo",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(8.dp))
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = "ZX Downloader",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.2.sp,
                        color = TextInk
                    )
                    Text(
                        text = "$VERSION_LABEL · $DEVELOPER_LABEL",
                        fontSize = 10.sp,
                        color = TextMuted,
                        letterSpacing = 0.1.sp
                    )
                }
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(BgChip)
                    .border(1.dp, BorderLine, RoundedCornerShape(10.dp))
                    .clickable { showSettings = true }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text("Pengaturan", fontSize = 12.sp, color = TextInk)
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Engine status pill
        val (dotColor, engineLabel) = when (val st = engineState) {
            is EngineState.Initializing -> AccentWarn to "Menyiapkan yt-dlp lokal..."
            is EngineState.Ready -> AccentOk to "Engine siap · yt-dlp ${st.ytdlpVersion}"
            is EngineState.Error -> AccentErr to "Error engine: ${st.message.take(40)}"
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(BgSurface)
                .border(1.dp, BorderLine, RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(dotColor)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    engineLabel,
                    fontSize = 12.sp,
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (isUpdating) {
                Text("Updating...", fontSize = 11.sp, color = TextInk)
            } else if (hasCookies) {
                Text("Cookies ON", fontSize = 10.sp, color = AccentOk, fontWeight = FontWeight.Medium)
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // URL Input
        OutlinedTextField(
            value = urlInput,
            onValueChange = { urlInput = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = {
                Text(
                    "Tempel link YouTube, IG, TikTok, FB, atau X...",
                    fontSize = 13.sp,
                    color = TextMuted
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = BgSurface,
                unfocusedContainerColor = BgSurface,
                focusedBorderColor = AccentWhite,
                unfocusedBorderColor = BorderLine,
                focusedTextColor = TextInk,
                unfocusedTextColor = TextInk,
                cursorColor = AccentWhite
            )
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    val clip = cm.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                    if (clip.isNotBlank()) {
                        urlInput = clip.trim()
                        fetchPreview(urlInput)
                    }
                },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text("Tempel", fontSize = 12.sp, color = TextInk)
            }
            OutlinedButton(
                onClick = { fetchPreview(urlInput) },
                enabled = !isFetchingPreview && engineState is EngineState.Ready,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(if (isFetchingPreview) "Cek..." else "Preview", fontSize = 12.sp, color = TextInk)
            }
            OutlinedButton(
                onClick = {
                    urlInput = ""
                    preview = null
                    isClipPlaying = false
                    previewError = null
                    showIgFallbackButton = false
                    cachedPreviewPath = null
                    isCachingPreview = false
                    runCatching { File(context.cacheDir, "zx_preview_cache.mp4").delete() }
                    qualityOptions = DEFAULT_VIDEO_QUALITIES
                    selectedQuality = DEFAULT_VIDEO_QUALITIES.first()
                    progress = 0f
                    statusText = "Siap"
                },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text("Hapus", fontSize = 12.sp, color = TextMuted)
            }
        }

        // Quick Instagram login CTA if IG blocked without cookies
        if (showIgFallbackButton && !hasCookies) {
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = { showIgWarningDialog = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    "Tetap Download (Login Instagram)",
                    fontSize = 12.sp,
                    color = AccentWarn,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Live Video / Thumbnail Preview Card
        if (isFetchingPreview) {
            Spacer(modifier = Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(BgSurface)
                    .border(1.dp, BorderLine, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(statusText, fontSize = 12.sp, color = TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        modifier = Modifier
                            .width(140.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp)),
                        color = AccentWhite,
                        trackColor = BgChip
                    )
                }
            }
        } else if (preview != null) {
            val info = preview!!
            val isLongVideo = info.durationSec > AUTO_PLAY_MAX_SECONDS
            Spacer(modifier = Modifier.height(14.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(BgSurface)
                    .border(1.dp, BorderLine, RoundedCornerShape(12.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.Black),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .then(
                                if (info.isVertical) {
                                    Modifier
                                        .heightIn(max = 380.dp)
                                        .aspectRatio(info.aspectRatio)
                                } else {
                                    Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(info.aspectRatio)
                                }
                            )
                            .background(Color.Black)
                    ) {
                        val activePreviewUri = cachedPreviewPath?.let { Uri.fromFile(File(it)).toString() } ?: info.previewStreamUrl
                        val usingLocalCache = cachedPreviewPath != null
                        if (isClipPlaying && activePreviewUri != null) {
                            LoopingVideoPreview(
                                streamUrl = activePreviewUri,
                                headers = if (usingLocalCache) emptyMap() else info.httpHeaders,
                                clipTo30s = isLongVideo && !usingLocalCache,
                                muted = isMuted,
                                onPlaybackError = { errDetail ->
                                    val isYt = info.sourceUrl.contains("youtube.com", ignoreCase = true) ||
                                        info.sourceUrl.contains("youtu.be", ignoreCase = true)
                                    val maxCacheDur = if (isYt) 180L else 90L
                                    val canCacheFallback = !usingLocalCache &&
                                        !info.directSniffed &&
                                        info.durationSec in 1L..maxCacheDur &&
                                        !isCachingPreview
                                    if (canCacheFallback) {
                                        isCachingPreview = true
                                        previewError = if (isYt) {
                                            "Memuat preview lokal YouTube 1080p sementara..."
                                        } else {
                                            "Streaming ditolak ($errDetail) · memuat preview lokal sementara..."
                                        }
                                        scope.launch {
                                            val cacheFile = File(context.cacheDir, "zx_preview_cache.mp4")
                                            val ok = withContext(Dispatchers.IO) {
                                                runCatching {
                                                    if (cacheFile.exists()) cacheFile.delete()
                                                    val fmtSelector = if (isYt) {
                                                        "bestvideo[height<=1080]+bestaudio/best[height<=1080]/best"
                                                    } else {
                                                        "best[height<=1080][ext=mp4]/best[ext=mp4]/best"
                                                    }
                                                    val req = YoutubeDLRequest(info.sourceUrl).apply {
                                                        addOption("--no-playlist")
                                                        addOption("--no-mtime")
                                                        addOption("-f", fmtSelector)
                                                        addOption("--merge-output-format", "mp4")
                                                        addOption("-o", cacheFile.absolutePath)
                                                        if (cookiesFile.exists() && cookiesFile.length() > 0L) {
                                                            addOption("--cookies", cookiesFile.absolutePath)
                                                        }
                                                    }
                                                    YoutubeDL.getInstance().execute(req)
                                                    cacheFile.exists() && cacheFile.length() > 1024L
                                                }.getOrDefault(false)
                                            }
                                            isCachingPreview = false
                                            if (ok && preview?.sourceUrl == info.sourceUrl) {
                                                cachedPreviewPath = cacheFile.absolutePath
                                                isClipPlaying = true
                                                previewError = "Preview lokal sementara aktif (otomatis terhapus)"
                                            } else {
                                                isClipPlaying = false
                                                previewError = "Preview gagal: $errDetail"
                                            }
                                        }
                                    } else {
                                        isClipPlaying = false
                                        previewError = "Preview gagal: $errDetail"
                                    }
                                }
                            )
                        } else if (!info.thumbnailUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = info.thumbnailUrl,
                                contentDescription = "Thumbnail",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text("Preview tidak tersedia", fontSize = 12.sp, color = TextMuted)
                            }
                        }

                        // Bottom-left badge
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(8.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xCC000000))
                                .padding(horizontal = 7.dp, vertical = 3.dp)
                        ) {
                            val durLabel = if (info.durationSec > 0L) formatDuration(info.durationSec) else ""
                            val badge = when {
                                isClipPlaying && isLongVideo -> "Cuplikan 30 dtk · $durLabel"
                                isClipPlaying && info.previewHeight > 0 -> "Loop ${info.previewHeight}p" + if (durLabel.isNotBlank()) " · $durLabel" else ""
                                durLabel.isNotBlank() -> durLabel
                                else -> if (info.isVertical) "9:16" else "16:9"
                            }
                            Text(badge, fontSize = 10.sp, color = AccentWhite)
                        }

                        // Top-right mute/play controls
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (isClipPlaying) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color(0xCC000000))
                                        .clickable { isMuted = !isMuted }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        if (isMuted) "Mute" else "Suara ON",
                                        fontSize = 10.sp,
                                        color = AccentWhite
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color(0xCC000000))
                                        .clickable { isClipPlaying = false }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text("Stop", fontSize = 10.sp, color = AccentWhite)
                                }
                            } else if (info.previewStreamUrl != null) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color(0xCC000000))
                                        .clickable { isClipPlaying = true }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        if (isLongVideo) "Putar Cuplikan (30 dtk)" else "Putar Preview",
                                        fontSize = 10.sp,
                                        color = AccentWhite
                                    )
                                }
                            }
                        }
                    }
                }

                // Title & Format Info Panel
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = info.title,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextInk,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (info.uploader.isNotBlank() || info.platform.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        val meta = listOfNotNull(
                            info.platform.takeIf { it.isNotBlank() },
                            info.uploader.takeIf { it.isNotBlank() }
                        ).joinToString(" · ")
                        Text(
                            text = meta,
                            fontSize = 11.sp,
                            color = TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (info.videoWidth > 0 && info.videoHeight > 0) {
                            InfoTag("${info.videoWidth}×${info.videoHeight}")
                        }
                        if (info.hasHdr) {
                            InfoTag("HDR", highlight = true)
                        }
                        if (info.maxFps >= 50) {
                            InfoTag("${info.maxFps}fps", highlight = info.maxFps >= 100)
                        }
                        if (info.videoExts.isNotEmpty()) {
                            InfoTag("Video: ${info.videoExts.joinToString("/")}")
                        }
                        if (info.audioExts.isNotEmpty()) {
                            InfoTag("Audio: ${info.audioExts.joinToString("/")}")
                        }
                    }

                    if (!previewError.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(previewError!!, fontSize = 10.sp, color = AccentWarn)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Mode selector
        Text("Format", fontSize = 12.sp, color = TextMuted, fontWeight = FontWeight.Medium)
        Spacer(modifier = Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DownloadMode.entries.forEach { item ->
                val selected = mode == item
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) AccentWhite else BgChip)
                        .border(1.dp, if (selected) AccentWhite else BorderLine, RoundedCornerShape(10.dp))
                        .clickable { mode = item }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        item.label,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (selected) BgRoot else TextInk
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Quality chips
        Text("Kualitas", fontSize = 12.sp, color = TextMuted, fontWeight = FontWeight.Medium)
        Spacer(modifier = Modifier.height(6.dp))
        if (mode == DownloadMode.VIDEO) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                qualityOptions.forEach { q ->
                    val selected = selectedQuality.id == q.id
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) AccentWhite else BgChip)
                            .border(1.dp, if (selected) AccentWhite else BorderLine, RoundedCornerShape(10.dp))
                            .clickable { selectedQuality = q }
                            .padding(horizontal = 16.dp, vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            q.label,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (selected) BgRoot else TextInk
                        )
                    }
                }
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AudioQuality.entries.forEach { q ->
                    val selected = audioQuality == q
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) AccentWhite else BgChip)
                            .border(1.dp, if (selected) AccentWhite else BorderLine, RoundedCornerShape(10.dp))
                            .clickable { audioQuality = q }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            q.label,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (selected) BgRoot else TextInk
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Download / Cancel button
        if (!isDownloading) {
            Button(
                onClick = { startDownload() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AccentWhite,
                    contentColor = BgRoot
                )
            ) {
                Text("Download Sekarang", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
        } else {
            OutlinedButton(
                onClick = { cancelDownload() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Batalkan Unduhan", fontSize = 14.sp, color = AccentErr, fontWeight = FontWeight.SemiBold)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = AccentWhite,
            trackColor = BgChip
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = statusText,
            fontSize = 12.sp,
            color = TextMuted,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            "Riwayat Terbaru",
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = TextInk
        )
        Spacer(modifier = Modifier.height(8.dp))

        if (history.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(BgSurface)
                    .border(1.dp, BorderLine, RoundedCornerShape(12.dp))
                    .padding(18.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("Belum ada unduhan", fontSize = 12.sp, color = TextMuted)
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                history.forEach { item ->
                    val statusColor = when (item.status) {
                        "Selesai" -> AccentOk
                        "Gagal" -> AccentErr
                        else -> TextMuted
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(BgSurface)
                            .border(1.dp, BorderLine, RoundedCornerShape(10.dp))
                            .clickable {
                                urlInput = item.url
                                fetchPreview(item.url)
                            }
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.url,
                                fontSize = 12.sp,
                                color = TextInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${item.label} · ${item.timestamp}",
                                fontSize = 11.sp,
                                color = TextMuted
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = item.status,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = statusColor
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }

    if (showSettings) {
        Dialog(onDismissRequest = { showSettings = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(BgSurface)
                    .border(1.dp, BorderLine, RoundedCornerShape(16.dp))
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp)
            ) {
                Text("Pengaturan", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = TextInk)
                Spacer(modifier = Modifier.height(12.dp))

                Text("Auto-Update yt-dlp", fontSize = 12.sp, color = TextMuted)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    UpdateInterval.entries.forEach { iv ->
                        val sel = updateInterval == iv
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (sel) AccentWhite else BgChip)
                                .clickable {
                                    updateInterval = iv
                                    prefs.edit().putString(KEY_AUTO_UPDATE, iv.name).apply()
                                }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                iv.label,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (sel) BgRoot else TextInk
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = { runYtDlpUpdate(silent = false) },
                    enabled = !isUpdating && engineState is EngineState.Ready,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentWhite, contentColor = BgRoot)
                ) {
                    Text(
                        if (isUpdating) "Memperbarui..." else "Update yt-dlp Sekarang",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (updateStatus.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(updateStatus, fontSize = 11.sp, color = TextMuted)
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Instagram Login & Cookies section
                Text("Instagram (Opsional)", fontSize = 12.sp, color = TextMuted)
                Spacer(modifier = Modifier.height(4.dp))
                Text(cookiesStatus, fontSize = 11.sp, color = if (hasCookies) AccentOk else TextMuted)
                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = {
                        showSettings = false
                        showIgWarningDialog = true
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BgChip, contentColor = TextInk)
                ) {
                    Text(
                        if (hasCookies) "Perbarui Sesi Login IG" else "Hubungkan Akun IG",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { cookiesPickerLauncher.launch(arrayOf("text/*", "*/*")) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Impor cookies.txt", fontSize = 11.sp, color = TextInk)
                    }
                    if (hasCookies) {
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    cookiesFile.delete()
                                    CookieManager.getInstance().removeAllCookies(null)
                                    CookieManager.getInstance().flush()
                                }
                                cookiesVersion++
                                Toast.makeText(context, "Sesi & cookies dihapus", Toast.LENGTH_SHORT).show()
                            },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Hapus", fontSize = 11.sp, color = AccentErr)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Gunakan aria2c", fontSize = 13.sp, color = TextInk)
                        Text("Multi-koneksi biar lebih cepat", fontSize = 11.sp, color = TextMuted)
                    }
                    Switch(
                        checked = useAria2,
                        onCheckedChange = {
                            useAria2 = it
                            prefs.edit().putBoolean(KEY_USE_ARIA2, it).apply()
                        },
                        colors = SwitchDefaults.colors(checkedTrackColor = AccentOk)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Sertakan Thumbnail", fontSize = 13.sp, color = TextInk)
                        Text("Untuk unduhan audio MP3/M4A", fontSize = 11.sp, color = TextMuted)
                    }
                    Switch(
                        checked = embedThumb,
                        onCheckedChange = {
                            embedThumb = it
                            prefs.edit().putBoolean(KEY_EMBED_THUMB, it).apply()
                        },
                        colors = SwitchDefaults.colors(checkedTrackColor = AccentOk)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedButton(
                    onClick = { showSettings = false },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Tutup", fontSize = 12.sp, color = TextInk)
                }
            }
        }
    }

    // Transparency Warning Dialog before In-App Instagram Login
    if (showIgWarningDialog) {
        Dialog(onDismissRequest = { showIgWarningDialog = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(BgSurface)
                    .border(1.dp, BorderLine, RoundedCornerShape(16.dp))
                    .padding(18.dp)
            ) {
                Text(
                    "Catatan Sebelum Login Instagram",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextInk
                )
                Spacer(modifier = Modifier.height(10.dp))
                val notes = listOf(
                    "Login dilakukan langsung di halaman resmi instagram.com.",
                    "Aplikasi tidak menyimpan username/password dan tidak mengirim data ke server mana pun.",
                    "Hanya sesi login (cookies) yang disimpan lokal di HP untuk membuka unduhan Instagram.",
                    "Disarankan memakai akun cadangan, karena penggunaan berlebihan bisa memicu pembatasan dari Instagram.",
                    "Kamu bisa menekan Hapus di Pengaturan kapan saja untuk menghapus sesi."
                )
                notes.forEach { line ->
                    Row(modifier = Modifier.padding(vertical = 3.dp)) {
                        Text("• ", fontSize = 12.sp, color = AccentWarn)
                        Text(line, fontSize = 12.sp, color = TextMuted, lineHeight = 16.sp)
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { showIgWarningDialog = false },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Batal", fontSize = 12.sp, color = TextMuted)
                    }
                    Button(
                        onClick = {
                            showIgWarningDialog = false
                            showIgLoginWebView = true
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = AccentWhite, contentColor = BgRoot)
                    ) {
                        Text("Lanjut Login", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    // In-App Instagram Login WebView Dialog
    if (showIgLoginWebView) {
        InstagramLoginDialog(
            onDismiss = { showIgLoginWebView = false },
            onSaveCookies = { netscapeCookies ->
                runCatching {
                    cookiesFile.writeText(netscapeCookies)
                    cookiesVersion++
                    showIgFallbackButton = false
                    showIgLoginWebView = false
                    Toast.makeText(context, "Sesi Instagram tersimpan lokal", Toast.LENGTH_SHORT).show()
                    if (isInstagramUrl(urlInput)) {
                        fetchPreview(urlInput)
                    }
                }.onFailure { err ->
                    Toast.makeText(context, "Gagal menyimpan sesi: ${err.message}", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun InstagramLoginDialog(
    onDismiss: () -> Unit,
    onSaveCookies: (String) -> Unit
) {
    val context = LocalContext.current
    var currentUrl by remember { mutableStateOf("https://www.instagram.com/accounts/login/") }
    var isLoginDetected by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(BgRoot)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BgSurface)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Login Instagram", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextInk)
                    Text(
                        currentUrl,
                        fontSize = 10.sp,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(8.dp)) {
                        Text("Tutup", fontSize = 11.sp, color = TextMuted)
                    }
                    Button(
                        onClick = {
                            val cm = CookieManager.getInstance()
                            cm.flush()
                            val raw = cm.getCookie("https://www.instagram.com").orEmpty()
                            if (raw.contains("sessionid=")) {
                                onSaveCookies(convertToNetscapeCookies(raw, ".instagram.com"))
                            } else {
                                Toast.makeText(
                                    context,
                                    "Selesaikan login Instagram dulu sampai masuk beranda",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isLoginDetected) AccentOk else AccentWhite,
                            contentColor = BgRoot
                        )
                    ) {
                        Text("Simpan Sesi", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            if (isLoginDetected) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF19281D))
                        .border(1.dp, AccentOk)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Text(
                        "Login terdeteksi! Sesi beranda IG sudah aktif.",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AccentOk
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        "1. Tekan tombol \"Simpan Sesi\" di kanan atas untuk otomatis menyimpan cookies ke lokal HP.\n" +
                            "2. Jika ingin cara manual: ekspor cookies.txt (format Netscape) dari browser lalu buka Pengaturan → Impor cookies.txt.",
                        fontSize = 11.sp,
                        color = TextInk,
                        lineHeight = 15.sp
                    )
                }
            }

            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.userAgentString = DEFAULT_MOBILE_UA
                        CookieManager.getInstance().setAcceptCookie(true)
                        CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                        webViewClient = object : WebViewClient() {
                            override fun onPageFinished(view: WebView?, url: String?) {
                                if (!url.isNullOrBlank()) {
                                    currentUrl = url
                                    val cm = CookieManager.getInstance()
                                    val raw = cm.getCookie("https://www.instagram.com").orEmpty()
                                    val onLoginPage = url.contains("/accounts/login", ignoreCase = true) ||
                                        url.contains("/challenge", ignoreCase = true)
                                    if (raw.contains("sessionid=") && !onLoginPage) {
                                        isLoginDetected = true
                                    }
                                }
                            }
                        }
                        loadUrl("https://www.instagram.com/accounts/login/")
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
        }
    }
}

@Composable
private fun InfoTag(text: String, highlight: Boolean = false) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (highlight) Color(0xFF2B281B) else BgChip)
            .border(
                1.dp,
                if (highlight) AccentWarn else BorderLine,
                RoundedCornerShape(6.dp)
            )
            .padding(horizontal = 7.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            fontSize = 10.sp,
            fontWeight = if (highlight) FontWeight.SemiBold else FontWeight.Normal,
            color = if (highlight) AccentWarn else TextMuted
        )
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun LoopingVideoPreview(
    streamUrl: String,
    headers: Map<String, String>,
    clipTo30s: Boolean,
    muted: Boolean,
    onPlaybackError: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val player = remember(streamUrl, clipTo30s) {
        val isLocalFile = streamUrl.startsWith("file://")
        val itemBuilder = MediaItem.Builder().setUri(streamUrl)
        if (clipTo30s) {
            itemBuilder.setClippingConfiguration(
                MediaItem.ClippingConfiguration.Builder()
                    .setStartPositionMs(0L)
                    .setEndPositionMs(LONG_CLIP_PREVIEW_MS)
                    .build()
            )
        }
        val exoBuilder = ExoPlayer.Builder(context)
        if (!isLocalFile) {
            val dataSourceFactory = DefaultHttpDataSource.Factory()
                .setAllowCrossProtocolRedirects(true)
                .apply {
                    if (headers.isNotEmpty()) {
                        setDefaultRequestProperties(headers)
                    }
                    val ua = headers.entries.firstOrNull { it.key.equals("user-agent", ignoreCase = true) }?.value
                    if (!ua.isNullOrBlank()) {
                        setUserAgent(ua)
                    }
                }
            exoBuilder.setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
        }
        exoBuilder.build()
            .apply {
                setMediaItem(itemBuilder.build())
                repeatMode = Player.REPEAT_MODE_ONE
                volume = if (muted) 0f else 1f
                playWhenReady = true
                addListener(object : Player.Listener {
                    override fun onPlayerError(error: PlaybackException) {
                        val detail = error.errorCodeName + (error.cause?.message?.let { ": ${it.take(40)}" } ?: "")
                        onPlaybackError(detail)
                    }
                })
                prepare()
            }
    }

    LaunchedEffect(muted, player) {
        player.volume = if (muted) 0f else 1f
    }

    DisposableEffect(lifecycleOwner, player) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> player.pause()
                Lifecycle.Event.ON_RESUME -> player.play()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            player.release()
        }
    }

    AndroidView(
        factory = { ctx ->
            PlayerView(ctx).apply {
                useController = false
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                this.player = player
            }
        },
        update = { it.player = player },
        modifier = Modifier.fillMaxSize()
    )
}

private const val DEFAULT_MOBILE_UA =
    "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Mobile Safari/537.36"

private fun convertToNetscapeCookies(rawCookieHeader: String, domain: String): String {
    val expiry = (System.currentTimeMillis() / 1000L) + 60L * 60L * 24L * 180L
    val sb = StringBuilder()
    sb.append("# Netscape HTTP Cookie File\n")
    rawCookieHeader.split(";").forEach { part ->
        val trimmed = part.trim()
        val idx = trimmed.indexOf('=')
        if (idx > 0) {
            val name = trimmed.substring(0, idx).trim()
            val value = trimmed.substring(idx + 1).trim()
            if (name.isNotEmpty() && value.isNotEmpty()) {
                sb.append("$domain\tTRUE\t/\tTRUE\t$expiry\t$name\t$value\n")
            }
        }
    }
    return sb.toString()
}

@SuppressLint("SetJavaScriptEnabled")
private suspend fun sniffInstagramVideoUrl(context: Context, targetUrl: String): String? {
    return withTimeoutOrNull(14_000L) {
        withContext(Dispatchers.Main) {
            suspendCancellableCoroutine { cont ->
                val done = AtomicBoolean(false)
                val webView = WebView(context)

                fun finish(foundUrl: String?) {
                    if (done.compareAndSet(false, true)) {
                        runCatching {
                            webView.stopLoading()
                            webView.destroy()
                        }
                        if (cont.isActive) cont.resume(foundUrl)
                    }
                }

                webView.settings.javaScriptEnabled = true
                webView.settings.domStorageEnabled = true
                webView.settings.mediaPlaybackRequiresUserGesture = true
                webView.settings.userAgentString = DEFAULT_MOBILE_UA

                webView.webViewClient = object : WebViewClient() {
                    override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest?): android.webkit.WebResourceResponse? {
                        val reqUrl = request?.url?.toString().orEmpty()
                        if (reqUrl.contains(".mp4", ignoreCase = true) &&
                            (reqUrl.contains("cdninstagram", ignoreCase = true) || reqUrl.contains("fbcdn", ignoreCase = true))
                        ) {
                            view?.post { finish(reqUrl) }
                        }
                        return super.shouldInterceptRequest(view, request)
                    }

                    override fun onPageFinished(view: WebView?, url: String?) {
                        val js = """
                            (function() {
                              var v = document.querySelector('video');
                              if (v && (v.currentSrc || v.src)) return v.currentSrc || v.src;
                              var m = document.querySelector('meta[property="og:video"]');
                              if (m && m.content) return m.content;
                              return '';
                            })();
                        """.trimIndent()
                        view?.evaluateJavascript(js) { res ->
                            val cleaned = res?.trim()?.trim('"')
                                ?.replace("\\u0026", "&")
                                ?.replace("\\/", "/")
                                .orEmpty()
                            if (cleaned.startsWith("http") && cleaned.contains(".mp4", ignoreCase = true)) {
                                finish(cleaned)
                            }
                        }
                    }
                }

                cont.invokeOnCancellation {
                    runCatching {
                        webView.stopLoading()
                        webView.destroy()
                    }
                }

                webView.loadUrl(targetUrl)
            }
        }
    }
}

private fun downloadDirectFile(
    urlString: String,
    headers: Map<String, String>,
    dest: File,
    onProgress: (Float) -> Unit
) {
    val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
        connectTimeout = 15_000
        readTimeout = 30_000
        instanceFollowRedirects = true
        headers.forEach { (k, v) -> setRequestProperty(k, v) }
    }
    conn.connect()
    if (conn.responseCode !in 200..299) {
        error("HTTP ${conn.responseCode}")
    }
    val total = conn.contentLengthLong
    var readTotal = 0L
    conn.inputStream.use { input ->
        dest.outputStream().use { output ->
            val buf = ByteArray(16 * 1024)
            while (true) {
                val n = input.read(buf)
                if (n <= 0) break
                output.write(buf, 0, n)
                readTotal += n
                if (total > 0L) {
                    onProgress((readTotal.toFloat() / total.toFloat()).coerceIn(0f, 1f))
                }
            }
        }
    }
    conn.disconnect()
}

private fun parseHeaders(obj: JSONObject?): Map<String, String> {
    val map = mutableMapOf<String, String>()
    obj?.let { hObj ->
        val keys = hObj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val v = hObj.optString(k)
            if (v.isNotBlank()) map[k] = v
        }
    }
    return map
}

private fun parseMediaPreview(sourceUrl: String, jsonString: String): MediaPreview {
    val root = JSONObject(jsonString)
    val platform = root.optString("extractor_key", "")
    val title = root.optString("title", "Video")
    val uploader = root.optString("uploader", "")
    val durationSec = root.optLong("duration", 0L)
    val thumbnail = root.optString("thumbnail").takeIf { it.isNotBlank() }

    val rootHeaders = parseHeaders(root.optJSONObject("http_headers"))
    val rootCookies = root.optString("cookies").takeIf { it.isNotBlank() }

    var bestWidth = root.optInt("width", 0)
    var bestHeight = root.optInt("height", 0)
    var maxFps = root.optDouble("fps", 0.0).toInt()
    var hasHdr = isHdrRange(root.optString("dynamic_range", ""))

    val effectiveSizes = sortedSetOf<Int>(reverseOrder())
    val videoExtsSet = linkedSetOf<String>()
    val audioExtsSet = linkedSetOf<String>()

    var bestPreviewUrl: String? = null
    var bestPreviewShortSide = 0
    var bestPreviewHeight = 0
    var bestPreviewScore = -1
    var bestPreviewHeaders: Map<String, String> = emptyMap()
    var bestPreviewCookies: String? = null

    val formats = root.optJSONArray("formats")
    if (formats != null) {
        for (i in 0 until formats.length()) {
            val f = formats.optJSONObject(i) ?: continue
            val vcodec = f.optString("vcodec", "none")
            val acodec = f.optString("acodec", "none")
            val width = f.optInt("width", 0)
            val height = f.optInt("height", 0)
            val fps = f.optDouble("fps", 0.0).toInt()
            val dynRange = f.optString("dynamic_range", "")
            val ext = f.optString("ext", "").uppercase(Locale.ROOT)
            val url = f.optString("url")

            if (isHdrRange(dynRange)) hasHdr = true
            if (fps > maxFps) maxFps = fps

            if (vcodec != "none" && height > 0) {
                val eff = if (width > 0 && height > 0) minOf(width, height) else height
                effectiveSizes.add(eff)
                if (height > bestHeight || (height == bestHeight && width > bestWidth)) {
                    bestHeight = height
                    bestWidth = width
                }
                if (ext.isNotBlank() && ext != "MHTML") videoExtsSet.add(ext)
            }
            if (acodec != "none" && ext.isNotBlank() && ext != "MHTML") {
                if (vcodec == "none") audioExtsSet.add(ext)
            }

            // Pick best progressive stream (video + audio together) capped at shortest side <= 720
            // so vertical TikTok/Shorts (720x1280) are properly included!
            if (vcodec != "none" && acodec != "none" && url.startsWith("http")) {
                val shortSide = when {
                    width > 0 && height > 0 -> minOf(width, height)
                    height > 0 -> height
                    else -> 0
                }
                if (shortSide in 1..720) {
                    val isAvc = vcodec.startsWith("avc", ignoreCase = true) || vcodec.contains("h264", ignoreCase = true)
                    val isMp4 = ext == "MP4"
                    val score = (if (isMp4) 2 else 0) + (if (isAvc) 2 else 0)
                    if (shortSide > bestPreviewShortSide ||
                        (shortSide == bestPreviewShortSide && score > bestPreviewScore)
                    ) {
                        bestPreviewShortSide = shortSide
                        bestPreviewHeight = if (height > 0) height else shortSide
                        bestPreviewScore = score
                        bestPreviewUrl = url
                        bestPreviewHeaders = parseHeaders(f.optJSONObject("http_headers"))
                        bestPreviewCookies = f.optString("cookies").takeIf { it.isNotBlank() }
                    }
                }
            }
        }
    }

    if (bestPreviewUrl == null) {
        val topUrl = root.optString("url")
        if (topUrl.startsWith("http")) {
            bestPreviewUrl = topUrl
        }
    }

    // Merge root headers + selected format headers + separate yt-dlp `cookies` field
    val mergedHeaders = LinkedHashMap<String, String>()
    mergedHeaders.putAll(rootHeaders)
    mergedHeaders.putAll(bestPreviewHeaders)
    val cookieHeader = bestPreviewCookies ?: rootCookies
    if (!cookieHeader.isNullOrBlank() && mergedHeaders.keys.none { it.equals("cookie", ignoreCase = true) }) {
        mergedHeaders["Cookie"] = cookieHeader
    }

    if (audioExtsSet.isEmpty()) {
        audioExtsSet.add("M4A")
    }

    val tiers = listOf(
        4320 to "8K",
        2160 to "4K",
        1440 to "2K",
        1080 to "1080p",
        720 to "720p",
        480 to "480p",
        360 to "360p"
    )
    val available = mutableListOf(
        VideoQualityOption("best", "Terbaik", "bestvideo+bestaudio/best")
    )
    val maxEffective = effectiveSizes.firstOrNull()
        ?: if (bestWidth > 0 && bestHeight > 0) minOf(bestWidth, bestHeight) else bestHeight
    if (maxEffective > 0) {
        for ((tier, label) in tiers) {
            if (tier <= maxEffective + 80 && effectiveSizes.any { it in (tier - 80)..(tier + 80) }) {
                val selectorCap = if (bestHeight > bestWidth && bestWidth > 0) {
                    // For vertical video, let yt-dlp match shortest side or full height
                    "bestvideo[width<=${tier + 40}]+bestaudio/best[width<=${tier + 40}]/best"
                } else {
                    "bestvideo[height<=$tier]+bestaudio/best[height<=$tier]/best"
                }
                available.add(
                    VideoQualityOption(
                        id = tier.toString(),
                        label = label,
                        selector = selectorCap
                    )
                )
            }
        }
    }

    return MediaPreview(
        sourceUrl = sourceUrl,
        platform = platform,
        title = title,
        uploader = uploader,
        durationSec = durationSec,
        videoWidth = bestWidth,
        videoHeight = bestHeight,
        maxFps = maxFps,
        hasHdr = hasHdr,
        videoExts = videoExtsSet.take(4),
        audioExts = audioExtsSet.take(4),
        thumbnailUrl = thumbnail,
        previewStreamUrl = bestPreviewUrl,
        previewHeight = bestPreviewHeight,
        httpHeaders = mergedHeaders,
        availableQualities = available
    )
}

private fun isHdrRange(dynamicRange: String): Boolean {
    if (dynamicRange.isBlank()) return false
    val d = dynamicRange.uppercase(Locale.ROOT)
    return d.contains("HDR") || d.contains("DV") || d.contains("PQ") || d.contains("HLG")
}

private fun formatDuration(seconds: Long): String {
    if (seconds <= 0L) return "0:00"
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60
    return if (h > 0) {
        String.format(Locale.getDefault(), "%d:%02d:%02d", h, m, s)
    } else {
        String.format(Locale.getDefault(), "%d:%02d", m, s)
    }
}

private fun formatCookiesStatus(file: File): String {
    return if (file.exists() && file.length() > 0L) {
        val kb = (file.length() / 1024L).coerceAtLeast(1L)
        "Aktif · ${kb} KB tersimpan lokal"
    } else {
        "Belum terhubung (opsional, untuk Instagram)"
    }
}

private fun loadHistory(prefs: android.content.SharedPreferences): List<HistoryItem> {
    val raw = prefs.getString(KEY_HISTORY, null) ?: return emptyList()
    return runCatching {
        val arr = JSONArray(raw)
        List(arr.length()) { idx ->
            val o = arr.getJSONObject(idx)
            HistoryItem(
                id = o.getString("id"),
                url = o.getString("url"),
                label = o.getString("label"),
                status = o.getString("status"),
                timestamp = o.getString("timestamp")
            )
        }
    }.getOrDefault(emptyList())
}

private fun saveHistory(prefs: android.content.SharedPreferences, items: List<HistoryItem>) {
    val arr = JSONArray()
    items.forEach { item ->
        arr.put(
            JSONObject()
                .put("id", item.id)
                .put("url", item.url)
                .put("label", item.label)
                .put("status", item.status)
                .put("timestamp", item.timestamp)
        )
    }
    prefs.edit().putString(KEY_HISTORY, arr.toString()).apply()
}


@Composable
private fun AnimatedSplashOverlay(onFinished: () -> Unit) {
    val scale = remember { Animatable(0.78f) }
    val alpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        alpha.animateTo(1f, animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing))
        scale.animateTo(1f, animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing))
        delay(550L)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgRoot),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .scale(scale.value)
                .alpha(alpha.value)
        ) {
            Image(
                painter = painterResource(id = R.drawable.zx_logo),
                contentDescription = "ZX Downloader",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(18.dp))
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "ZX Downloader",
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.4.sp,
                color = TextInk
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = VERSION_LABEL,
                fontSize = 11.sp,
                color = TextMuted
            )
        }
    }
}
