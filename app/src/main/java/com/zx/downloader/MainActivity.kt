package com.zx.downloader

import android.Manifest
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
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

// Monochrome dark palette matching ZX Grade
private val BgRoot = Color(0xFF111113)
private val BgSurface = Color(0xFF1A1A1E)
private val BgChip = Color(0xFF232329)
private val BorderLine = Color(0xFF2E2E36)
private val TextInk = Color(0xFFF3F3F5)
private val TextMuted = Color(0xFF9A9AA6)
private val AccentWhite = Color(0xFFFFFFFF)
private val AccentOk = Color(0xFF6BCB77)
private val AccentErr = Color(0xFFE05D5D)

private const val PREFS_NAME = "zx_downloader_prefs"
private const val KEY_AUTO_UPDATE = "auto_update_interval"
private const val KEY_LAST_UPDATE = "last_update_ms"
private const val KEY_USE_ARIA2 = "use_aria2"
private const val KEY_EMBED_THUMB = "embed_thumb"
private const val KEY_HISTORY = "download_history"
private const val COOKIES_FILENAME = "cookies.txt"

private const val VERSION_LABEL = "v0.2.0-alpha"
private const val DEVELOPER_LABEL = "Developer by zx-image"

// Preview caps
private const val AUTO_PLAY_MAX_SECONDS = 300L // 5 minutes
private const val LONG_CLIP_PREVIEW_MS = 30_000L // 30 seconds clip for videos > 5 min

enum class DownloadMode(val label: String) {
    VIDEO("Video (MP4)"),
    AUDIO("Audio (MP3/M4A)")
}

data class VideoQualityOption(val id: String, val label: String, val selector: String)

