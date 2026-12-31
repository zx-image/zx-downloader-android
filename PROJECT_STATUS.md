# ZX Downloader — Status Proyek

- **Repo:** https://github.com/zx-image/zx-downloader-android
- **Package / App ID:** `com.zx.downloader`
- **Versi Terbaru:** `v0.1.0-alpha` (`versionCode = 1`)
- **Build:** GitHub Actions (`.github/workflows/build-apk.yml`) setiap push ke `main`
- **Arsitektur Target:** `arm64-v8a` (untuk menjaga ukuran APK tetap ringkas)
- **Dependency Inti:** `io.github.junkfood02.youtubedl-android:{library,ffmpeg,aria2c}:0.18.1`

## Sudah Dibangun
- Kerangka proyek lengkap Kotlin/Compose + tema monokrom + logo ZX
- Inisialisasi engine `yt-dlp`, `FFmpeg`, dan `aria2c` secara async
- Share intent (`ACTION_SEND`), input clipboard, pilihan kualitas, progres & batal unduhan
- Auto-update `yt-dlp` (Nonaktif / Harian / Mingguan / Bulanan) + tombol update manual
- Riwayat unduhan lokal (`SharedPreferences`)

## Rencana Berikutnya
- Pengujian build pertama di GitHub Actions dan instalasi di perangkat HP
- Tambah pratinjau judul/thumbnail sebelum unduh (opsional)
- Tambah dukungan pilih folder simpan / notifikasi unduhan di background
