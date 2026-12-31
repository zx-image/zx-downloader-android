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
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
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
import kotlinx.coroutines.delay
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
import kotlin.math.roundToLong

// Matte dark tonal palette — ZERO borders, black shadow depth
private val BgRoot = Color(0xFF0F0F12)
private val BgSurface = Color(0xFF1A1A1F)
private val BgChip = Color(0xFF25252C)
private val BgNav = Color(0xFF141418)
private val TextInk = Color(0xFFF3F3F6)
private val TextMuted = Color(0xFF9898A6)
private val AccentWhite = Color(0xFFFFFFFF)
private val AccentOk = Color(0xFF6BCB77)
private val AccentWarn = Color(0xFFE0B45D)
private val AccentErr = Color(0xFFE05D5D)
private val ShadowBlack = Color(0xFF000000)

private const val PREFS_NAME = "zx_downloader_prefs"
private const val KEY_AUTO_UPDATE = "auto_update_interval"
private const val KEY_LAST_UPDATE = "last_update_ms"
private const val KEY_USE_ARIA2 = "use_aria2"
private const val KEY_EMBED_THUMB = "embed_thumb"
private const val KEY_SAVE_GALLERY = "save_to_gallery"
private const val KEY_DEFAULT_QUALITY = "default_quality_id"
private const val KEY_HISTORY = "download_history"
private const val KEY_ONBOARDING_DONE = "onboarding_done_v6"
private const val COOKIES_FILENAME = "cookies.txt"

private const val VERSION_LABEL = "v0.6.0-alpha"
private const val DEVELOPER_LABEL = "Developer by zx-image"

private const val AUTO_PLAY_MAX_SECONDS = 300L
private const val LONG_CLIP_PREVIEW_MS = 30_000L

enum class AppTab(val label: String) {
    HOME("Beranda"),
    HISTORY("Riwayat"),
    SETTINGS("Pengaturan")
}

enum class DownloadMode(val label: String) {
    VIDEO("Video (MP4)"),
    AUDIO("Audio (MP3/M4A)")
}

