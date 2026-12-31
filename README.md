# ZX Downloader

Aplikasi pengunduh video & audio lokal untuk Android (Kotlin + Jetpack Compose) berbasis `yt-dlp`, `FFmpeg`, dan `aria2c` lewat `youtubedl-android`. Tidak membutuhkan server sendiri.

- **Versi Stabil Saat Ini:** `v0.6.0-alpha` (`versionCode = 7`)
- **Package / App ID:** `com.zx.downloader`
- **Arsitektur Target:** `arm64-v8a`
- **Developer:** `zx-image`

## Fitur Utama (`v0.6.0-alpha`)
- **Desain Monokrom *Borderless*:** Tanpa *border/stroke*, menggunakan permukaan *tonal* gelap (`#0F0F12` → `#1A1A1F` → `#25252C`) dengan bayangan hitam lembut (*black shadow*).
- **Logo ZX Original Rapi:** Ditempatkan dalam `ZxLogoBadge` dengan *padding* lega tanpa terpotong di Header, Splash, dan kartu Tentang.
- **Animasi Splash *Dual-Timing* & Tutorial 10 Tahap:**
  - 10 detik saat pertama kali dibuka + tur interaktif 10 tahap (`Beranda` → `Riwayat` → `Pengaturan`).
  - 5 detik saat dibuka ulang berikutnya.
  - Tutorial bisa diulangi kapan saja lewat menu Pengaturan.
- **Navigasi Bawah 3 Tab:**
  - **Beranda:** Bilah tautan satu baris, deteksi *clipboard* otomatis, ikon platform (`YT`, `TT`, `IG`, `FB`, `X`), *live preview* adaptif (9:16 / 16:9), estimasi ukuran (`~MB`), resolusi ketat sesuai video asli, **Unduh Subtitle**, dan *toggle* cepat **Audio Saja** / **Ke Galeri**.
  - **Riwayat:** Mode **Unduh Massal (*Batch Download*)** (satu tautan per baris), kartu progres unduhan aktif + tombol batal, dan daftar unduhan selesai lengkap dengan ukuran file.
  - **Pengaturan:** Kartu **Engine `yt-dlp`** dengan ikon sinkron berputar & *progress bar* animasi, Auto-Update, Kualitas Default, Mode Cepat (`aria2c`), dan Sertakan Thumbnail untuk audio.
- **Potong Klip Hemat Kuota:** Preset cepat (`15 dtk`, `30 dtk`, `45 dtk`, `1 mnt`, `Custom`) + `RangeSlider` memakai `yt-dlp --download-sections`.
- **Fallback Preview Lokal:** Otomatis mengunduh *cache* sementara untuk *preview* TikTok (≤ 90 dtk) dan YouTube 1080p (≤ 180 dtk) saat *streaming* langsung ditolak CDN.
- **Jalur Instagram:**
  - **Hidden WebView Sniffer (tanpa login)** sebagai percobaan otomatis saat `yt-dlp` ditolak.
  - **Login IG In-App** dengan pop-up peringatan transparan (tidak menyimpan username/password, tidak mengirim data ke server mana pun, hanya menyimpan `cookies.txt` lokal di HP).
  - Deteksi otomatis saat sudah masuk beranda IG + opsi impor/hapus `cookies.txt` manual.

## Build & Rilis
Build APK dijalankan otomatis lewat **GitHub Actions** (`.github/workflows/build-apk.yml`) setiap kali ada *push* ke branch `main`.
