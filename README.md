# ZX Downloader

Aplikasi pengunduh video & audio lokal untuk Android (Kotlin + Jetpack Compose) berbasis `yt-dlp`, `FFmpeg`, dan `aria2c` lewat `youtubedl-android`. Tidak membutuhkan server sendiri.

## Fitur Awal (`v0.1.0-alpha`)
- Tema gelap monokrom minimalis selaras dengan **ZX Grade** (`Developer by zx-image`)
- Mendukung tautan dari YouTube, Instagram, TikTok, Facebook, X/Twitter (dan situs lain yang didukung `yt-dlp`)
- Mendukung **Share to ZX Downloader** langsung dari menu Bagikan Android
- Pilihan format **Video (MP4: Terbaik / 1080p / 720p / 480p)** dan **Audio (MP3 / M4A)**
- Opsi **Auto-Update `yt-dlp`** (Nonaktif / Harian / Mingguan / Bulanan) + tombol update manual
- Opsi akselerasi `aria2c` dan penyematan thumbnail audio
- Hasil tersimpan ke folder `Download/ZXDownloader`

## Build Otomatis
Setiap `git push` ke branch `main` akan memicu GitHub Actions (`.github/workflows/build-apk.yml`) untuk membuat artifact **`ZX-Downloader-debug`**.