enum class ClipPreset(val label: String, val seconds: Long?) {
    S15("15 dtk", 15L),
    S30("30 dtk", 30L),
    S45("45 dtk", 45L),
    M1("1 mnt", 60L),
    CUSTOM("Custom", null)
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
    val title: String,
    val label: String,
    val sizeText: String,
    val status: String,
    val timestamp: String,
    val thumbnailUrl: String? = null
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
    val estimatedSizeBytes: Long,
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

data class TutorialStep(
    val number: Int,
    val tab: AppTab,
    val title: String,
    val description: String,
    val hint: String
)

private val TUTORIAL_STEPS = listOf(
    TutorialStep(1, AppTab.HOME, "Selamat Datang di ZX Downloader", "Desain monokrom gelap tanpa border dengan bayangan lembut. Semua tombol dirancang simpel dan ramah pengguna awam.", "Ketuk Lanjut untuk mulai tur singkat 10 tahap."),
    TutorialStep(2, AppTab.HOME, "Deteksi Clipboard Otomatis", "Setiap kali kamu menyalin tautan video dari YouTube, TikTok, Instagram, Facebook, atau X, pil kecil akan muncul otomatis di bawah kolom link.", "Cukup sekali ketuk pil tersebut untuk menempel."),
    TutorialStep(3, AppTab.HOME, "Bilah Link Satu Baris", "Tempel link, bersihkan, dan tekan tombol panah bulat putih di kanan untuk melihat pratinjau langsung tanpa harus bolak-balik tombol.", "Semua platform populer didukung lokal lewat yt-dlp."),
    TutorialStep(4, AppTab.HOME, "Live Preview & Estimasi Ukuran", "Sebelum mengunduh, cek tampilan video, resolusi asli, FPS, HDR, serta perkiraan ukuran file (~MB) agar kuota tetap aman.", "Untuk TikTok & YouTube tersedia fallback cache lokal."),
    TutorialStep(5, AppTab.HOME, "Potong Klip Hemat Kuota", "Ambil hanya potongan yang kamu butuhkan (15 dtk, 30 dtk, 45 dtk, 1 mnt, atau Custom) dari video berdurasi panjang seperti 1 jam.", "Aplikasi hanya mengunduh bagian yang dipilih saja."),
    TutorialStep(6, AppTab.HOME, "Format, Resolusi Ketat & Subtitle", "Opsi kualitas otomatis dibatasi sesuai resolusi asli video—tidak ada lagi tombol 8K/4K palsu jika video aslinya hanya 1080p.", "Tersedia juga toggle Unduh Subtitle bawaan video."),
    TutorialStep(7, AppTab.HOME, "Toggle Cepat di Beranda", "Gunakan sakelar Unduh Audio Saja untuk langsung mengambil MP3/M4A, dan Simpan ke Galeri agar hasil otomatis terbaca di galeri HP.", "Tidak perlu repot masuk ke menu Pengaturan."),
    TutorialStep(8, AppTab.HISTORY, "Mode Unduh Massal (Batch)", "Di tab Riwayat, aktifkan Unduh Massal untuk menempel banyak tautan sekaligus (satu link per baris) lalu antrekan otomatis.", "Cocok buat unduh beberapa klip sekaligus."),
    TutorialStep(9, AppTab.HISTORY, "Pantau Antrean & Riwayat", "Lihat progres unduhan aktif secara real-time lengkap dengan persentase dan ukuran file, plus daftar hasil unduhan yang sudah selesai.", "Ketuk item riwayat untuk memuat ulang ke Beranda."),
    TutorialStep(10, AppTab.SETTINGS, "Engine yt-dlp & Jalur Instagram", "Atur pembaruan otomatis yt-dlp, Mode Cepat (aria2c), dan Sesi Instagram. Jika IG menolak akses, gunakan login lokal dengan peringatan transparan.", "Sesi hanya tersimpan lokal di HP, tidak ke server mana pun.")
)

private fun Modifier.blackShadowCard(
    elevation: Dp = 10.dp,
    cornerRadius: Dp = 16.dp,
    backgroundColor: Color = BgSurface
): Modifier {
    val shape = RoundedCornerShape(cornerRadius)
    return this
        .shadow(
            elevation = elevation,
            shape = shape,
            clip = false,
            ambientColor = ShadowBlack,
            spotColor = ShadowBlack
        )
        .clip(shape)
        .background(backgroundColor)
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
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val isFirstLaunch = !prefs.getBoolean(KEY_ONBOARDING_DONE, false)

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
                    var showTutorial by remember { mutableStateOf(false) }

                    Box(modifier = Modifier.fillMaxSize()) {
                        ZxDownloaderScreen(
                            app = app,
                            incomingUrl = sharedUrlState.value,
                            onIncomingConsumed = { sharedUrlState.value = "" },
                            showTutorial = showTutorial,
                            onRequestReplayTutorial = { showTutorial = true },
                            onFinishTutorial = {
                                prefs.edit().putBoolean(KEY_ONBOARDING_DONE, true).apply()
                                showTutorial = false
                            }
                        )
                        AnimatedVisibility(
                            visible = showSplash,
                            exit = fadeOut(animationSpec = tween(durationMillis = 480))
                        ) {
                            AnimatedSplashOverlay(
                                isFirstLaunch = isFirstLaunch,
                                onFinished = {
                                    showSplash = false
                                    if (isFirstLaunch) {
                                        showTutorial = true
                                    }
                                }
                            )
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
    onIncomingConsumed: () -> Unit,
    showTutorial: Boolean,
    onRequestReplayTutorial: () -> Unit,
    onFinishTutorial: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val engineState by app.engineState.collectAsState()
    val prefs = remember { context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }
    val cookiesFile = remember { File(context.filesDir, COOKIES_FILENAME) }

    var activeTab by remember { mutableStateOf(AppTab.HOME) }
    var tutorialStepIndex by remember { mutableIntStateOf(0) }

    var urlInput by remember { mutableStateOf("") }
    var clipboardSuggestion by remember { mutableStateOf<String?>(null) }
    var mode by remember { mutableStateOf(DownloadMode.VIDEO) }
    var qualityOptions by remember { mutableStateOf(DEFAULT_VIDEO_QUALITIES) }
    var selectedQuality by remember { mutableStateOf(DEFAULT_VIDEO_QUALITIES.first()) }
    var audioQuality by remember { mutableStateOf(AudioQuality.MP3) }
    var downloadSubtitles by remember { mutableStateOf(false) }

    var saveToGallery by remember { mutableStateOf(prefs.getBoolean(KEY_SAVE_GALLERY, true)) }
    var defaultQualityId by remember { mutableStateOf(prefs.getString(KEY_DEFAULT_QUALITY, "best") ?: "best") }

    // Clip cutting states
    var enableClipCut by remember { mutableStateOf(false) }
    var clipPreset by remember { mutableStateOf(ClipPreset.S30) }
    var clipStartSec by remember { mutableFloatStateOf(0f) }
    var clipEndSec by remember { mutableFloatStateOf(30f) }

    // Batch download states
    var batchModeEnabled by remember { mutableStateOf(false) }
    var batchUrlsText by remember { mutableStateOf("") }
    val batchQueue = remember { mutableStateListOf<String>() }

    // Preview states
    var isFetchingPreview by remember { mutableStateOf(false) }
    var preview by remember { mutableStateOf<MediaPreview?>(null) }
    var isClipPlaying by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(true) }
    var previewError by remember { mutableStateOf<String?>(null) }
    var showIgFallbackButton by remember { mutableStateOf(false) }
    var isCachingPreview by remember { mutableStateOf(false) }
    var cachedPreviewPath by remember { mutableStateOf<String?>(null) }

    // Download states
    var isDownloading by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    var statusText by remember { mutableStateOf("Siap mengunduh") }
    var currentDownloadTitle by remember { mutableStateOf("") }
    var currentProcessId by remember { mutableStateOf<String?>(null) }

    // Settings / IG states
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

    // Detect clipboard on resume
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                val clip = cm.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                val found = Regex("https?://\\S+").find(clip)?.value
                clipboardSuggestion = if (found != null && found != urlInput && isSupportedVideoUrl(found)) {
                    found
                } else {
                    null
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(showTutorial, tutorialStepIndex) {
        if (showTutorial) {
            val step = TUTORIAL_STEPS.getOrNull(tutorialStepIndex) ?: return@LaunchedEffect
            activeTab = step.tab
        }
    }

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

    fun pushHistory(url: String, title: String, label: String, sizeText: String, status: String, thumb: String? = null) {
        val ts = SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(Date())
        history.add(
            0,
            HistoryItem(
                id = UUID.randomUUID().toString(),
                url = url,
                title = title.ifBlank { url },
                label = label,
                sizeText = sizeText,
                status = status,
                timestamp = ts,
                thumbnailUrl = thumb
            )
        )
        if (history.size > 40) history.removeAt(history.lastIndex)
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
            return "Akses ditolak Instagram. Jika ingin tetap mengunduh, gunakan Login Instagram lokal."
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
            statusText = "Engine yt-dlp masih disiapkan..."
            return
        }
        if (isFetchingPreview) return

        clipboardSuggestion = null
        isFetchingPreview = true
        isClipPlaying = false
        previewError = null
        showIgFallbackButton = false
        preview = null
        cachedPreviewPath = null
        isCachingPreview = false
        enableClipCut = false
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
                selectedQuality = info.availableQualities.firstOrNull { it.id == defaultQualityId }
                    ?: info.availableQualities.first()
                if (info.durationSec > 0L) {
                    clipStartSec = 0f
                    clipEndSec = minOf(30f, info.durationSec.toFloat())
                }
                isClipPlaying = (info.durationSec == 0L || info.durationSec <= AUTO_PLAY_MAX_SECONDS) &&
                    info.previewStreamUrl != null
                statusText = if (info.durationSec > AUTO_PLAY_MAX_SECONDS) {
                    "Video panjang (${formatDuration(info.durationSec)}) · ketuk putar cuplikan atau gunakan Potong Klip"
                } else {
                    "Preview siap · pilih resolusi lalu unduh"
                }
            } else {
                val errMsg = res.exceptionOrNull()?.message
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
                            estimatedSizeBytes = 0L,
                            videoExts = listOf("MP4"),
                            audioExts = listOf("M4A"),
                            thumbnailUrl = null,
                            previewStreamUrl = sniffedUrl,
                            previewHeight = 720,
                            httpHeaders = mapOf(
                                "User-Agent" to DEFAULT_MOBILE_UA,
                                "Referer" to "https://www.instagram.com/"
                            ),
                            availableQualities = listOf(VideoQualityOption("best", "Terbaik", "direct")),
                            directSniffed = true
                        )
                        preview = fallbackPreview
                        qualityOptions = fallbackPreview.availableQualities
                        selectedQuality = fallbackPreview.availableQualities.first()
                        isClipPlaying = true
                        statusText = "Berhasil lewat jalur cadangan IG"
                        return@launch
                    }
                    showIgFallbackButton = true
                } else {
                    isFetchingPreview = false
                }
                val friendly = friendlyErrorMessage(errMsg)
                previewError = friendly
                statusText = "Gagal: $friendly"
            }
        }
    }

    fun startSingleDownload(targetUrl: String, onComplete: (() -> Unit)? = null) {
        val cleanUrl = targetUrl.trim()
        if (cleanUrl.isBlank() || (!cleanUrl.startsWith("http://") && !cleanUrl.startsWith("https://"))) {
            statusText = "Masukkan tautan valid (diawali http/https)"
            return
        }
        val currentPreview = preview?.takeIf { it.sourceUrl == cleanUrl }
        if (engineState !is EngineState.Ready && currentPreview?.directSniffed != true) {
            statusText = "Engine masih disiapkan..."
            return
        }
        if (isDownloading) return

        isClipPlaying = false
        val pid = "zx_${System.currentTimeMillis()}"
        currentProcessId = pid
        isDownloading = true
        progress = 0f
        currentDownloadTitle = currentPreview?.title ?: cleanUrl
        statusText = "Menganalisis tautan..."

        val formatLabel = if (mode == DownloadMode.VIDEO) {
            val clipTag = if (enableClipCut && currentPreview != null && currentPreview.durationSec > 0L) " · Klip" else ""
            "MP4 ${selectedQuality.label}$clipTag"
        } else {
            audioQuality.label
        }
        val estSizeText = if (currentPreview != null && currentPreview.estimatedSizeBytes > 0L) {
            formatSize(currentPreview.estimatedSizeBytes)
        } else {
            "—"
        }

        val cutStart = clipStartSec.roundToLong()
        val cutEnd = clipEndSec.roundToLong()
        val shouldCut = enableClipCut && currentPreview != null && currentPreview.durationSec > 0L && cutEnd > cutStart

        scope.launch {
            val result = withContext(Dispatchers.IO) {
                try {
                    val outDir = File(
                        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                        "ZXDownloader"
                    )
                    if (!outDir.exists()) outDir.mkdirs()

                    if (mode == DownloadMode.VIDEO &&
                        currentPreview?.directSniffed == true &&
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
                        if (saveToGallery) {
                            MediaScannerConnection.scanFile(context, arrayOf(destFile.absolutePath), null, null)
                        }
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
                        if (shouldCut) {
                            val section = "*${formatTimestampHms(cutStart)}-${formatTimestampHms(cutEnd)}"
                            addOption("--download-sections", section)
                            addOption("--force-keyframes-at-cuts")
                        }
                        if (downloadSubtitles && mode == DownloadMode.VIDEO) {
                            addOption("--write-auto-subs")
                            addOption("--write-subs")
                            addOption("--sub-langs", "id,en")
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
                            line.isNotBlank() -> line.take(60)
                            else -> "Memproses..."
                        }
                    }

                    if (saveToGallery) {
                        val files = outDir.listFiles()?.map { it.absolutePath }?.toTypedArray()
                        if (!files.isNullOrEmpty()) {
                            MediaScannerConnection.scanFile(context, files, null, null)
                        }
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
                pushHistory(cleanUrl, currentDownloadTitle, formatLabel, estSizeText, "Selesai", currentPreview?.thumbnailUrl)
                Toast.makeText(context, "Download selesai", Toast.LENGTH_SHORT).show()
            }.onFailure { err ->
                val isCancel = err.message == "Dibatalkan"
                if (!isCancel && isInstagramUrl(cleanUrl) && isAuthFailure(err.message)) {
                    showIgFallbackButton = true
                }
                statusText = if (isCancel) "Unduhan dibatalkan" else "Gagal: ${friendlyErrorMessage(err.message)}"
                pushHistory(cleanUrl, currentDownloadTitle, formatLabel, estSizeText, if (isCancel) "Batal" else "Gagal", currentPreview?.thumbnailUrl)
            }
            onComplete?.invoke()
        }
    }

    fun startBatchQueue() {
        val urls = batchUrlsText
            .lines()
            .map { it.trim() }
            .filter { it.startsWith("http://") || it.startsWith("https://") }
        if (urls.isEmpty()) {
            Toast.makeText(context, "Tempel minimal 1 tautan valid", Toast.LENGTH_SHORT).show()
            return
        }
        batchQueue.clear()
        batchQueue.addAll(urls)
        batchUrlsText = ""
        fun runNext() {
            if (batchQueue.isEmpty()) return
            val next = batchQueue.removeAt(0)
            startSingleDownload(next) { runNext() }
        }
        runNext()
    }

    fun cancelDownload() {
        val pid = currentProcessId ?: return
        runCatching { YoutubeDL.getInstance().destroyProcessById(pid) }
        batchQueue.clear()
        statusText = "Membatalkan unduhan..."
    }

    LaunchedEffect(incomingUrl) {
        if (incomingUrl.isNotBlank()) {
            activeTab = AppTab.HOME
            urlInput = incomingUrl
            onIncomingConsumed()
            if (engineState is EngineState.Ready) {
                fetchPreview(incomingUrl)
            } else {
                statusText = "Tautan siap — tekan panah saat engine siap"
            }
        }
    }

    LaunchedEffect(engineState) {
        if (engineState is EngineState.Ready && updateInterval.millis > 0L) {
            val last = prefs.getLong(KEY_LAST_UPDATE, 0L)
            if (System.currentTimeMillis() - last >= updateInterval.millis) {
                runYtDlpUpdate(silent = true)
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(BgRoot)) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Main tab content
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                AnimatedContent(
                    targetState = activeTab,
                    transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
                    label = "tab_content"
                ) { tab ->
                    when (tab) {
                        AppTab.HOME -> {
                            HomeTabContent(
                                urlInput = urlInput,
                                onUrlChange = { urlInput = it },
                                clipboardSuggestion = clipboardSuggestion,
                                onApplyClipboard = {
                                    clipboardSuggestion?.let {
                                        urlInput = it
                                        fetchPreview(it)
                                    }
                                },
                                onPasteAndPreview = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    val clip = cm.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                                    val found = Regex("https?://\\S+").find(clip)?.value ?: clip.trim()
                                    if (found.isNotBlank()) {
                                        urlInput = found
                                        fetchPreview(found)
                                    }
                                },
                                onClearUrl = {
                                    urlInput = ""
                                    preview = null
                                    isClipPlaying = false
                                    previewError = null
                                    showIgFallbackButton = false
                                    cachedPreviewPath = null
                                    enableClipCut = false
                                    runCatching { File(context.cacheDir, "zx_preview_cache.mp4").delete() }
                                    qualityOptions = DEFAULT_VIDEO_QUALITIES
                                    selectedQuality = DEFAULT_VIDEO_QUALITIES.first()
                                },
                                onFetchPreview = { fetchPreview(urlInput) },
                                isFetchingPreview = isFetchingPreview,
                                preview = preview,
                                previewError = previewError,
                                isClipPlaying = isClipPlaying,
                                onTogglePlay = { isClipPlaying = it },
                                isMuted = isMuted,
                                onToggleMute = { isMuted = !isMuted },
                                cachedPreviewPath = cachedPreviewPath,
                                isCachingPreview = isCachingPreview,
                                onRequestCacheFallback = { info, errDetail ->
                                    val isYt = info.sourceUrl.contains("youtube.com", ignoreCase = true) ||
                                        info.sourceUrl.contains("youtu.be", ignoreCase = true)
                                    val maxCacheDur = if (isYt) 180L else 90L
                                    if (info.durationSec in 1L..maxCacheDur && !isCachingPreview && !info.directSniffed) {
                                        isCachingPreview = true
                                        previewError = if (isYt) {
                                            "Memuat preview lokal YouTube 1080p sementara..."
                                        } else {
                                            "Streaming ditolak ($errDetail) · memuat preview lokal..."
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
                                                previewError = "Preview lokal sementara aktif"
                                            } else {
                                                isClipPlaying = false
                                                previewError = "Preview gagal: $errDetail"
                                            }
                                        }
                                    } else {
                                        isClipPlaying = false
                                        previewError = "Preview gagal: $errDetail"
                                    }
                                },
                                showIgFallbackButton = showIgFallbackButton && !hasCookies,
                                onOpenIgLoginWarning = { showIgWarningDialog = true },
                                mode = mode,
                                onModeChange = { mode = it },
                                qualityOptions = qualityOptions,
                                selectedQuality = selectedQuality,
                                onSelectQuality = { selectedQuality = it },
                                audioQuality = audioQuality,
                                onSelectAudioQuality = { audioQuality = it },
                                downloadSubtitles = downloadSubtitles,
                                onToggleSubtitles = { downloadSubtitles = it },
                                saveToGallery = saveToGallery,
                                onToggleSaveGallery = {
                                    saveToGallery = it
                                    prefs.edit().putBoolean(KEY_SAVE_GALLERY, it).apply()
                                },
                                enableClipCut = enableClipCut,
                                onToggleClipCut = { enableClipCut = it },
                                clipPreset = clipPreset,
                                onSelectClipPreset = { p ->
                                    clipPreset = p
                                    val dur = preview?.durationSec?.toFloat() ?: 60f
                                    if (p.seconds != null && dur > 0f) {
                                        val s = clipStartSec.coerceIn(0f, (dur - 1f).coerceAtLeast(0f))
                                        clipStartSec = s
                                        clipEndSec = (s + p.seconds).coerceAtMost(dur)
                                    }
                                },
                                clipStartSec = clipStartSec,
                                clipEndSec = clipEndSec,
                                onClipRangeChange = { start, end ->
                                    clipStartSec = start
                                    clipEndSec = end
                                    clipPreset = ClipPreset.CUSTOM
                                },
                                isDownloading = isDownloading,
                                progress = progress,
                                statusText = statusText,
                                onDownload = { startSingleDownload(urlInput) },
                                onCancel = { cancelDownload() },
                                recentHistory = history.take(3),
                                onSelectHistory = { item ->
                                    urlInput = item.url
                                    fetchPreview(item.url)
                                },
                                engineState = engineState,
                                isUpdatingEngine = isUpdating
                            )
                        }

                        AppTab.HISTORY -> {
                            HistoryTabContent(
                                batchModeEnabled = batchModeEnabled,
                                onToggleBatchMode = { batchModeEnabled = it },
                                batchUrlsText = batchUrlsText,
                                onBatchUrlsChange = { batchUrlsText = it },
                                batchQueueSize = batchQueue.size,
                                onStartBatch = { startBatchQueue() },
                                isDownloading = isDownloading,
                                currentTitle = currentDownloadTitle,
                                progress = progress,
                                statusText = statusText,
                                onCancel = { cancelDownload() },
                                history = history,
                                onClearHistory = {
                                    history.clear()
                                    saveHistory(prefs, history)
                                },
                                onItemClick = { item ->
                                    activeTab = AppTab.HOME
                                    urlInput = item.url
                                    fetchPreview(item.url)
                                }
                            )
                        }

                        AppTab.SETTINGS -> {
                            SettingsTabContent(
                                engineState = engineState,
                                isUpdating = isUpdating,
                                updateStatus = updateStatus,
                                updateInterval = updateInterval,
                                onSelectInterval = { iv ->
                                    updateInterval = iv
                                    prefs.edit().putString(KEY_AUTO_UPDATE, iv.name).apply()
                                },
                                onUpdateNow = { runYtDlpUpdate(silent = false) },
                                defaultQualityId = defaultQualityId,
                                onSelectDefaultQuality = { qid ->
                                    defaultQualityId = qid
                                    prefs.edit().putString(KEY_DEFAULT_QUALITY, qid).apply()
                                },
                                useAria2 = useAria2,
                                onToggleAria2 = {
                                    useAria2 = it
                                    prefs.edit().putBoolean(KEY_USE_ARIA2, it).apply()
                                },
                                embedThumb = embedThumb,
                                onToggleEmbedThumb = {
                                    embedThumb = it
                                    prefs.edit().putBoolean(KEY_EMBED_THUMB, it).apply()
                                },
                                hasCookies = hasCookies,
                                cookiesStatus = cookiesStatus,
                                onConnectIg = { showIgWarningDialog = true },
                                onImportCookies = { cookiesPickerLauncher.launch(arrayOf("text/*", "*/*")) },
                                onDeleteCookies = {
                                    runCatching {
                                        cookiesFile.delete()
                                        CookieManager.getInstance().removeAllCookies(null)
                                        CookieManager.getInstance().flush()
                                    }
                                    cookiesVersion++
                                    Toast.makeText(context, "Sesi & cookies dihapus", Toast.LENGTH_SHORT).show()
                                },
                                onReplayTutorial = {
                                    tutorialStepIndex = 0
                                    onRequestReplayTutorial()
                                }
                            )
                        }
                    }
                }
            }

            // Sleek borderless bottom navigation bar with black top shadow
            BottomNavBar(
                activeTab = activeTab,
                onSelectTab = { activeTab = it }
            )
        }

        // Interactive 10-step real-time tutorial overlay
        if (showTutorial) {
            val step = TUTORIAL_STEPS[tutorialStepIndex]
            TutorialOverlayCard(
                step = step,
                totalSteps = TUTORIAL_STEPS.size,
                onPrev = { if (tutorialStepIndex > 0) tutorialStepIndex-- },
                onNext = {
                    if (tutorialStepIndex < TUTORIAL_STEPS.lastIndex) {
                        tutorialStepIndex++
                    } else {
                        tutorialStepIndex = 0
                        activeTab = AppTab.HOME
                        onFinishTutorial()
                    }
                },
                onSkip = {
                    tutorialStepIndex = 0
                    activeTab = AppTab.HOME
                    onFinishTutorial()
                }
            )
        }
    }

    // Transparency Warning Dialog before In-App Instagram Login
    if (showIgWarningDialog) {
        Dialog(onDismissRequest = { showIgWarningDialog = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .blackShadowCard(elevation = 18.dp, cornerRadius = 18.dp, backgroundColor = BgSurface)
                    .padding(20.dp)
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
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .blackShadowCard(elevation = 6.dp, cornerRadius = 12.dp, backgroundColor = BgChip)
                            .clickable { showIgWarningDialog = false }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Batal", fontSize = 12.sp, color = TextMuted, fontWeight = FontWeight.Medium)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .blackShadowCard(elevation = 8.dp, cornerRadius = 12.dp, backgroundColor = AccentWhite)
                            .clickable {
                                showIgWarningDialog = false
                                showIgLoginWebView = true
                            }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Lanjut Login", fontSize = 12.sp, color = BgRoot, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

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

@Composable
private fun ZxLogoBadge(sizeDp: Dp = 38.dp, cornerDp: Dp = 11.dp, paddingDp: Dp = 6.dp) {
    Box(
        modifier = Modifier
            .size(sizeDp)
            .blackShadowCard(elevation = 8.dp, cornerRadius = cornerDp, backgroundColor = BgSurface),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.zx_logo),
            contentDescription = "ZX Logo",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingDp)
        )
    }
}

