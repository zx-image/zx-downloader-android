package com.zx.downloader

import android.Manifest
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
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

private const val VERSION_LABEL = "v0.1.0-alpha"
private const val DEVELOPER_LABEL = "Developer by zx-image"

enum class DownloadMode(val label: String) {
    VIDEO("Video (MP4)"),
    AUDIO("Audio (MP3/M4A)")
}

enum class VideoQuality(val label: String, val selector: String) {
    BEST("Terbaik", "bestvideo[ext=mp4]+bestaudio[ext=m4a]/best[ext=mp4]/best"),
    P1080("1080p", "bestvideo[height<=1080][ext=mp4]+bestaudio[ext=m4a]/best[height<=1080][ext=mp4]/best"),
    P720("720p", "bestvideo[height<=720][ext=mp4]+bestaudio[ext=m4a]/best[height<=720][ext=mp4]/best"),
    P480("480p", "bestvideo[height<=480][ext=mp4]+bestaudio[ext=m4a]/best[height<=480][ext=mp4]/best")
}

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

    var urlInput by remember { mutableStateOf("") }
    var mode by remember { mutableStateOf(DownloadMode.VIDEO) }
    var videoQuality by remember { mutableStateOf(VideoQuality.BEST) }
    var audioQuality by remember { mutableStateOf(AudioQuality.MP3) }

    var isDownloading by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    var statusText by remember { mutableStateOf("Tempel tautan untuk mulai mengunduh") }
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

    val history = remember { mutableStateListOf<HistoryItem>().apply { addAll(loadHistory(prefs)) } }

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

    // Consume share intent link
    LaunchedEffect(incomingUrl) {
        if (incomingUrl.isNotBlank()) {
            urlInput = incomingUrl
            statusText = "Tautan siap diunduh"
            onIncomingConsumed()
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

        val pid = "zx_${System.currentTimeMillis()}"
        currentProcessId = pid
        isDownloading = true
        progress = 0f
        statusText = "Menganalisis tautan..."

        val formatLabel = if (mode == DownloadMode.VIDEO) {
            "MP4 ${videoQuality.label}"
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
                        addOption("-o", "${outDir.absolutePath}/%(title).80s [%(id)s].%(ext)s")
                        if (useAria2) {
                            addOption("--downloader", "libaria2c.so")
                            addOption("--external-downloader-args", "aria2c:--summary-interval=1")
                        }
                        if (mode == DownloadMode.VIDEO) {
                            addOption("-f", videoQuality.selector)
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

                    // Trigger media scanner so downloads show immediately in Gallery/Files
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(dotColor)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(engineLabel, fontSize = 12.sp, color = TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (isUpdating) {
                Text("Updating...", fontSize = 11.sp, color = TextInk)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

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
                        statusText = "Tautan ditempel dari clipboard"
                    }
                },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text("Tempel", fontSize = 12.sp, color = TextInk)
            }
            OutlinedButton(
                onClick = {
                    urlInput = ""
                    progress = 0f
                    statusText = "Siap"
                },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text("Hapus", fontSize = 12.sp, color = TextMuted)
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
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (mode == DownloadMode.VIDEO) {
                VideoQuality.entries.forEach { q ->
                    val selected = videoQuality == q
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) AccentWhite else BgChip)
                            .border(1.dp, if (selected) AccentWhite else BorderLine, RoundedCornerShape(10.dp))
                            .clickable { videoQuality = q }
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
            } else {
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

        Spacer(modifier = Modifier.height(18.dp))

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
            maxLines = 2,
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
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(history, key = { it.id }) { item ->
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
                                statusText = "Tautan disalin ulang dari riwayat"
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
    }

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

                Spacer(modifier = Modifier.height(12.dp))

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
