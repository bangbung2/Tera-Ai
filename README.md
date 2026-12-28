# Tera AI

APK Android untuk membuka halaman web **Tera AI**:
<https://www.terabox.com/ai/agent/indonesian>

## Download

- **Latest release:** <https://github.com/bangbung2/Tera-Ai/releases/latest>
- **APK v1.4.12:** <https://github.com/bangbung2/Tera-Ai/releases/download/v1.4.12/TeraAI-1.4.12.apk>
- **SHA-256:** `99dc5ace0b19c0a5c71269d2d98434f665925eda5ebf453be2b1f07fe40cb5c4`
- **APK v1.4.11:** <https://github.com/bangbung2/Tera-Ai/releases/download/v1.4.11/TeraAI-1.4.11.apk>
- **APK v1.4.1:** <https://github.com/bangbung2/Tera-Ai/releases/download/v1.4.1/TeraAI-1.4.1.apk>
- **SHA-256:** `808b0b3f948d09fe8e73d67773a7e4903ebb0cafcf680dd4a42a56925ff113fd`
- **APK v1.4.0:** <https://github.com/bangbung2/Tera-Ai/releases/download/v1.4.0/TeraAI-1.4.0.apk>
- **APK v1.3.2:** <https://github.com/bangbung2/Tera-Ai/releases/download/v1.3.2/TeraAI-1.3.2.apk>
- **APK v1.3.1:** <https://github.com/bangbung2/Tera-Ai/releases/download/v1.3.1/TeraAI-1.3.1.apk>
- **APK v1.3.0:** <https://github.com/bangbung2/Tera-Ai/releases/download/v1.3.0/TeraAI-1.3.0.apk>
- **APK v1.2.0:** <https://github.com/bangbung2/Tera-Ai/releases/download/v1.2.0/TeraAI-1.2.0.apk>
- **APK v1.1.0:** <https://github.com/bangbung2/Tera-Ai/releases/download/v1.1.0/TeraAI-1.1.0.apk>
- **APK v1.0.0:** <https://github.com/bangbung2/Tera-Ai/releases/download/v1.0.0/TeraAI-1.0.0.apk>
- **Source code:** <https://github.com/bangbung2/Tera-Ai/tree/main/app/src/main>

## Fitur

- Membuka halaman Tera AI langsung dari aplikasi
- Login dan sesi cookie tersimpan
- Upload file dari galeri/dokumen: pemilih file sistem terbuka dan semua jenis file bisa dipilih (bukan hanya file teks)
- Unduhan file HTTP dan blob ke Downloads
- Izin kamera dan mikrofon saat halaman memintanya
- Tombol back mengikuti riwayat halaman
- **Mode desktop** lewat menu ⋮: memakai user-agent desktop, viewport 1280px, tampilan desktop pas satu layar (tidak terpotong), dan panel file/Markdown tetap terbuka layar penuh yang nyaman dibaca di HP
- **Tombol menu ⋮ bisa digeser** ke mana saja, posisinya tersimpan, dan semi-transparan saat tidak disentuh
- **Mode gelap/terang** lewat menu ⋮: tampilan halaman, chat, dan aplikasi ikut berubah, preferensi tersimpan
- **Tampilan chat ramah HP** (mode terang & gelap): chat tetap terlihat saat ada file MD/dokumen, panel samping tidak terbuka otomatis, tombol **Lihat file** di menu ⋮ untuk membuka panel kapan saja (termasuk setelah ditutup lewat tombol X situs) dan tombol **Tutup** untuk kembali ke chat, header panel file ringkas, toolbar bisa digeser
- **Tombol Daftar chat selalu tersedia** di kiri bawah untuk membuka/menutup sidebar chat, termasuk setelah ditutup lewat ikon situs; tombol **Kembali** di dalam percakapan tetap terlihat saat chat digulir
- **Blokir pelacak** lewat menu ⋮ (aktif secara default): permintaan LinkedIn Insight Tag, pixel Facebook, Pinterest, Bing, dan TikTok diblokir agar tidak mengirim telemetry klik dari WebView; bisa dimatikan kalau diperlukan
- **Cek pembaruan** lewat menu ⋮: mengecek rilis terbaru di GitHub dan langsung mengunduh APK-nya kalau ada versi baru
- Kontras mode gelap diperbaiki di popover, pilihan model, kotak input, dialog, tombol, dan ikon garis/isi; gambar yang gagal dimuat dicoba ulang dan placeholder rusak disembunyikan
- Tombol muat ulang halaman
- Halaman error dan tombol coba lagi

## Instalasi

1. Unduh `TeraAI-1.4.12.apk` dari halaman release.
2. Buka file APK di Android.
3. Izinkan pemasangan dari sumber tidak dikenal jika diminta.

Minimal Android 7.0 (API 24). Update dari versi sebelumnya ke v1.4.12 bisa langsung tanpa uninstall karena ditandatangani dengan kunci yang sama.

## Build dari source

Source code lengkap ada di repo ini:

- `app/src/main/java/com/terabox/ai/agent/MainActivity.java`
- `app/src/main/AndroidManifest.xml`
- `app/src/main/res/`

Prasyarat: JDK 17, Android SDK Platform 34, dan Build-Tools 34.0.0.

```bash
./gradlew assembleDebug
```

APK debug akan tersimpan di `app/build/outputs/apk/debug/app-debug.apk`.

Untuk build release, gunakan Android Studio atau tambahkan signing config sendiri.
Jangan pernah commit file keystore atau password ke repo.

## Catatan

APK ini membungkus halaman web Tera AI dengan WebView Android. Beberapa
penyedia login pihak ketiga dapat membatasi login di dalam WebView; gunakan
login lewat email atau nomor HP jika itu terjadi.