@Composable
private fun HomeTabContent(
    urlInput: String,
    onUrlChange: (String) -> Unit,
    clipboardSuggestion: String?,
    onApplyClipboard: () -> Unit,
    onPasteAndPreview: () -> Unit,
    onClearUrl: () -> Unit,
    onFetchPreview: () -> Unit,
    isFetchingPreview: Boolean,
    preview: MediaPreview?,
    previewError: String?,
    isClipPlaying: Boolean,
    onTogglePlay: (Boolean) -> Unit,
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    cachedPreviewPath: String?,
    isCachingPreview: Boolean,
    onRequestCacheFallback: (MediaPreview, String) -> Unit,
    showIgFallbackButton: Boolean,
    onOpenIgLoginWarning: () -> Unit,
    mode: DownloadMode,
    onModeChange: (DownloadMode) -> Unit,
    qualityOptions: List<VideoQualityOption>,
    selectedQuality: VideoQualityOption,
    onSelectQuality: (VideoQualityOption) -> Unit,
    audioQuality: AudioQuality,
    onSelectAudioQuality: (AudioQuality) -> Unit,
    downloadSubtitles: Boolean,
    onToggleSubtitles: (Boolean) -> Unit,
    saveToGallery: Boolean,
    onToggleSaveGallery: (Boolean) -> Unit,
    enableClipCut: Boolean,
    onToggleClipCut: (Boolean) -> Unit,
    clipPreset: ClipPreset,
    onSelectClipPreset: (ClipPreset) -> Unit,
    clipStartSec: Float,
    clipEndSec: Float,
    onClipRangeChange: (Float, Float) -> Unit,
    isDownloading: Boolean,
    progress: Float,
    statusText: String,
    onDownload: () -> Unit,
    onCancel: () -> Unit,
    recentHistory: List<HistoryItem>,
    onSelectHistory: (HistoryItem) -> Unit,
    engineState: EngineState,
    isUpdatingEngine: Boolean
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 16.dp)
    ) {
        // Header with properly padded original ZX logo
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ZxLogoBadge(sizeDp = 38.dp, cornerDp = 11.dp, paddingDp = 6.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = "ZX Downloader",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.2.sp,
                    color = TextInk
                )
                Text(
                    text = "$VERSION_LABEL · $DEVELOPER_LABEL",
                    fontSize = 10.sp,
                    color = TextMuted
                )
            }
        }

        // Only show sleek animated engine strip when initializing or updating
        AnimatedVisibility(visible = engineState is EngineState.Initializing || isUpdatingEngine) {
            Column {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .blackShadowCard(elevation = 6.dp, cornerRadius = 12.dp, backgroundColor = BgSurface)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SpinningSyncIcon(modifier = Modifier.size(16.dp), tint = AccentWhite)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (isUpdatingEngine) "Memperbarui engine yt-dlp..." else "Menyiapkan engine yt-dlp...",
                            fontSize = 11.sp,
                            color = TextInk
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .clip(RoundedCornerShape(2.dp)),
                            color = AccentWhite,
                            trackColor = BgChip
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Unified borderless URL input pill with black shadow
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .blackShadowCard(elevation = 10.dp, cornerRadius = 24.dp, backgroundColor = BgSurface)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .clickable { onPasteAndPreview() },
                contentAlignment = Alignment.Center
            ) {
                ClipboardIcon(modifier = Modifier.size(18.dp), tint = TextMuted)
            }
            Spacer(modifier = Modifier.width(6.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (urlInput.isBlank()) {
                    Text(
                        "Tempel tautan video di sini...",
                        fontSize = 13.sp,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = urlInput,
                    onValueChange = onUrlChange,
                    singleLine = true,
                    textStyle = TextStyle(color = TextInk, fontSize = 13.sp),
                    cursorBrush = SolidColor(AccentWhite),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (urlInput.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable { onClearUrl() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Hapus",
                        tint = TextMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
            }
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .blackShadowCard(elevation = 6.dp, cornerRadius = 18.dp, backgroundColor = AccentWhite)
                    .clickable(enabled = !isFetchingPreview) { onFetchPreview() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.ArrowForward,
                    contentDescription = "Preview",
                    tint = BgRoot,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // Auto clipboard detection pill
        AnimatedVisibility(visible = !clipboardSuggestion.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .blackShadowCard(elevation = 6.dp, cornerRadius = 16.dp, backgroundColor = BgChip)
                        .clickable { onApplyClipboard() }
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        "Link terdeteksi di clipboard · Ketuk tempel",
                        fontSize = 11.sp,
                        color = TextInk
                    )
                }
            }
        }

        // Supported platforms row
        Spacer(modifier = Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            listOf("YouTube", "TikTok", "Instagram", "Facebook", "X").forEach { name ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    PlatformMiniGlyph(name = name, tint = TextMuted)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(name, fontSize = 10.sp, color = TextMuted)
                }
            }
        }

        // Instagram fallback button
        if (showIgFallbackButton) {
            Spacer(modifier = Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .blackShadowCard(elevation = 8.dp, cornerRadius = 14.dp, backgroundColor = Color(0xFF282218))
                    .clickable { onOpenIgLoginWarning() }
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "Tetap Download (Login Instagram)",
                    fontSize = 12.sp,
                    color = AccentWarn,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Loading preview card
        if (isFetchingPreview) {
            Spacer(modifier = Modifier.height(16.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .blackShadowCard(elevation = 10.dp, cornerRadius = 16.dp, backgroundColor = BgSurface)
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(statusText, fontSize = 12.sp, color = TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(modifier = Modifier.height(10.dp))
                LinearProgressIndicator(
                    modifier = Modifier
                        .width(150.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = AccentWhite,
                    trackColor = BgChip
                )
            }
        } else if (preview != null) {
            val info = preview
            val isLongVideo = info.durationSec > AUTO_PLAY_MAX_SECONDS
            Spacer(modifier = Modifier.height(16.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .blackShadowCard(elevation = 12.dp, cornerRadius = 18.dp, backgroundColor = BgSurface)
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
                                    Modifier.heightIn(max = 360.dp).aspectRatio(info.aspectRatio)
                                } else {
                                    Modifier.fillMaxWidth().aspectRatio(info.aspectRatio)
                                }
                            )
                            .background(Color.Black)
                    ) {
                        val activePreviewUri = cachedPreviewPath?.let { Uri.fromFile(File(it)).toString() }
                            ?: info.previewStreamUrl
                        val usingLocalCache = cachedPreviewPath != null
                        if (isClipPlaying && activePreviewUri != null) {
                            LoopingVideoPreview(
                                streamUrl = activePreviewUri,
                                headers = if (usingLocalCache) emptyMap() else info.httpHeaders,
                                clipTo30s = isLongVideo && !usingLocalCache,
                                muted = isMuted,
                                onPlaybackError = { errDetail ->
                                    if (!usingLocalCache) {
                                        onRequestCacheFallback(info, errDetail)
                                    } else {
                                        onTogglePlay(false)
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

                        // Play/Duration badges
                        if (info.durationSec > 0L) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(10.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xCC000000))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(formatDuration(info.durationSec), fontSize = 10.sp, color = AccentWhite)
                            }
                        }

                        Row(
                            modifier = Modifier.align(Alignment.TopEnd).padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (isClipPlaying) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xCC000000))
                                        .clickable { onToggleMute() }
                                        .padding(horizontal = 9.dp, vertical = 4.dp)
                                ) {
                                    Text(if (isMuted) "Mute" else "Suara ON", fontSize = 10.sp, color = AccentWhite)
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xCC000000))
                                        .clickable { onTogglePlay(false) }
                                        .padding(horizontal = 9.dp, vertical = 4.dp)
                                ) {
                                    Text("Stop", fontSize = 10.sp, color = AccentWhite)
                                }
                            } else if (info.previewStreamUrl != null) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xCC000000))
                                        .clickable { onTogglePlay(true) }
                                        .padding(horizontal = 9.dp, vertical = 4.dp)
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

                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        info.title,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextInk,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        listOfNotNull(
                            info.platform.takeIf { it.isNotBlank() },
                            info.uploader.takeIf { it.isNotBlank() }
                        ).joinToString(" · "),
                        fontSize = 11.sp,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (info.videoWidth > 0 && info.videoHeight > 0) {
                            TonalTag("${info.videoWidth}×${info.videoHeight}")
                        }
                        if (info.hasHdr) TonalTag("HDR", highlight = true)
                        if (info.maxFps >= 50) TonalTag("${info.maxFps}fps", highlight = info.maxFps >= 100)
                        if (info.estimatedSizeBytes > 0L) TonalTag("~${formatSize(info.estimatedSizeBytes)}")
                        if (info.videoExts.isNotEmpty()) TonalTag(info.videoExts.first())
                    }
                    if (!previewError.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(previewError, fontSize = 11.sp, color = if (isCachingPreview) TextInk else AccentWarn)
                    }
                }
            }

            // Potong Klip card (available whenever duration is known)
            if (info.durationSec >= 5L) {
                Spacer(modifier = Modifier.height(14.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .blackShadowCard(elevation = 10.dp, cornerRadius = 16.dp, backgroundColor = BgSurface)
                        .padding(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Potong Klip", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextInk)
                            Text("Hanya mengunduh bagian yang dipilih", fontSize = 11.sp, color = TextMuted)
                        }
                        Switch(
                            checked = enableClipCut,
                            onCheckedChange = onToggleClipCut,
                            colors = SwitchDefaults.colors(checkedTrackColor = AccentWhite, checkedThumbColor = BgRoot)
                        )
                    }

                    AnimatedVisibility(visible = enableClipCut) {
                        Column {
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ClipPreset.entries.forEach { preset ->
                                    val selected = clipPreset == preset
                                    Box(
                                        modifier = Modifier
                                            .blackShadowCard(
                                                elevation = if (selected) 6.dp else 2.dp,
                                                cornerRadius = 12.dp,
                                                backgroundColor = if (selected) AccentWhite else BgChip
                                            )
                                            .clickable { onSelectClipPreset(preset) }
                                            .padding(horizontal = 13.dp, vertical = 7.dp)
                                    ) {
                                        Text(
                                            preset.label,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = if (selected) BgRoot else TextInk
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            val maxDur = info.durationSec.toFloat().coerceAtLeast(1f)
                            RangeSlider(
                                value = clipStartSec.coerceIn(0f, maxDur)..clipEndSec.coerceIn(0f, maxDur),
                                onValueChange = { range ->
                                    val s = range.start.coerceIn(0f, maxDur)
                                    val e = range.endInclusive.coerceIn(s + 1f, maxDur).coerceAtMost(maxDur)
                                    onClipRangeChange(s, e)
                                },
                                valueRange = 0f..maxDur,
                                colors = SliderDefaults.colors(
                                    thumbColor = AccentWhite,
                                    activeTrackColor = AccentWhite,
                                    inactiveTrackColor = BgChip
                                )
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(BgChip)
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Column {
                                        Text("Mulai", fontSize = 10.sp, color = TextMuted)
                                        Text(
                                            formatTimestampHms(clipStartSec.roundToLong()),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = TextInk
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(BgChip)
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Column {
                                        Text("Selesai", fontSize = 10.sp, color = TextMuted)
                                        Text(
                                            formatTimestampHms(clipEndSec.roundToLong()),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = TextInk
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                "Durasi klip: ${(clipEndSec - clipStartSec).roundToLong().coerceAtLeast(1L)} detik",
                                fontSize = 11.sp,
                                color = TextMuted,
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }

        // Quick download control card
        Spacer(modifier = Modifier.height(16.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .blackShadowCard(elevation = 12.dp, cornerRadius = 18.dp, backgroundColor = BgSurface)
                .padding(16.dp)
        ) {
            if (!isDownloading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .blackShadowCard(elevation = 8.dp, cornerRadius = 14.dp, backgroundColor = AccentWhite)
                        .clickable { onDownload() },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "Download Sekarang",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = BgRoot
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .blackShadowCard(elevation = 8.dp, cornerRadius = 14.dp, backgroundColor = Color(0xFF2C1B1B))
                        .clickable { onCancel() },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "Batalkan Unduhan",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AccentErr
                    )
                }
            }

            if (isDownloading || progress > 0f) {
                Spacer(modifier = Modifier.height(12.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = AccentWhite,
                    trackColor = BgChip
                )
                Spacer(modifier = Modifier.height(5.dp))
                Text(statusText, fontSize = 11.sp, color = TextMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Format segmented toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(BgChip)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                DownloadMode.entries.forEach { item ->
                    val selected = mode == item
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (selected) AccentWhite else Color.Transparent)
                            .clickable { onModeChange(item) }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            item.label,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (selected) BgRoot else TextInk
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Strict quality pills
            if (mode == DownloadMode.VIDEO) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    qualityOptions.forEach { q ->
                        val selected = selectedQuality.id == q.id
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) AccentWhite else BgChip)
                                .clickable { onSelectQuality(q) }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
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
                                .clickable { onSelectAudioQuality(q) }
                                .padding(vertical = 8.dp),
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

            Spacer(modifier = Modifier.height(10.dp))

            // Quick switches row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Switch(
                        checked = mode == DownloadMode.AUDIO,
                        onCheckedChange = { onModeChange(if (it) DownloadMode.AUDIO else DownloadMode.VIDEO) },
                        modifier = Modifier.scale(0.8f),
                        colors = SwitchDefaults.colors(checkedTrackColor = AccentWhite, checkedThumbColor = BgRoot)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Audio Saja", fontSize = 11.sp, color = TextMuted)
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Switch(
                        checked = saveToGallery,
                        onCheckedChange = onToggleSaveGallery,
                        modifier = Modifier.scale(0.8f),
                        colors = SwitchDefaults.colors(checkedTrackColor = AccentWhite, checkedThumbColor = BgRoot)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Ke Galeri", fontSize = 11.sp, color = TextMuted)
                }
            }

            if (mode == DownloadMode.VIDEO) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Unduh Subtitle (ID / EN)", fontSize = 11.sp, color = TextMuted)
                    Switch(
                        checked = downloadSubtitles,
                        onCheckedChange = onToggleSubtitles,
                        modifier = Modifier.scale(0.8f),
                        colors = SwitchDefaults.colors(checkedTrackColor = AccentWhite, checkedThumbColor = BgRoot)
                    )
                }
            }
        }

        // Recent history preview on Beranda
        Spacer(modifier = Modifier.height(20.dp))
        Text("Riwayat Terbaru", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextInk)
        Spacer(modifier = Modifier.height(10.dp))

        if (recentHistory.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .blackShadowCard(elevation = 8.dp, cornerRadius = 14.dp, backgroundColor = BgSurface)
                    .padding(18.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("Belum ada unduhan terbaru", fontSize = 12.sp, color = TextMuted)
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                recentHistory.forEach { item ->
                    HistoryRowCard(item = item, onClick = { onSelectHistory(item) })
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
    }
}

@Composable
private fun HistoryTabContent(
    batchModeEnabled: Boolean,
    onToggleBatchMode: (Boolean) -> Unit,
    batchUrlsText: String,
    onBatchUrlsChange: (String) -> Unit,
    batchQueueSize: Int,
    onStartBatch: () -> Unit,
    isDownloading: Boolean,
    currentTitle: String,
    progress: Float,
    statusText: String,
    onCancel: () -> Unit,
    history: List<HistoryItem>,
    onClearHistory: () -> Unit,
    onItemClick: (HistoryItem) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Riwayat", fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = TextInk)
                Text(VERSION_LABEL, fontSize = 11.sp, color = TextMuted)
            }
            if (history.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .blackShadowCard(elevation = 6.dp, cornerRadius = 12.dp, backgroundColor = BgSurface)
                        .clickable { onClearHistory() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = "Hapus Riwayat",
                        tint = TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Batch Download toggle card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .blackShadowCard(elevation = 10.dp, cornerRadius = 16.dp, backgroundColor = BgSurface)
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Unduh Massal (Batch)", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextInk)
                    Text("Antrekan banyak tautan sekaligus", fontSize = 11.sp, color = TextMuted)
                }
                Switch(
                    checked = batchModeEnabled,
                    onCheckedChange = onToggleBatchMode,
                    colors = SwitchDefaults.colors(checkedTrackColor = AccentWhite, checkedThumbColor = BgRoot)
                )
            }

            AnimatedVisibility(visible = batchModeEnabled) {
                Column {
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 90.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(BgChip)
                            .padding(12.dp)
                    ) {
                        if (batchUrlsText.isBlank()) {
                            Text(
                                "Tempel tautan video di sini (satu tautan per baris)...",
                                fontSize = 12.sp,
                                color = TextMuted
                            )
                        }
                        BasicTextField(
                            value = batchUrlsText,
                            onValueChange = onBatchUrlsChange,
                            textStyle = TextStyle(color = TextInk, fontSize = 12.sp, lineHeight = 18.sp),
                            cursorBrush = SolidColor(AccentWhite),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .blackShadowCard(elevation = 6.dp, cornerRadius = 12.dp, backgroundColor = AccentWhite)
                            .clickable(enabled = !isDownloading) { onStartBatch() }
                            .padding(vertical = 11.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            if (batchQueueSize > 0) "Sisa Antrean: $batchQueueSize" else "Mulai Unduh Massal",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = BgRoot
                        )
                    }
                }
            }
        }

        // Active download progress card
        if (isDownloading) {
            Spacer(modifier = Modifier.height(14.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .blackShadowCard(elevation = 12.dp, cornerRadius = 16.dp, backgroundColor = BgSurface)
                    .padding(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        currentTitle.ifBlank { "Mengunduh..." },
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("${(progress * 100).toInt()}%", fontSize = 12.sp, color = AccentWhite, fontWeight = FontWeight.SemiBold)
                }
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = AccentWhite,
                    trackColor = BgChip
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(statusText, fontSize = 11.sp, color = TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Text(
                        "Batal",
                        fontSize = 11.sp,
                        color = AccentErr,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable { onCancel() }.padding(horizontal = 6.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))
        Text("Selesai", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextInk)
        Spacer(modifier = Modifier.height(10.dp))

        if (history.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .blackShadowCard(elevation = 8.dp, cornerRadius = 14.dp, backgroundColor = BgSurface)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("Belum ada riwayat unduhan", fontSize = 12.sp, color = TextMuted)
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                history.forEach { item ->
                    HistoryRowCard(item = item, onClick = { onItemClick(item) })
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
    }
}

@Composable
private fun SettingsTabContent(
    engineState: EngineState,
    isUpdating: Boolean,
    updateStatus: String,
    updateInterval: UpdateInterval,
    onSelectInterval: (UpdateInterval) -> Unit,
    onUpdateNow: () -> Unit,
    defaultQualityId: String,
    onSelectDefaultQuality: (String) -> Unit,
    useAria2: Boolean,
    onToggleAria2: (Boolean) -> Unit,
    embedThumb: Boolean,
    onToggleEmbedThumb: (Boolean) -> Unit,
    hasCookies: Boolean,
    cookiesStatus: String,
    onConnectIg: () -> Unit,
    onImportCookies: () -> Unit,
    onDeleteCookies: () -> Unit,
    onReplayTutorial: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 16.dp)
    ) {
        Text("Pengaturan", fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = TextInk)
        Spacer(modifier = Modifier.height(16.dp))

        // Engine yt-dlp card with animated progress bar & spinning sync icon
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .blackShadowCard(elevation = 12.dp, cornerRadius = 18.dp, backgroundColor = BgSurface)
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Engine yt-dlp", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = TextInk)
                    val verLabel = when (val st = engineState) {
                        is EngineState.Initializing -> "Menyiapkan lokal..."
                        is EngineState.Ready -> "Versi ${st.ytdlpVersion}"
                        is EngineState.Error -> "Error: ${st.message.take(36)}"
                    }
                    Text(verLabel, fontSize = 12.sp, color = TextMuted)
                }
                Box(
                    modifier = Modifier
                        .blackShadowCard(elevation = 6.dp, cornerRadius = 12.dp, backgroundColor = BgChip)
                        .clickable(enabled = !isUpdating && engineState is EngineState.Ready) { onUpdateNow() }
                        .padding(horizontal = 14.dp, vertical = 9.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (isUpdating) {
                            SpinningSyncIcon(modifier = Modifier.size(14.dp), tint = AccentWhite)
                        }
                        Text(
                            if (isUpdating) "Cek..." else "Perbarui",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextInk
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            if (isUpdating || engineState is EngineState.Initializing) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)),
                    color = AccentWhite,
                    trackColor = BgChip
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(BgChip)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(if (engineState is EngineState.Ready) 1f else 0.15f)
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(AccentWhite)
                    )
                }
            }

            if (updateStatus.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(updateStatus, fontSize = 11.sp, color = TextMuted)
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text("Auto-Update", fontSize = 11.sp, color = TextMuted)
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                UpdateInterval.entries.forEach { iv ->
                    val sel = updateInterval == iv
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (sel) AccentWhite else BgChip)
                            .clickable { onSelectInterval(iv) }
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
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Grouped settings card — zero borders, black shadow
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .blackShadowCard(elevation = 12.dp, cornerRadius = 18.dp, backgroundColor = BgSurface)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column {
                Text("Folder Unduhan", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = TextInk)
                Text("Internal / Download / ZXDownloader", fontSize = 11.sp, color = TextMuted)
            }

            Column {
                Text("Kualitas Default", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = TextInk)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("best" to "Terbaik", "1080" to "1080p", "720" to "720p", "480" to "480p").forEach { (id, label) ->
                        val sel = defaultQualityId == id
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (sel) AccentWhite else BgChip)
                                .clickable { onSelectDefaultQuality(id) }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(label, fontSize = 11.sp, color = if (sel) BgRoot else TextInk)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Mode Cepat (aria2c)", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = TextInk)
                    Text("Multi-koneksi otomatis saat mengunduh", fontSize = 11.sp, color = TextMuted)
                }
                Switch(
                    checked = useAria2,
                    onCheckedChange = onToggleAria2,
                    colors = SwitchDefaults.colors(checkedTrackColor = AccentWhite, checkedThumbColor = BgRoot)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Sertakan Thumbnail", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = TextInk)
                    Text("Untuk unduhan audio MP3 / M4A", fontSize = 11.sp, color = TextMuted)
                }
                Switch(
                    checked = embedThumb,
                    onCheckedChange = onToggleEmbedThumb,
                    colors = SwitchDefaults.colors(checkedTrackColor = AccentWhite, checkedThumbColor = BgRoot)
                )
            }

            // Instagram session row
            Column {
                Text("Sesi Instagram", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = TextInk)
                Text(cookiesStatus, fontSize = 11.sp, color = if (hasCookies) AccentOk else TextMuted)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(BgChip)
                            .clickable { onConnectIg() }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(if (hasCookies) "Perbarui Login" else "Login IG", fontSize = 11.sp, color = TextInk, fontWeight = FontWeight.Medium)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(BgChip)
                            .clickable { onImportCookies() }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Impor .txt", fontSize = 11.sp, color = TextInk, fontWeight = FontWeight.Medium)
                    }
                    if (hasCookies) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF2C1B1B))
                                .clickable { onDeleteCookies() }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Hapus", fontSize = 11.sp, color = AccentErr, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }

            // Replay tutorial row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(BgChip)
                    .clickable { onReplayTutorial() }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Ulangi Tutorial Pemula (10 Tahap)", fontSize = 12.sp, color = TextInk, fontWeight = FontWeight.Medium)
                Icon(Icons.Rounded.KeyboardArrowRight, contentDescription = null, tint = TextMuted, modifier = Modifier.size(18.dp))
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // About card with neat original ZX logo
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .blackShadowCard(elevation = 10.dp, cornerRadius = 18.dp, backgroundColor = BgSurface)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ZxLogoBadge(sizeDp = 44.dp, cornerDp = 12.dp, paddingDp = 7.dp)
            Spacer(modifier = Modifier.width(14.dp))
            Column {
                Text("ZX Downloader", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = TextInk)
                Text("$VERSION_LABEL · $DEVELOPER_LABEL", fontSize = 11.sp, color = TextMuted)
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
    }
}

@Composable
private fun HistoryRowCard(item: HistoryItem, onClick: () -> Unit) {
    val statusColor = when (item.status) {
        "Selesai" -> AccentOk
        "Gagal" -> AccentErr
        else -> TextMuted
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .blackShadowCard(elevation = 8.dp, cornerRadius = 14.dp, backgroundColor = BgSurface)
            .clickable { onClick() }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(50.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(BgChip),
            contentAlignment = Alignment.Center
        ) {
            if (!item.thumbnailUrl.isNullOrBlank()) {
                AsyncImage(
                    model = item.thumbnailUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = TextMuted, modifier = Modifier.size(22.dp))
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                item.title,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = TextInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                TonalTag(item.label)
                if (item.sizeText != "—") {
                    Text(item.sizeText, fontSize = 10.sp, color = TextMuted)
                }
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        if (item.status == "Selesai") {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(BgChip),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Check, contentDescription = "Selesai", tint = statusColor, modifier = Modifier.size(14.dp))
            }
        } else {
            Text(item.status, fontSize = 10.sp, color = statusColor, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun BottomNavBar(activeTab: AppTab, onSelectTab: (AppTab) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 16.dp,
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                ambientColor = ShadowBlack,
                spotColor = ShadowBlack
            )
            .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
            .background(BgNav)
            .navigationBarsPadding()
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppTab.entries.forEach { tab ->
            val selected = activeTab == tab
            val tint = if (selected) AccentWhite else TextMuted
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSelectTab(tab) }
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                when (tab) {
                    AppTab.HOME -> Icon(Icons.Rounded.Home, contentDescription = tab.label, tint = tint, modifier = Modifier.size(22.dp))
                    AppTab.HISTORY -> HistoryClockIcon(modifier = Modifier.size(22.dp), tint = tint)
                    AppTab.SETTINGS -> Icon(Icons.Rounded.Settings, contentDescription = tab.label, tint = tint, modifier = Modifier.size(22.dp))
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    tab.label,
                    fontSize = 10.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    color = tint
                )
            }
        }
    }
}

@Composable
private fun TutorialOverlayCard(
    step: TutorialStep,
    totalSteps: Int,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onSkip: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x99000000))
            .padding(horizontal = 18.dp, vertical = 88.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .blackShadowCard(elevation = 20.dp, cornerRadius = 20.dp, backgroundColor = BgSurface)
                .padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TonalTag("Tahap ${step.number} / $totalSteps", highlight = true)
                Text(
                    "Lewati",
                    fontSize = 11.sp,
                    color = TextMuted,
                    modifier = Modifier.clickable { onSkip() }.padding(4.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(step.title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = TextInk)
            Spacer(modifier = Modifier.height(6.dp))
            Text(step.description, fontSize = 12.sp, color = TextMuted, lineHeight = 18.sp)
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(BgChip)
                    .padding(horizontal = 10.dp, vertical = 7.dp)
            ) {
                Text(step.hint, fontSize = 11.sp, color = TextInk)
            }
            Spacer(modifier = Modifier.height(14.dp))
            LinearProgressIndicator(
                progress = { step.number.toFloat() / totalSteps.toFloat() },
                modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)),
                color = AccentWhite,
                trackColor = BgChip
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (step.number > 1) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(BgChip)
                            .clickable { onPrev() }
                            .padding(vertical = 11.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Kembali", fontSize = 12.sp, color = TextInk, fontWeight = FontWeight.Medium)
                    }
                }
                Box(
                    modifier = Modifier
                        .weight(1.4f)
                        .blackShadowCard(elevation = 8.dp, cornerRadius = 12.dp, backgroundColor = AccentWhite)
                        .clickable { onNext() }
                        .padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        if (step.number == totalSteps) "Mulai Pakai" else "Lanjut",
                        fontSize = 12.sp,
                        color = BgRoot,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun AnimatedSplashOverlay(
    isFirstLaunch: Boolean,
    onFinished: () -> Unit
) {
    val totalMs = if (isFirstLaunch) 10_000L else 5_000L
    val progressAnim = remember { Animatable(0f) }
    val scaleAnim = remember { Animatable(0.75f) }
    val alphaAnim = remember { Animatable(0f) }

    val slides = remember(isFirstLaunch) {
        if (isFirstLaunch) {
            listOf(
                "Selamat Datang di ZX Downloader",
                "Unduh Video & Audio Lokal via yt-dlp",
                "Potong Klip 15 dtk – 1 mnt & Custom",
                "Deteksi Clipboard & Unduh Massal",
                "Desain Polos Tanpa Border · Siap Pakai"
            )
        } else {
            listOf(
                "ZX Downloader",
                "Menyiapkan ruang kerja..."
            )
        }
    }
    var slideIndex by remember { mutableIntStateOf(0) }

    val inf = rememberInfiniteTransition(label = "splash_ring")
    val ringAngle by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart),
        label = "ring_angle"
    )

    LaunchedEffect(Unit) {
        launch { alphaAnim.animateTo(1f, tween(500, easing = FastOutSlowInEasing)) }
        launch { scaleAnim.animateTo(1f, tween(650, easing = FastOutSlowInEasing)) }
        launch {
            val stepMs = totalMs / slides.size
            for (i in slides.indices) {
                slideIndex = i
                delay(stepMs)
            }
        }
        progressAnim.animateTo(1f, tween(totalMs.toInt(), easing = LinearEasing))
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
                .scale(scaleAnim.value)
                .alpha(alphaAnim.value)
                .padding(horizontal = 32.dp)
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(112.dp)) {
                Canvas(modifier = Modifier.fillMaxSize().rotate(ringAngle)) {
                    drawArc(
                        color = Color(0xFF2B2B34),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = AccentWhite,
                        startAngle = 0f,
                        sweepAngle = 95f,
                        useCenter = false,
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
                ZxLogoBadge(sizeDp = 76.dp, cornerDp = 20.dp, paddingDp = 12.dp)
            }

            Spacer(modifier = Modifier.height(22.dp))
            Text(
                text = "ZX Downloader",
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.4.sp,
                color = TextInk
            )
            Spacer(modifier = Modifier.height(6.dp))
            AnimatedContent(
                targetState = slides[slideIndex],
                transitionSpec = { fadeIn(tween(380)) togetherWith fadeOut(tween(260)) },
                label = "splash_caption"
            ) { caption ->
                Text(
                    text = caption,
                    fontSize = 12.sp,
                    color = TextMuted,
                    textAlign = TextAlign.Center
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
            LinearProgressIndicator(
                progress = { progressAnim.value },
                modifier = Modifier
                    .width(180.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = AccentWhite,
                trackColor = BgChip
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "$VERSION_LABEL · $DEVELOPER_LABEL",
                fontSize = 10.sp,
                color = TextMuted.copy(alpha = 0.7f)
            )
        }
    }
}

@Composable
private fun TonalTag(text: String, highlight: Boolean = false) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (highlight) Color(0xFF2E2A1C) else BgChip)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            fontSize = 10.sp,
            fontWeight = if (highlight) FontWeight.SemiBold else FontWeight.Normal,
            color = if (highlight) AccentWarn else TextMuted
        )
    }
}

@Composable
private fun SpinningSyncIcon(modifier: Modifier = Modifier, tint: Color = AccentWhite) {
    val inf = rememberInfiniteTransition(label = "sync_spin")
    val angle by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Restart),
        label = "angle"
    )
    Icon(
        imageVector = Icons.Rounded.Refresh,
        contentDescription = null,
        tint = tint,
        modifier = modifier.rotate(angle)
    )
}

@Composable
private fun ClipboardIcon(modifier: Modifier = Modifier, tint: Color) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w * 0.1f, cap = StrokeCap.Round)
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.18f, h * 0.22f),
            size = Size(w * 0.64f, h * 0.68f),
            cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
            style = stroke
        )
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.34f, h * 0.10f),
            size = Size(w * 0.32f, h * 0.20f),
            cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
            style = stroke
        )
    }
}

