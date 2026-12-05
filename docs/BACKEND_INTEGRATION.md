# Tahapan penghubungan ke backend resmi

Dokumen PDF mengusulkan NestJS + TypeORM + PostgreSQL/PostGIS + Redis/BullMQ + Socket.IO + S3/MinIO + HTTPS. **Tidak ada backend tersebut di dalam ZIP Android ini**.

Endpoint sesuai dokumen:

- `POST /api/v1/auth/register`
- `POST /api/v1/auth/login`
- `POST /api/v1/reports`
- `POST /api/v1/reports/:id/photos`
- `GET /api/v1/reports/mine`
- `GET /api/v1/reports/:id`
- `PATCH /api/v1/reports/:id/status`
- `GET /api/v1/agencies`
- `GET /api/v1/agency-areas`
- `POST /api/v1/assignments`
- `GET /api/v1/assignments/mine`
- `GET /api/v1/dashboard/reports-map`
- `GET /api/v1/admin/statistics`

## Langkah menuju versi operasional

1. Verifikasi ERD tujuh entitas dan relasinya dengan backend.
2. Buat migrasi database untuk `users`, `reports`, `report_photos`, `status_histories`, `assignments`, `agencies`, `agency_areas` dengan FK dan GIS poligon resmi.
3. Implementasikan JWT access/refresh token, password hashing yang layak, rate-limit, dan RBAC pada **server**, bukan hanya di UI.
4. Hubungkan setiap repository Android ke REST API HTTPS; gunakan penyimpanan aman untuk token, jangan menyimpan kata sandi. Tambahkan mekanisme draft/offline queue yang **tidak pernah menyatakan sukses sampai server mengonfirmasi**.
5. Upload foto biner ke storage S3/MinIO; validasi MIME, signature, ukuran, izin, batas total, dan privasi metadata.
6. Implementasikan routing `ST_Covers()` sebelum `ST_Distance()` berdasarkan instansi aktif yang telah diverifikasi, dengan eskalasi jika tidak ada kecocokan.
7. Implementasikan BullMQ job untuk penugasan/pengiriman, retry/backoff dan dead-letter; cegah duplikasi assignment (idempoten).
8. Implementasikan Socket.IO autentikasi ke rooms pengguna/instansi dan FCM push untuk perubahan status; catat kegagalan pengiriman dan audit di server.
9. Pastikan pesan ke instansi hanya dikirim melalui kanal yang telah disepakati secara resmi. Siapkan SOP darurat dan uji lapangan.
10. Jalankan test server, integrasi PostGIS, uji role, uji foto/jaringan putus, load test dan observability.

Hal yang sangat penting: informasi bahwa laporan **sudah diterima instansi** baru boleh ditampilkan setelah API mengembalikan identitas penerimaan/konfirmasi, bukan ketika draft berhasil disimpan lokal.
