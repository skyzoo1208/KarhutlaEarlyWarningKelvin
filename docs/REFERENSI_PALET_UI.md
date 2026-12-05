# Referensi palet Liquid Glass yang mudah dibaca

- **Teal moderat** `#1F6671`: navigasi aktif dan tombol utama.
- **Teal gelap** `#163F49`: headline di hero dan status bar.
- **Sage** `#779C86`: warna pendukung tanpa saturasi kuat.
- **Putih hangat** `#F3F7F6`: bidang dasar yang nyaman untuk daftar panjang.
- **Teks gelap** `#21373B`: informasi kejadian; bukan abu-abu terlalu pucat.
- **Amber lembut** `#83531E`: menunggu/verifikasi, tidak dipakai untuk seluruh layar.
- **Merah redup** `#A83C36`: status bahaya/tidak valid dan peringatan penting.
- **Hijau tenang** `#296D52`: status selesai.

Referensi studi: panduan warna Material Design 3 (Android Developers), hierarki peta Google Maps, dan tampilan laporan peta Watch Duty. Tidak menyalin aset atau merek mereka; konsep yang diadopsi adalah **surface tonal netral, prioritas tipografi dan informasi**, peta yang tetap terbaca, serta warna status yang semantik.

Sumber:
- https://developer.android.com/codelabs/m3-design-theming
- https://developers.google.com/maps/documentation/javascript/cloud-customization/design-resources
- https://play.google.com/store/apps/details?id=org.watchduty.app

Mode gelap di `values-night/colors.xml`. Transparansi/efek kaca diterapkan melalui drawable XML; tidak membutuhkan blur sistem atau aset beresolusi besar.
