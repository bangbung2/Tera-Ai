# Tera AI

APK Android untuk membuka halaman web **Tera AI**:
<https://www.terabox.com/ai/agent/indonesian>

## Download

- **Latest release:** <https://github.com/bangbung2/Tera-Ai/releases/latest>
- **APK v1.4.1:** <https://github.com/bangbung2/Tera-Ai/releases/download/v1.4.1/TeraAI-1.4.1.apk>
- **SHA-256:** `7e9a4e0bd65e31818fd3d8d35fe4cd50ed4fa294194e4fb8bedce8b0c08259d3`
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
- Upload file dari galeri/dokumen
- Unduhan file HTTP dan blob ke Downloads
- Izin kamera dan mikrofon saat halaman memintanya
- Tombol back mengikuti riwayat halaman
- **Mode desktop** lewat menu ⋮: memakai user-agent desktop, viewport 1280px, dan preferensi tersimpan
- **Tombol menu ⋮ bisa digeser** ke mana saja, posisinya tersimpan, dan semi-transparan saat tidak disentuh
- **Mode gelap/terang** lewat menu ⋮: tampilan halaman, chat, dan aplikasi ikut berubah, preferensi tersimpan
- **Tampilan chat ramah HP** (mode terang & gelap): chat penuh layar, header panel file ringkas, toolbar bisa digeser, file/Markdown tampil satu layar penuh
- Tombol muat ulang halaman
- Halaman error dan tombol coba lagi

## Instalasi

1. Unduh `TeraAI-1.4.1.apk` dari halaman release.
2. Buka file APK di Android.
3. Izinkan pemasangan dari sumber tidak dikenal jika diminta.

Minimal Android 7.0 (API 24). Jika sudah memasang v1.1.0 atau v1.0.0, update ke v1.4.1 bisa langsung tanpa uninstall karena ditandatangani dengan kunci yang sama.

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