private val DEFAULT_VIDEO_QUALITIES = listOf(
    VideoQualityOption("best", "Terbaik", "bestvideo+bestaudio/best"),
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
    val title: String,
    val uploader: String,
    val durationSec: Long,
    val thumbnailUrl: String?,
    val previewStreamUrl: String?,
    val previewHeight: Int,
    val httpHeaders: Map<String, String>,
    val availableQualities: List<VideoQualityOption>
)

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
                    ZxDownloaderScreen(
                        app = app,
                        incomingUrl = sharedUrlState.value,
                        onIncomingConsumed = { sharedUrlState.value = "" }
                    )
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

    var isDownloading by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    var statusText by remember { mutableStateOf("Tempel tautan untuk preview & unduh") }
    var currentProcessId by remember { mutableStateOf<String?>(null) }

    var showSettings by remember { mutableStateOf(false) }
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
    var cookiesStatus by remember {
        mutableStateOf(formatCookiesStatus(cookiesFile))
    }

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
                cookiesStatus = formatCookiesStatus(cookiesFile)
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
        preview = null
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
                    val parsed = parseMediaPreview(cleanUrl, out)
                    Result.success(parsed)
                } catch (e: Throwable) {
                    Result.failure(e)
                }
            }

            isFetchingPreview = false
            res.onSuccess { info ->
                preview = info
                qualityOptions = info.availableQualities
                selectedQuality = info.availableQualities.first()
                isClipPlaying = info.durationSec in 1L..AUTO_PLAY_MAX_SECONDS && info.previewStreamUrl != null
                statusText = if (info.durationSec > AUTO_PLAY_MAX_SECONDS) {
                    "Video panjang (${formatDuration(info.durationSec)}) · ketuk putar cuplikan 30 dtk"
                } else {
                    "Preview siap · pilih resolusi lalu download"
                }
            }.onFailure { err ->
                previewError = err.message?.take(120) ?: "Gagal memuat info"
                statusText = "Gagal cek preview: ${err.message?.take(90)}"
            }
        }
    }

    // Consume share intent link
    LaunchedEffect(incomingUrl) {
        if (incomingUrl.isNotBlank()) {
            urlInput = incomingUrl
            onIncomingConsumed()
            if (engineState is EngineState.Ready) {
                fetchPreview(incomingUrl)
            } else {
                statusText = "Tautan siap — tekan Cek Preview saat engine siap"
            }
        }
    }

    // Automatic yt-dlp update check when engine is ready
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
        if (engineState !is EngineState.Ready) {
            statusText = "Engine masih disiapkan, tunggu sebentar..."
            return
        }
        if (isDownloading) return

        // Stop live preview stream to free bandwidth & decoder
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

        scope.launch {
            val result = withContext(Dispatchers.IO) {
                try {
                    val outDir = File(
                        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                        "ZXDownloader"
                    )
                    if (!outDir.exists()) outDir.mkdirs()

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
                pushHistory(cleanUrl, formatLabel, "Selesai")
                Toast.makeText(context, "Download selesai", Toast.LENGTH_SHORT).show()
            }.onFailure { err ->
                val isCancel = err.message == "Dibatalkan"
                statusText = if (isCancel) "Unduhan dibatalkan" else "Gagal: ${err.message?.take(90)}"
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
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "ZX Downloader",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextInk
                    )
                    Text(
                        text = "$VERSION_LABEL · $DEVELOPER_LABEL",
                        fontSize = 11.sp,
                        color = TextMuted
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
            is EngineState.Initializing -> Color(0xFFE0B45D) to "Menyiapkan yt-dlp lokal..."
            is EngineState.Ready -> AccentOk to "Engine siap · yt-dlp ${st.ytdlpVersion}"
            is EngineState.Error -> AccentErr to "Error engine: ${st.message.take(40)}"
        }
        val hasCookies = cookiesFile.exists() && cookiesFile.length() > 0L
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
                    Text("Mengambil info video...", fontSize = 12.sp, color = TextMuted)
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
                        .height(190.dp)
                        .background(Color.Black)
                ) {
                    if (isClipPlaying && info.previewStreamUrl != null) {
                        LoopingVideoPreview(
                            streamUrl = info.previewStreamUrl,
                            headers = info.httpHeaders,
                            clipTo30s = isLongVideo,
                            muted = isMuted,
                            onPlaybackError = {
                                isClipPlaying = false
                                previewError = "Stream preview tidak didukung, menampilkan thumbnail"
                            }
                        )
                    } else if (!info.thumbnailUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = info.thumbnailUrl,
                            contentDescription = "Thumbnail",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("Preview tidak tersedia", fontSize = 12.sp, color = TextMuted)
                        }
                    }

                    // Bottom-left badge: duration & preview cap info
                    if (info.durationSec > 0L) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(8.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xCC000000))
                                .padding(horizontal = 7.dp, vertical = 3.dp)
                        ) {
                            val badge = if (isClipPlaying && isLongVideo) {
                                "Cuplikan 30 dtk · ${formatDuration(info.durationSec)}"
                            } else if (isClipPlaying && info.previewHeight > 0) {
                                "Loop ${info.previewHeight}p · ${formatDuration(info.durationSec)}"
                            } else {
                                formatDuration(info.durationSec)
                            }
                            Text(badge, fontSize = 10.sp, color = AccentWhite)
                        }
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

                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = info.title,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextInk,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (info.uploader.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = info.uploader,
                            fontSize = 11.sp,
                            color = TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (!previewError.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(previewError!!, fontSize = 10.sp, color = Color(0xFFE0B45D))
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

        // Quality chips (horizontal scroll so 8K/4K/2K/1080p/720p/480p all fit nicely)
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

        // Progress + Status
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

        // History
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

    val hasCookies = cookiesFile.exists() && cookiesFile.length() > 0L
    if (showSettings) {
        Dialog(onDismissRequest = { showSettings = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(BgSurface)
                    .border(1.dp, BorderLine, RoundedCornerShape(16.dp))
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

                // Cookies section for Instagram
                Text("Cookies (untuk Instagram)", fontSize = 12.sp, color = TextMuted)
                Spacer(modifier = Modifier.height(4.dp))
                Text(cookiesStatus, fontSize = 11.sp, color = if (hasCookies) AccentOk else TextMuted)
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
                                runCatching { cookiesFile.delete() }
                                cookiesStatus = formatCookiesStatus(cookiesFile)
                                Toast.makeText(context, "Cookies dihapus", Toast.LENGTH_SHORT).show()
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
}

@OptIn(UnstableApi::class)
@Composable
private fun LoopingVideoPreview(
    streamUrl: String,
    headers: Map<String, String>,
    clipTo30s: Boolean,
    muted: Boolean,
    onPlaybackError: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val player = remember(streamUrl, clipTo30s) {
        val dataSourceFactory = DefaultHttpDataSource.Factory().apply {
            if (headers.isNotEmpty()) {
                setDefaultRequestProperties(headers)
            }
            headers["User-Agent"]?.let { setUserAgent(it) }
        }
        val mediaSourceFactory = DefaultMediaSourceFactory(dataSourceFactory)
        val itemBuilder = MediaItem.Builder().setUri(streamUrl)
        if (clipTo30s) {
            itemBuilder.setClippingConfiguration(
                MediaItem.ClippingConfiguration.Builder()
                    .setStartPositionMs(0L)
                    .setEndPositionMs(LONG_CLIP_PREVIEW_MS)
                    .build()
            )
        }
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(mediaSourceFactory)
            .build()
            .apply {
                setMediaItem(itemBuilder.build())
                repeatMode = Player.REPEAT_MODE_ONE
                volume = if (muted) 0f else 1f
                playWhenReady = true
                addListener(object : Player.Listener {
                    override fun onPlayerError(error: PlaybackException) {
                        onPlaybackError()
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
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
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

private fun parseMediaPreview(sourceUrl: String, jsonString: String): MediaPreview {
    val root = JSONObject(jsonString)
    val title = root.optString("title", "Video")
    val uploader = root.optString("uploader", root.optString("extractor_key", ""))
    val durationSec = root.optLong("duration", 0L)
    val thumbnail = root.optString("thumbnail").takeIf { it.isNotBlank() }

    val headersMap = mutableMapOf<String, String>()
    root.optJSONObject("http_headers")?.let { hObj ->
        val keys = hObj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val v = hObj.optString(k)
            if (v.isNotBlank()) headersMap[k] = v
        }
    }

    val heights = sortedSetOf<Int>(reverseOrder())
    var bestPreviewUrl: String? = null
    var bestPreviewHeight = 0

    val formats = root.optJSONArray("formats")
    if (formats != null) {
        for (i in 0 until formats.length()) {
            val f = formats.optJSONObject(i) ?: continue
            val vcodec = f.optString("vcodec", "none")
            val acodec = f.optString("acodec", "none")
            val height = f.optInt("height", 0)
            val ext = f.optString("ext", "")
            val url = f.optString("url")

            if (vcodec != "none" && height > 0) {
                heights.add(height)
            }

            // Pick best progressive stream (video + audio together) capped at <= 720p for preview
            if (vcodec != "none" && acodec != "none" && url.startsWith("http") && height in 1..720) {
                val isPreferredExt = ext == "mp4"
                if (height > bestPreviewHeight || (height == bestPreviewHeight && isPreferredExt)) {
                    bestPreviewHeight = height
                    bestPreviewUrl = url
                }
            }
        }
    }

    // Fallback to top-level URL if no progressive format matched
    if (bestPreviewUrl == null) {
        val topUrl = root.optString("url")
        if (topUrl.startsWith("http")) {
            bestPreviewUrl = topUrl
        }
    }

    // Build dynamic resolution chips (supports 8K, 4K, 2K, 1080p, 720p, 480p, 360p)
    val tiers = listOf(4320 to "8K", 2160 to "4K", 1440 to "2K", 1080 to "1080p", 720 to "720p", 480 to "480p", 360 to "360p")
    val available = mutableListOf(
        VideoQualityOption("best", "Terbaik", "bestvideo+bestaudio/best")
    )
    if (heights.isNotEmpty()) {
        for ((h, label) in tiers) {
            if (heights.any { it in (h - 60)..(h + 60) }) {
                available.add(
                    VideoQualityOption(
                        id = h.toString(),
                        label = label,
                        selector = "bestvideo[height<=$h]+bestaudio/best[height<=$h]/best"
                    )
                )
            }
        }
    }
    if (available.size == 1) {
        available.addAll(DEFAULT_VIDEO_QUALITIES.drop(1))
    }

    return MediaPreview(
        sourceUrl = sourceUrl,
        title = title,
        uploader = uploader,
        durationSec = durationSec,
        thumbnailUrl = thumbnail,
        previewStreamUrl = bestPreviewUrl,
        previewHeight = bestPreviewHeight,
        httpHeaders = headersMap,
        availableQualities = available
    )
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
        "Belum ada cookies (opsional, untuk Instagram)"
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
