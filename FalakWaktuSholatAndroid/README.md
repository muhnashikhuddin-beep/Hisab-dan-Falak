# Falak & Waktu Sholat — Proyek Android APK + Widget Layar Utama

Proyek Android ini membungkus aplikasi **Falak & Waktu Sholat** Anda ke dalam aplikasi Android (`WebView` offline) yang terhubung langsung dengan **Widget Layar Utama HP** melalui `AndroidWidgetBridge`.

## Fitur Widget Layar HP
1. **Jam WIB / WIS** — Otomatis mengikuti pengaturan sistem waktu (`WIB`/`WITA`/`WIT` atau `WIS` 12 jam) serta koordinat lokasi dari aplikasi.
2. **Hari dan Tanggal** — Menampilkan hari, pasaran Jawa, tanggal Masehi, dan tanggal Hijriyah.
3. **Sisa Waktu Sholat ke Sholat Selanjutnya** — Menghitung jadwal sholat hari ini (termasuk koreksi ikhtiyat & tafawut) dan menampilkan hitung mundur ke waktu sholat berikutnya.
4. **Agenda Hari Ini** — Tersinkronisasi otomatis setiap kali Anda menambah, mengedit, atau menghapus agenda di dalam aplikasi.

## Cara Build Menjadi File `.apk`

### Opsi A: Menggunakan Android Studio (Lokal)
1. Ekstrak file ZIP ini.
2. Buka **Android Studio** -> **Open** -> pilih folder `FalakWaktuSholatAndroid`.
3. Tunggu proses Gradle Sync selesai.
4. Klik menu **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
5. File `app-debug.apk` siap diinstal ke HP Android Anda.

### Opsi B: Menggunakan GitHub Actions (Tanpa Install Android Studio)
1. Buat repository baru di GitHub dan unggah seluruh isi folder ini.
2. Buka tab **Actions** -> pilih workflow **Build Android APK** -> klik **Run workflow**.
3. Setelah selesai, unduh file `.apk` pada bagian **Artifacts** (`FalakWaktuSholat-debug-apk`).

## Cara Memasang Widget di Layar HP
1. Instal `.apk` dan buka aplikasi **Falak & Waktu Sholat** minimal satu kali agar pengaturan awal tersinkronisasi ke widget.
2. Tekan lama area kosong di layar utama HP -> pilih **Widget**.
3. Cari **Widget Falak & Sholat** -> seret ke layar utama HP Anda.
