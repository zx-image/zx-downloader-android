# ZX Downloader

Aplikasi pengunduh video & audio lokal untuk Android (Kotlin + Jetpack Compose) berbasis `yt-dlp`, `FFmpeg`, dan `aria2c` lewat `youtubedl-android`. Tidak membutuhkan server sendiri.

## Fitur (`v0.2.0-alpha`)
- Tema gelap monokrom minimalis selaras dengan **ZX Grade** (`Developer by zx-image`)
- **Live Video Preview (Media3 ExoPlayer)** — otomatis looping, *mute* default, resolusi preview dibatasi maksimal **720p**
  - Video **≤ 5 menit**: preview langsung *auto-play*
  - Video **> 5 menit**: tampil thumbnail + durasi, dengan tombol **Putar Cuplikan (30 dtk)**
- **Resolusi dinamis sampai 2K / 4K / 8K** (membaca daftar resolusi asli video via `yt-dlp -J` dan melepas kunci `[ext=mp4]` agar FFmpeg me-remux VP9/AV1 ke MP4)
- **Impor / Hapus `cookies.txt`** di menu Pengaturan untuk membantu unduhan **Instagram**
- Mendukung **Share to ZX Downloader** langsung dari menu Bagikan Android
- Pilihan format **Video (MP4)** dan **Audio (MP3 / M4A)**
- Opsi **Auto-Update `yt-dlp`** (Nonaktif / Harian / Mingguan / Bulanan) + tombol update manual
- Opsi akselerasi `aria2c` dan penyematan thumbnail audio
- Hasil tersimpan ke folder `Download/ZXDownloader`

## Build Otomatis
Setiap `git push` ke branch `main` akan memicu GitHub Actions (`.github/workflows/build-apk.yml`) untuk membuat artifact **`ZX-Downloader-debug`**.
