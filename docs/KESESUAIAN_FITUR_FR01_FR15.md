# Keterlacakan kebutuhan fungsional dari PDF

| ID | Kebutuhan dari dokumen | Implementasi dalam ZIP | Tingkat |
|---|---|---|---|
| FR-01 | Registrasi/login/logout/profil | AuthActivity, ProfileFragment, hash password SQLite | Demo lokal; belum JWT server |
| FR-02 | Jenis, deskripsi, alamat, waktu | ReportFormActivity (input dan validasi) | Ada |
| FR-03 | GPS atau pin peta | LocationManager, MapPickerActivity, input koordinat manual | Ada; peta butuh internet |
| FR-04 | Foto satu/lebih | Galeri, kamera, maks 3 foto 5 MB, preview/hapus | Ada lokal; belum S3 |
| FR-05 | Validasi dan simpan laporan | SQLite reports, nomor ID, waktu penerimaan | Ada lokal; belum konfirmasi server |
| FR-06 | Kandidat instansi via Agency Areas | point-in-polygon rect demo, prioritas cakupan | Simulasi; bukan PostGIS resmi |
| FR-07 | Assignments dan pemberitahuan | Admin memilih area + petugas demo, NotificationManager lokal | Demo; belum remote push |
| FR-08 | Admin tinjau/ubah penugasan | Admin verifikasi, tolak, buat assignment; kelola area | Sebagian; eskalasi antarinstansi penuh perlu backend |
| FR-09 | Petugas lihat tugas, verifikasi/status | Daftar dibatasi assignment, update status, catatan | Demo lokal |
| FR-10 | Riwayat status | Tabel status_histories; setiap update masuk historis | Ada |
| FR-11 | Masyarakat memantau laporan sendiri | Laporan & Aktivitas difilter pemilik | Ada lokal |
| FR-12 | Peta, daftar, filter, ringkasan | HomeFragment, ReportsFragment, MapFragment | Ada |
| FR-13 | RBAC & ownership | Pemeriksaan role/ownership di database lokal | Hanya proteksi prototipe; backend wajib untuk keamanan nyata |
| FR-14 | Retry notifikasi gagal | Desain/instruksi integrasi pada BACKEND_INTEGRATION.md | Belum dapat nyata tanpa queue Redis/BullMQ |
| FR-15 | Kelola instansi, kantor, area | AgencyActivity tambah/edit/nonaktifkan posko/area demo, tambah petugas demo | Demo; geometri resmi belum ada |

## Hal yang belum dapat dipenuhi tanpa infrastruktur produksi

**Notifikasi real-time antarpengguna dan perangkat**, sinkronisasi perubahan status langsung dari petugas lain, pengiriman ke instansi nyata, token autentikasi backend, pengunggahan foto S3, geospasial resmi PostGIS, serta worker retry. Ini memerlukan URL API, kunci/credential layanan, pengaturan server, data mitra instansi resmi, dan persetujuan prosedur. Tidak boleh disimulasikan seolah sudah berjalan pada sistem publik.
