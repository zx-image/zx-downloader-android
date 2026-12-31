# ZX Downloader — Status Proyek

- **Repo:** https://github.com/zx-image/zx-downloader-android
- **Package / App ID:** `com.zx.downloader`
- **Versi Terbaru:** `v0.4.0-alpha` (`versionCode = 4`)
- **Build:** GitHub Actions (`.github/workflows/build-apk.yml`) setiap push ke `main`
- **Arsitektur Target:** `arm64-v8a`

## Riwayat Perubahan
### `v0.4.0-alpha`
- Fix preview **TikTok** vertikal (`720×1280`): gunakan sisi terpendek `minOf(width, height) <= 720` dan prioritaskan MP4/H.264
- Teruskan field `cookies` terpisah dari JSON `yt-dlp` menjadi header `Cookie` di `DefaultHttpDataSource` ExoPlayer
- Tambah **Hidden WebView Sniffer** otomatis sebagai fallback tanpa login saat Instagram menolak `yt-dlp`
- Tambah **Pop-up Peringatan Transparansi → Login Instagram In-App** (`CookieManager` otomatis ekspor Netscape `cookies.txt` ke penyimpanan privat aplikasi)
- Tetap sediakan impor/hapus `cookies.txt` manual di Pengaturan

### `v0.3.0-alpha`
- Rasio preview dinamis (9:16 / 16:9), HDR/FPS info, header merge, fix `hasCookies`

### `v0.2.0-alpha`
- Live Video Preview (ExoPlayer), batas 5 menit / cuplikan 30 dtk, resolusi 2K–8K, impor `cookies.txt`

### `v0.1.0-alpha`
- Kerangka awal Kotlin/Compose + `youtubedl-android`
