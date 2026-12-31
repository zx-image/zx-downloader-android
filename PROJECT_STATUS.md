# ZX Downloader — Status Proyek

- **Repo:** https://github.com/zx-image/zx-downloader-android
- **Package / App ID:** `com.zx.downloader`
- **Versi Terbaru:** `v0.3.0-alpha` (`versionCode = 3`)
- **Build:** GitHub Actions (`.github/workflows/build-apk.yml`) setiap push ke `main`
- **Arsitektur Target:** `arm64-v8a`
- **Dependency Inti:** `youtubedl-android:{library,ffmpeg,aria2c}:0.18.1`, `media3-exoplayer:1.4.1`, `media3-ui:1.4.1`, `coil-compose:2.6.0`

## Riwayat Perubahan
### `v0.3.0-alpha`
- Fix scope `hasCookies` di `MainActivity.kt` agar dialog Pengaturan selalu bersih saat compile
- Rasio preview dinamis (**9:16** untuk Shorts/TikTok/Reels, **16:9** untuk landscape) dengan `RESIZE_MODE_FIT` / `ContentScale.Fit`
- Fix preview **TikTok**: gabung `http_headers` root + format spesifik + `setAllowCrossProtocolRedirects(true)`
- Panel info format lengkap di bawah preview: resolusi asli (`width×height`), badge **HDR**, badge **FPS tinggi** (60/120fps), daftar format video & audio
- Pesan error ramah untuk **Instagram** (`empty media response` / `login required`) yang langsung mengarahkan ke **Pengaturan → Impor cookies.txt**

### `v0.2.0-alpha`
- Live Video Preview (Media3 ExoPlayer), batas 5 menit / cuplikan 30 detik, resolusi dinamis 2K/4K/8K, dan impor `cookies.txt`

### `v0.1.0-alpha`
- Kerangka awal Kotlin/Compose, engine `yt-dlp`/`FFmpeg`/`aria2c`, Share intent, auto-update, riwayat lokal
