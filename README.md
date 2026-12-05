# Rancang Bangun Aplikasi Pelaporan Dini Kebakaran Hutan dan Lahan Berbasis Android Menggunakan Location-Based Service dan Notifikasi Real-Time

## Nama aplikasi: SIAGA KARHUTLA

Proyek Android Studio **Kotlin + XML** ini merupakan konversi konseptual dari dokumen *Rancangan Sistem Peringatan Dini Karhutla React/TS* (25 halaman, terlampir dalam folder `docs/`). Desain mobile-first memakai gaya **Liquid Glass yang terkendali**: latar kabut hijau/biru, kartu kaca transparan lembut, tipografi gelap berkontras, aksen teal dan sage, status kuning lembut/merah lembut. Tidak ada emoji, pop-up dekoratif berlebihan, atau animasi mencolok.

**PENTING — BATAS KEMAMPUAN:** Ini adalah **prototipe Android yang dapat menjalankan seluruh alur inti secara lokal**, BUKAN sistem keselamatan publik yang sudah beroperasi. Dokumen rancangan hanya merinci arsitektur React/NestJS/PostGIS/Redis/Socket.IO; tidak menyediakan source backend, API URL, data wilayah resmi, token push, integrasi instansi, maupun kontrak layanan resmi. Aplikasi **tidak mengirim laporan ke instansi pemerintah, tidak melakukan sinkronisasi lintas perangkat, dan tidak menerima push server real-time**. Seluruh pemberitahuan di perangkat adalah **simulasi lokal**, bukan notifikasi resmi. Jangan menggunakan aplikasi ini sebagai satu-satunya media pelaporan keadaan darurat. Keterangan tersebut juga tampil berulang di antarmuka aplikasi.

## Import di Android Studio (laptop lain)

1. Ekstrak file `KarhutlaEarlyWarningKelvin.zip`.
2. Jalankan **Android Studio → Open**, kemudian pilih folder `KarhutlaEarlyWarningKelvin` (yang berisi `settings.gradle`, `gradlew`, dan folder `app`).
3. Pilih **Gradle JDK 17** pada Settings > Build, Execution, Deployment > Build Tools > Gradle.
4. Pastikan **Android SDK Platform 34** terpasang. Internet dibutuhkan untuk Gradle/AndroidX/Maven pertama kali.
5. Tunggu Gradle Sync, lalu jalankan konfigurasi `app` pada emulator/perangkat Android **API 26+**.
6. Akses internet diperlukan untuk **peta OpenStreetMap + Leaflet CDN**. Bila offline, latitude/longitude masih dapat diisi manual.

**Versi konsisten dengan proyek sebelumnya:** Gradle 8.7, Android Gradle Plugin 8.5.2, Kotlin 1.9.24, Java/JDK 17, compile/target SDK 34, minSdk 26.

### Catatan khusus Gradle Wrapper

Lingkungan pembuatan tidak memiliki Android SDK dan tidak memiliki akses distribusi Gradle saat pembuatan. Oleh sebab itu, folder `gradle/wrapper/` menyertakan **bootstrap Java launcher** kompatibel JDK 17 yang mengunduh distribusi **Gradle 8.7 dari services.gradle.org** saat pertama dijalankan, bukan JAR wrapper resmi Gradle. Kode bootstrap tersedia di `gradle/wrapper/bootstrap-src/...` untuk diaudit. Tidak ada folder `build/`, `local.properties`, atau `.gradle/` yang ikut dimasukkan. Kompilasi APK dan emulator **belum terverifikasi** di lingkungan ini; silakan lakukan build melalui Android Studio untuk memvalidasi dependensi di laptop Anda.

## Akun demo

| Peran | Email | Password |
|---|---|---|
| Masyarakat | `warga@demo.example` | `Demo12345` |
| Admin simulasi | `admin@demo.example` | `Demo12345` |
| Petugas simulasi | `petugas@demo.example` | `Demo12345` |

Di halaman masuk, tekan tombol peran untuk mengisi email dan password demo. Anda juga bisa membuat akun **Masyarakat** melalui menu Daftar. Password tersimpan di SQLite sebagai hash PBKDF2+salt, bukan plaintext; akun contoh tetap harus dianggap **untuk demonstrasi**, bukan autentikasi produksi. Sesi menyimpan ID pengguna lokal saja.

## Alur demonstrasi menyeluruh

1. **Masuk sebagai masyarakat**. Pada Beranda ketuk **Buat laporan**.
2. Isi indikasi (asap/api/lain), deskripsi minimal 15 karakter, waktu pengamatan, dan alamat opsional. Pilih posisi melalui **GPS**, **peta pin**, atau **input koordinat manual**.
3. Opsional: pilih maksimal 3 foto dari galeri atau kamera. Foto disimpan di direktori privat aplikasi dan direferensikan oleh entitas `report_photos`.
4. Periksa ringkasan dan konfirmasi **Simpan lokal**. Nomor laporan, lokasi, status **Menunggu Verifikasi**, dan riwayat awal tersimpan di SQLite. **TIDAK ADA PENGIRIMAN RESMI**.
5. **Keluar, lalu masuk sebagai admin simulasi**. Buka tab Laporan → pilih laporan → **Verifikasi** (atau **Tidak Valid / Duplikat** dengan alasan). Sistem menulis Status Histories.
6. Setelah status terverifikasi, pilih **Buat penugasan simulasi**. Admin dapat memilih instansi contoh dan petugas demo. Rekomendasi awal memakai perpotongan titik dengan poligon area persegi contoh, **bukan wilayah kewenangan terverifikasi**.
7. **Keluar, lalu masuk sebagai petugas simulasi**. Tab Laporan menampilkan tugas yang di-assign untuk akun tersebut. Buka detail → **Mulai penanganan** → **Selesaikan** atau tandai **Tidak Valid** dengan alasan.
8. **Kembali sebagai masyarakat**: laporan milik akun tersebut menampilkan status akhir dan seluruh jejak perubahan. Tab Aktivitas menampilkan riwayat, dan notifikasi Android lokal dapat tampil jika izin diberikan saat perubahan dilakukan pada perangkat ini.
9. Tab **Peta** menampilkan titik-titik laporan yang **boleh diakses oleh akun**, tidak menampilkan laporan privat kepada pengguna lain.
10. Admin dapat membuka **Akun → Kelola instansi simulasi** untuk menambah/mengedit/nonaktifkan area uji dan membuat akun petugas baru.

