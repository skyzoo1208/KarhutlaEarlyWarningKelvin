# Panduan Uji Prototipe Karhutla

1. Buka aplikasi. Pilih **Masyarakat** → **Masuk** (sandi terisi dari tombol demo).
2. Buat laporan jenis Asap, deskripsi setidaknya 15 karakter, isi contoh lokasi GPS atau `5.180000`, `97.140000`, pilih waktu; sertakan foto bila aman/dalam pengujian.
3. Saat menyimpan, pastikan ada konfirmasi **disimpan di perangkat**, nomor laporan, status Menunggu Verifikasi, dan tidak ada klaim laporan diterima instansi nyata.
4. Coba tolak izin GPS; manual latitude/longitude tetap dapat dipakai.
5. Coba latitude `120` atau longitude `200`; formulir harus menolak input.
6. Coba deskripsi terlalu pendek; harus ditolak dengan pesan kesalahan.
7. Pada peta internet tersedia, ketuk posisi untuk memindahkan pin; jika jaringan tidak tersedia gunakan input manual.
8. Keluar → masuk **Admin**. Buka laporan, tekan Verifikasi. Tab Aktivitas memperlihatkan riwayat.
9. Saat status Terverifikasi, buat penugasan ke posko dan petugas demo. Pastikan status Ditugaskan.
10. Keluar → masuk **Petugas**. Laporan yang ditugaskan terlihat. Mulai Penanganan → Selesai; seluruh status dicatat.
11. Masuk kembali Masyarakat, pastikan laporan lain milik akun lain tidak terlihat dan riwayat milik sendiri terbaca.
12. Buat akun masyarakat kedua, pastikan tidak dapat melihat laporan akun warga demo.
13. Admin → Profil → Kelola area contoh: tambah area, edit nama/batas area, nonaktifkan area, buat akun petugas demo.
14. Percobaan lokasi di luar semua area, mis. latitude `-6`, longitude `110`: laporan tetap tersimpan, kandidat kosong, admin perlu memeriksa.
15. Lihat mode terang/gelap, rotasi, form saat keyboard aktif, dan scroll foto pada layar kecil.
16. Notifikasi Android: izinkan POST_NOTIFICATIONS pada Android 13+, lalu perbarui status; notif yang muncul berlabel SIMULASI.
17. Perhatikan bahwa **tidak ada push antardevice**; ini sengaja dibedakan dari persyaratan produksi.

Kriteria berhasil: aplikasi tidak crash, data lokal tersimpan, status sesuai urutan, peran tidak mengakses laporan yang tidak berhak, dan tampilan tidak menyesatkan dalam konteks kejadian nyata.
