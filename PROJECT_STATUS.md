# ZX Downloader — Status Proyek

- **Repo:** https://github.com/zx-image/zx-downloader-android
- **Package / App ID:** `com.zx.downloader`
- **Versi Terbaru:** `v0.2.0-alpha` (`versionCode = 2`)
- **Build:** GitHub Actions (`.github/workflows/build-apk.yml`) setiap push ke `main`
- **Arsitektur Target:** `arm64-v8a`
- **Dependency Inti:** `youtubedl-android:{library,ffmpeg,aria2c}:0.18.1`, `media3-exoplayer:1.4.1`, `media3-ui:1.4.1`, `coil-compose:2.6.0`

## Riwayat Perubahan
### `v0.2.0-alpha`
- Tambah **Live Video Preview** pakai Media3 ExoPlayer (auto-loop, mute default, max 720p)
- Aturan durasi preview: auto-play untuk video ≤ 5 menit, cuplikan 30 detik untuk video > 5 menit
- Tambah fallback thumbnail (`Coil`) dan tombol Mute/Stop/Putar Preview
- Resolusi dinamis sampai **2K / 4K / 8K** dengan selector `bestvideo+bestaudio/best` (tanpa kunci `[ext=mp4]`)
- Tambah **Impor / Hapus `cookies.txt`** di Pengaturan (dipakai otomatis di preview & download untuk Instagram)
- Fix escape regex `https?://\\S+` di `MainActivity.kt` dan bersihkan warning `extractNativeLibs` di `AndroidManifest.xml`

### `v0.1.0-alpha`
- Kerangka awal Kotlin/Compose, engine `yt-dlp`/`FFmpeg`/`aria2c`, Share intent, auto-update, riwayat lokal