## Struktur file

```text
KarhutlaEarlyWarningKelvin/
├── app/src/main/
│   ├── AndroidManifest.xml
│   ├── assets/fire_map.html           # Leaflet + OSM, pin interaktif, marker laporan
│   ├── java/com/kelvin/karhutla/
│   │   ├── AuthActivity.kt            # Masuk/daftar dan tiga akun demo
│   │   ├── MainActivity.kt            # Navigasi bawah 5 tab
│   │   ├── HomeFragment.kt            # Beranda, ringkasan, daftar terbaru
│   │   ├── ReportsFragment.kt         # Daftar dan filter status
│   │   ├── MapFragment.kt             # Peta laporan sesuai RBAC lokal
│   │   ├── UpdatesFragment.kt         # Jejak aktivitas status
│   │   ├── ProfileFragment.kt         # Profil, tema, logout, admin
│   │   ├── ReportFormActivity.kt      # GPS, peta, foto, validasi, konfirmasi
│   │   ├── ReportDetailActivity.kt    # Detail laporan, status, tugas, riwayat
│   │   ├── MapPickerActivity.kt       # Pilih titik pin tanpa browser luar
│   │   ├── AgencyActivity.kt          # Pengelolaan posko/wilayah contoh
│   │   ├── FireDatabase.kt            # 7 entitas SQLite sesuai ERD, data dummy
│   │   ├── Models.kt                  # Model + aturan geospasial dan status
│   │   ├── AppUi.kt                   # Komponen tampilan & notifikasi lokal
│   │   └── ...
│   ├── res/layout/                    # UI berbasis XML Material
│   ├── res/drawable/                  # Vector icons, gelas, warna status
│   └── res/values(-night)/           # Warna terang/gelap dan tema
├── app/src/test/                    # Tes aturan koordinat/routing/status
├── docs/                            # Acuan PDF + checklist dan integrasi backend
├── gradle/wrapper/                  # Bootstrap Gradle 8.7 yang dapat diaudit
├── gradlew, gradlew.bat
└── README.md
```

## Konsep routing dan status

Aturan status: **Menunggu Verifikasi → Terverifikasi → Ditugaskan → Dalam Penanganan → Selesai**. Status **Tidak Valid / Duplikat** dapat dipakai sebagai pengecualian dengan alasan wajib. Perubahan status dicatat dalam entitas `status_histories` menggunakan akun pencatat.

Rekomendasi instansi menggunakan **point-in-polygon** pada area DEMO yang disimpan sebagai koordinat persegi di `agency_areas`; algoritma memilih cakupan dengan area lebih spesifik dulu. Jika tidak cocok, laporan **tetap disimpan** tetapi ditandai belum ada wilayah rekomendasi dan perlu peninjauan admin. Untuk produksi, algoritma pada dokumen meminta **PostGIS ST_Covers dan ST_Distance**, cakupan resmi, serta kebijakan eskalasi. Implementasi Android ini **bukan pengganti** routing resmi tersebut.

## Desain dan referensi

- **Material Design 3 — Android Developers:** gunakan peran warna yang konsisten dan pasangan warna berkontras, bukan semua elemen berwarna tajam. https://developer.android.com/codelabs/m3-design-theming
- **Google Maps:** pola peta minimalis, teal, dan prioritas kejelasan layer. https://developers.google.com/maps/documentation/javascript/cloud-customization/design-resources
- **Watch Duty:** antarmuka peta-first dan status kejadian tanpa dekorasi berlebihan; **referensi prinsip keterbacaan**, bukan menyalin ilustrasi/aset merek. https://play.google.com/store/apps/details?id=org.watchduty.app

Palet pilihan: teal `#1F6671` untuk aksi utama, hijau sage `#779C86` untuk elemen pendukung, putih hangat `#F3F7F6` untuk bidang layar, teks `#21373B`, kuning hangat `#83531E` untuk menunggu, merah redup `#A83C36` untuk bahaya, dan hijau `#296D52` untuk status selesai. Ada tema gelap otomatis pada opsi Akun. Gaya Liquid Glass bersifat **frosted/translucent XML**, bukan blur waktu nyata khas iOS.

## Catatan produksi

Sebelum dipakai publik, implementasikan NestJS backend, PostgreSQL/PostGIS, Redis/BullMQ, Socket.IO/FCM, autentikasi JWT serta RBAC *di backend*, pengunggahan foto S3/MinIO, verifikasi batas wilayah dan kontak instansi, persetujuan resmi penerima, sertifikat TLS, antrean retry dan audit notifikasi, penyaringan spam dan validasi server, kebijakan privasi, SOP tanggap darurat serta pengujian keselamatan. **Tidak ada klaim bahwa prototipe sudah terhubung dengan pemerintah.**

Lihat folder `docs/` untuk keterlacakan kebutuhan FR-01 s.d. FR-15 dan skenario uji dari dokumen.
