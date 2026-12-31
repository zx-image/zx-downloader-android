# ZX Downloader

Aplikasi pengunduh video & audio lokal untuk Android (Kotlin + Jetpack Compose) berbasis `yt-dlp`, `FFmpeg`, dan `aria2c` lewat `youtubedl-android`. Tidak membutuhkan server sendiri.

## Fitur (`v0.3.0-alpha`)
- Tema gelap monokrom minimalis selaras dengan **ZX Grade** (`Developer by zx-image`)
- **Live Video Preview Adaptif (Media3 ExoPlayer)**
  - Rasio otomatis mengikuti video (**9:16** untuk Shorts/TikTok/Reels, **16:9** untuk landscape) dengan `RESIZE_MODE_FIT` agar tidak terpotong
  - Menggabungkan `http_headers` root + format spesifik dan mendukung *cross-protocol redirects* untuk memperbaiki preview **TikTok**
  - Auto-loop, *mute* default, resolusi preview dibatasi maksimal **720p**
  - Video **≤ 5 menit**: preview langsung *auto-play*; video **> 5 menit**: tombol **Putar Cuplikan (30 dtk)**
- **Panel Info Format, HDR & FPS**
  - Menampilkan resolusi asli (`width×height`), badge **HDR** (HDR10/DV/HLG/PQ), badge **FPS tinggi** (60/120fps), daftar wadah video (MP4/WebM/dll.), dan format audio yang tersedia
- **Resolusi Dinamis sampai 2K / 4K / 8K** tanpa kunci `[ext=mp4]` agar VP9/AV1/HDR tetap tertarik penuh dan di-remux FFmpeg
- **Impor / Hapus `cookies.txt`** di menu Pengaturan untuk menembus pembatasan login **Instagram** (dengan pesan error yang jelas)
- Mendukung **Share to ZX Downloader**, pilihan **Video (MP4)** / **Audio (MP3/M4A)**, **Auto-Update `yt-dlp`**, *toggle* `aria2c`, dan penyematan thumbnail audio

## Build Otomatis
Setiap `git push` ke branch `main` akan memicu GitHub Actions (`.github/workflows/build-apk.yml`) untuk membuat artifact **`ZX-Downloader-debug`**.
