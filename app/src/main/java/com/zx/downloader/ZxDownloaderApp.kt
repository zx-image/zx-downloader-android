package com.zx.downloader

import android.app.Application
import com.yausername.aria2c.Aria2c
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

sealed interface EngineState {
    data object Initializing : EngineState
    data class Ready(val ytdlpVersion: String) : EngineState
    data class Error(val message: String) : EngineState
}

class ZxDownloaderApp : Application() {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _engineState = MutableStateFlow<EngineState>(EngineState.Initializing)
    val engineState: StateFlow<EngineState> = _engineState

    override fun onCreate() {
        super.onCreate()
        initEngine()
    }

    fun initEngine() {
        _engineState.value = EngineState.Initializing
        appScope.launch {
            try {
                YoutubeDL.getInstance().init(this@ZxDownloaderApp)
                runCatching { FFmpeg.getInstance().init(this@ZxDownloaderApp) }
                runCatching { Aria2c.getInstance().init(this@ZxDownloaderApp) }
                val ver = runCatching { YoutubeDL.getInstance().version(this@ZxDownloaderApp) }
                    .getOrNull() ?: "unknown"
                _engineState.value = EngineState.Ready(ver)
            } catch (e: Throwable) {
                _engineState.value = EngineState.Error(e.message ?: "Gagal inisialisasi engine")
            }
        }
    }

    fun refreshVersion() {
        appScope.launch {
            val ver = runCatching { YoutubeDL.getInstance().version(this@ZxDownloaderApp) }
                .getOrNull() ?: "unknown"
            _engineState.value = EngineState.Ready(ver)
        }
    }
}