@Composable
private fun HistoryClockIcon(modifier: Modifier = Modifier, tint: Color) {
    Canvas(modifier = modifier) {
        val r = size.minDimension * 0.4f
        val c = Offset(size.width / 2f, size.height / 2f)
        drawCircle(
            color = tint,
            radius = r,
            center = c,
            style = Stroke(width = size.minDimension * 0.09f)
        )
        drawLine(
            color = tint,
            start = c,
            end = Offset(c.x, c.y - r * 0.55f),
            strokeWidth = size.minDimension * 0.09f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = c,
            end = Offset(c.x + r * 0.45f, c.y + r * 0.2f),
            strokeWidth = size.minDimension * 0.09f,
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun PlatformMiniGlyph(name: String, tint: Color) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .blackShadowCard(elevation = 4.dp, cornerRadius = 10.dp, backgroundColor = BgSurface),
        contentAlignment = Alignment.Center
    ) {
        val label = when (name) {
            "YouTube" -> "YT"
            "TikTok" -> "TT"
            "Instagram" -> "IG"
            "Facebook" -> "FB"
            else -> "X"
        }
        Text(label, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = tint)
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
        Column(modifier = Modifier.fillMaxSize().background(BgRoot)) {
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
                    Text(currentUrl, fontSize = 10.sp, color = TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(BgChip)
                            .clickable { onDismiss() }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text("Tutup", fontSize = 11.sp, color = TextMuted)
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isLoginDetected) AccentOk else AccentWhite)
                            .clickable {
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
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text("Simpan Sesi", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = BgRoot)
                    }
                }
            }

            if (isLoginDetected) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF19281D))
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Text("Login terdeteksi! Sesi beranda IG sudah aktif.", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = AccentOk)
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        "1. Tekan tombol \"Simpan Sesi\" di kanan atas untuk otomatis menyimpan cookies ke lokal HP.\n" +
                            "2. Jika ingin cara manual: ekspor cookies.txt (format Netscape) dari browser lalu buka Pengaturan → Sesi Instagram → Impor .txt.",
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
                                    val raw = CookieManager.getInstance().getCookie("https://www.instagram.com").orEmpty()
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
                modifier = Modifier.fillMaxWidth().weight(1f)
            )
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
                    if (headers.isNotEmpty()) setDefaultRequestProperties(headers)
                    val ua = headers.entries.firstOrNull { it.key.equals("user-agent", ignoreCase = true) }?.value
                    if (!ua.isNullOrBlank()) setUserAgent(ua)
                }
            exoBuilder.setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
        }
        exoBuilder.build().apply {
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

private fun isSupportedVideoUrl(url: String): Boolean {
    val l = url.lowercase(Locale.ROOT)
    return l.contains("youtube.com") || l.contains("youtu.be") ||
        l.contains("tiktok.com") || l.contains("instagram.com") ||
        l.contains("instagr.am") || l.contains("facebook.com") ||
        l.contains("fb.watch") || l.contains("twitter.com") || l.contains("x.com")
}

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
    var estBytes = root.optLong("filesize", 0L).takeIf { it > 0L }
        ?: root.optLong("filesize_approx", 0L)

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
            val fs = f.optLong("filesize", 0L).takeIf { it > 0L } ?: f.optLong("filesize_approx", 0L)

            if (isHdrRange(dynRange)) hasHdr = true
            if (fps > maxFps) maxFps = fps
            if (fs > estBytes && vcodec != "none") estBytes = fs

            if (vcodec != "none" && height > 0) {
                val eff = if (width > 0 && height > 0) minOf(width, height) else height
                effectiveSizes.add(eff)
                if (height > bestHeight || (height == bestHeight && width > bestWidth)) {
                    bestHeight = height
                    bestWidth = width
                }
                if (ext.isNotBlank() && ext != "MHTML") videoExtsSet.add(ext)
            }
            if (acodec != "none" && ext.isNotBlank() && ext != "MHTML" && vcodec == "none") {
                audioExtsSet.add(ext)
            }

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
        if (topUrl.startsWith("http")) bestPreviewUrl = topUrl
    }

    val mergedHeaders = LinkedHashMap<String, String>()
    mergedHeaders.putAll(rootHeaders)
    mergedHeaders.putAll(bestPreviewHeaders)
    val cookieHeader = bestPreviewCookies ?: rootCookies
    if (!cookieHeader.isNullOrBlank() && mergedHeaders.keys.none { it.equals("cookie", ignoreCase = true) }) {
        mergedHeaders["Cookie"] = cookieHeader
    }

    if (audioExtsSet.isEmpty()) audioExtsSet.add("M4A")

    val tiers = listOf(
        4320 to "8K",
        2160 to "4K",
        1440 to "2K",
        1080 to "1080p",
        720 to "720p",
        480 to "480p",
        360 to "360p"
    )
    val available = mutableListOf(VideoQualityOption("best", "Terbaik", "bestvideo+bestaudio/best"))
    val maxEffective = effectiveSizes.firstOrNull()
        ?: if (bestWidth > 0 && bestHeight > 0) minOf(bestWidth, bestHeight) else bestHeight
    if (maxEffective > 0) {
        for ((tier, label) in tiers) {
            if (tier <= maxEffective + 80 && effectiveSizes.any { it in (tier - 80)..(tier + 80) }) {
                val selectorCap = if (bestHeight > bestWidth && bestWidth > 0) {
                    "bestvideo[width<=${tier + 40}]+bestaudio/best[width<=${tier + 40}]/best"
                } else {
                    "bestvideo[height<=$tier]+bestaudio/best[height<=$tier]/best"
                }
                available.add(VideoQualityOption(tier.toString(), label, selectorCap))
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
        estimatedSizeBytes = estBytes,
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

private fun formatTimestampHms(seconds: Long): String {
    val safe = seconds.coerceAtLeast(0L)
    val h = safe / 3600
    val m = (safe % 3600) / 60
    val s = safe % 60
    return String.format(Locale.getDefault(), "%02d:%02d:%02d", h, m, s)
}

private fun formatSize(bytes: Long): String {
    if (bytes <= 0L) return "—"
    val mb = bytes.toDouble() / (1024.0 * 1024.0)
    return if (mb >= 100.0) {
        String.format(Locale.getDefault(), "%.0f MB", mb)
    } else {
        String.format(Locale.getDefault(), "%.1f MB", mb)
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
                id = o.optString("id"),
                url = o.optString("url"),
                title = o.optString("title", o.optString("url")),
                label = o.optString("label"),
                sizeText = o.optString("sizeText", "—"),
                status = o.optString("status"),
                timestamp = o.optString("timestamp"),
                thumbnailUrl = o.optString("thumbnailUrl").takeIf { it.isNotBlank() }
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
                .put("title", item.title)
                .put("label", item.label)
                .put("sizeText", item.sizeText)
                .put("status", item.status)
                .put("timestamp", item.timestamp)
                .put("thumbnailUrl", item.thumbnailUrl.orEmpty())
        )
    }
    prefs.edit().putString(KEY_HISTORY, arr.toString()).apply()
}
