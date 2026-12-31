# ZX Downloader

Aplikasi pengunduh video & audio lokal untuk Android (Kotlin + Jetpack Compose) berbasis `yt-dlp`, `FFmpeg`, dan `aria2c` lewat `youtubedl-android`. Tidak membutuhkan server sendiri.

## Fitur (`v0.4.0-alpha`)
- Tema gelap monokrom minimalis selaras dengan **ZX Grade** (`Developer by zx-image`)
- **Fix Preview TikTok (720×1280 Vertikal + Cookie Token):**
  - Batas preview 720p sekarang memakai **sisi terpendek** (`minOf(width, height) <= 720`) agar video vertikal TikTok/Shorts tetap terpilih dan memprioritaskan codec H.264/AVC MP4
  - Mengirim field `cookies` terpisah dari JSON `yt-dlp` ke header `Cookie` di ExoPlayer
- **Jalur Instagram Ramah Awam:**
  - **Hidden WebView Sniffer (tanpa login):** otomatis mencoba menangkap URL `.mp4` saat `yt-dlp` ditolak Instagram
  - **Login Instagram In-App** dengan **pop-up peringatan transparansi** (login langsung ke `instagram.com`, tidak menyimpan username/password, hanya menyimpan `cookies.txt` lokal di HP, dan disarankan pakai akun cadangan)
  - Opsi manual **Impor / Hapus `cookies.txt`** tetap tersedia di Pengaturan
- **Live Video Preview Adaptif (Media3 ExoPlayer):** rasio 9:16 / 16:9 otomatis, auto-loop, *mute* default, auto-play ≤ 5 menit, cuplikan 30 dtk > 5 menit
- **Panel Info Format, HDR & FPS Tinggi** + resolusi dinamis sampai **8K / 4K / 2K**
