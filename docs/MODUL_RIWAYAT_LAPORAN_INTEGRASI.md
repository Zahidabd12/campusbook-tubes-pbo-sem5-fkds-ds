# CampusBook — Modul Riwayat, Laporan, dan Integrasi

Dokumentasi pengerjaan modul **Riwayat, Laporan, dan Integrasi** oleh **Al Falaq Axcellio Gais Blantran de Rozari (103102400075)** untuk Tugas Besar Pemrograman Berbasis Objek (PBO): **CampusBook (Sistem Peminjaman Fasilitas Kampus)**.

Seluruh kelas, relasi, dan struktur database disusun mengacu pada **Final Class Diagram** (Tabel 5, Tabel 6, Tabel 7) tanpa mengubah antarmuka UI JavaFX maupun Web preview yang sudah ada.

---

## 1. Ringkasan Kelas & Arsitektur

| Kelas / File | Package / Lokasi | Peran & Signature Utama |
| :--- | :--- | :--- |
| `ReportService` | `com.campusbook.service` | Layanan riwayat peminjaman per mahasiswa (urut terbaru dulu), ringkasan jumlah per status, dan pembuatan laporan teks ke konsol + `build/reports/`.<br>**Signature wajib:** `getBookingHistory(Student): List<Booking>`, `getBookingSummary(): Map<BookingStatus, Integer>`, `generateReport(): void`.<br>**Tambahan:** `countByStatus()`, `buildReportText()`, `getBookingHistory(Student, BookingStatus)`, `getBookingSummary(User)`. |
| `BookingRepository` | `com.campusbook.service` | Akses data `Booking` dengan dua mode: **(a) Lokal/in-memory** berisi 10 data demo mencakup seluruh status, dan **(b) Remote** melalui `ApiClient` ke PHP REST API.<br>**Signature wajib:** `findAll(): List<Booking>`, `findById(int): Booking`, `save(Booking): boolean`, `update(Booking): boolean`, `delete(int): boolean`.<br>**Tambahan:** `findByStudent(int)`, `findByStatus(BookingStatus)`, `findByStudentAndStatus(int, BookingStatus)`, `fetchSummary(String)`. |
| `ApiClient` | `com.campusbook.service` | Klien HTTP/JSON berbasis `java.net.http.HttpClient`. Mempertahankan `get`, `post`, `put`, `delete` yang mengembalikan `String`, ditambah penanganan status HTTP, header kustom (`X-User-Role`), `ApiResponse`, dan `ApiException` berbahasa Indonesia. Tetap kompatibel penuh dengan `AuthService` (termasuk respons HTTP 401 JSON dari `login.php`). |
| `JsonUtil` | `com.campusbook.service` | Parser (recursive-descent RFC 8259) dan serializer JSON ringan murni Java 17 tanpa library eksternal, sehingga kompilasi `javac` di `run-tests.ps1` tetap berjalan mandiri. |
| `Booking` *(additif)* | `com.campusbook.model` | Penambahan **additif** field `studentId`, getter/setter (`getStudentId`, `setStudentId`, `setId`, `setFacility`, `setStartTime`, `setEndTime`), serta constructor tambahan agar selaras dengan kolom `student_id` pada tabel `bookings`. Constructor dan method lama dipertahankan utuh. |

### Relasi Utama (Sesuai Tabel 6 Class Diagram)
- `ReportService` `-->` `BookingRepository` (*dependency*): `ReportService` membaca data peminjaman dari `BookingRepository`.
- `BookingRepository` menggunakan `ApiClient` pada mode remote untuk berkomunikasi dengan backend PHP REST API.
- `BookingRepository` ditempatkan di package `com.campusbook.service` (sejajar dengan `ApiClient` dan `AuthService`) agar skrip kompilasi JavaFX `run-ui.ps1` tetap dapat mengompilasi proyek tanpa modifikasi.

---

## 2. Database (`database/schema.sql`)

Skema lengkap tersedia pada [database/schema.sql](../database/schema.sql) tanpa menghapus `database/users.sql`. Seluruh tabel menggunakan `CREATE TABLE IF NOT EXISTS` dan data seed idempoten (`ON DUPLICATE KEY UPDATE`):

- `users`: `id`, `name`, `email`, `password_hash`, `role` (`STUDENT`/`ADMIN`), `nim`, `nip`, `created_at`
- `facilities`: `id`, `name`, `type`, `capacity`, `active`, `description`, `created_at`
- `bookings`: `id`, `student_id` (FK -> `users.id`), `facility_id` (FK -> `facilities.id`), `start_time`, `end_time`, `status` (`ENUM('PENDING','APPROVED','REJECTED','CANCELLED')`), `rejection_reason`, `created_at`

Dataset demo awal berisi 4 pengguna, 5 fasilitas, dan 10 peminjaman yang mencakup keempat status (`PENDING`: 3, `APPROVED`: 3, `REJECTED`: 2 dengan `rejection_reason`, `CANCELLED`: 2).

> **Mode Fallback Otomatis:** Apabila MySQL lokal belum aktif saat pengujian, seluruh endpoint baru (`health.php`, `bookings/history.php`, `reports/summary.php`) otomatis beralih ke data demo di `backend/lib/demo_data.php` (mengikuti pola `backend/api/auth/login.php`), sehingga integrasi tetap dapat diuji kapan saja.

---

## 3. Spesifikasi Endpoint PHP REST API

Seluruh endpoint baru mengembalikan header JSON + CORS, memakai prepared statement PDO saat MySQL aktif, serta format respons konsisten `{ "success": bool, "message": string, "data": object|null }`.

### 3.1 Health Check — `GET /api/health.php`
Memeriksa status layanan PHP dan konektivitas MySQL.

**Contoh Request:**
```http
GET /api/health.php HTTP/1.1
Host: localhost:8000
Accept: application/json
```

**Contoh Response (`200 OK` saat MySQL belum aktif):**
```json
{
  "success": true,
  "message": "Layanan API CampusBook aktif.",
  "data": {
    "service": "CampusBook PHP REST API",
    "status": "ok",
    "php_version": "8.3.37",
    "database": {
      "connected": false,
      "mode": "demo-fallback",
      "message": "Database MySQL belum aktif; endpoint menggunakan mode fallback data demo."
    },
    "timestamp": "2026-05-01T10:00:00+07:00"
  }
}
```

---

### 3.2 Riwayat Peminjaman — `GET /api/bookings/history.php`
Mengambil daftar riwayat peminjaman (urut `start_time DESC, id DESC`) hasil `JOIN` dengan tabel `facilities` (menyertakan nama, jenis, kapasitas, status aktif, deskripsi fasilitas, dan `rejection_reason`).

**Query Parameter Opsional:**
- `student_id` (bilangan bulat positif) — filter peminjaman milik mahasiswa tertentu.
- `status` (`PENDING`, `APPROVED`, `REJECTED`, atau `CANCELLED`) — filter berdasarkan status.
- `id` (bilangan bulat positif) — filter berdasarkan ID peminjaman.

**Contoh Request:**
```http
GET /api/bookings/history.php?student_id=1&status=REJECTED HTTP/1.1
Host: localhost:8000
Accept: application/json
```

**Contoh Response (`200 OK`):**
```json
{
  "success": true,
  "message": "Riwayat peminjaman berhasil dimuat.",
  "data": {
    "source": "demo-fallback",
    "filters": {
      "id": null,
      "student_id": 1,
      "status": "REJECTED"
    },
    "total": 1,
    "bookings": [
      {
        "id": 3,
        "student_id": 1,
        "student_name": "Zahid Abdullah Nur Mukhlihsin",
        "student_nim": "230101001",
        "facility_id": 3,
        "facility_name": "Auditorium Utama",
        "facility_type": "Auditorium",
        "facility_capacity": 250,
        "facility_active": true,
        "facility_description": "Auditorium utama untuk seminar, kuliah umum, dan kegiatan organisasi",
        "facility": {
          "id": 3,
          "name": "Auditorium Utama",
          "type": "Auditorium",
          "capacity": 250,
          "active": true,
          "description": "Auditorium utama untuk seminar, kuliah umum, dan kegiatan organisasi"
        },
        "start_time": "2026-05-02 09:00:00",
        "end_time": "2026-05-02 12:00:00",
        "status": "REJECTED",
        "rejection_reason": "Bentrok dengan jadwal seminar nasional fakultas",
        "created_at": "2026-04-24 14:30:00"
      }
    ]
  }
}
```

**Contoh Response Validasi Gagal (`400 Bad Request`):**
```json
{
  "success": false,
  "message": "Parameter status tidak valid. Gunakan: PENDING, APPROVED, REJECTED, atau CANCELLED.",
  "data": null
}
```

---

### 3.3 Ringkasan Laporan — `GET /api/reports/summary.php`
Mengembalikan jumlah peminjaman untuk setiap status (`PENDING`, `APPROVED`, `REJECTED`, `CANCELLED`) beserta total keseluruhan.

**Header Wajib:**
- `X-User-Role: ADMIN`

**Contoh Request:**
```http
GET /api/reports/summary.php HTTP/1.1
Host: localhost:8000
Accept: application/json
X-User-Role: ADMIN
```

**Contoh Response (`200 OK`):**
```json
{
  "success": true,
  "message": "Ringkasan laporan peminjaman berhasil dimuat.",
  "data": {
    "source": "demo-fallback",
    "by_status": {
      "PENDING": 3,
      "APPROVED": 3,
      "REJECTED": 2,
      "CANCELLED": 2
    },
    "total": 10
  }
}
```

**Contoh Response Non-Admin (`403 Forbidden`):**
```json
{
  "success": false,
  "message": "Akses ditolak. Ringkasan laporan hanya dapat diakses oleh ADMIN.",
  "data": null
}
```

**Contoh Response Tanpa Header (`401 Unauthorized`):**
```json
{
  "success": false,
  "message": "Akses memerlukan header X-User-Role (contoh: X-User-Role: ADMIN).",
  "data": null
}
```

---

## 4. Cara Menjalankan & Menguji

### 4.1 Pengujian Otomatis Java (`AuthAccessTest` + `ReportIntegrationTest`)
Mengompilasi proyek dengan `javac` tanpa library eksternal lalu menjalankan seluruh pengujian (hak akses, repository lokal, `ReportService`, `JsonUtil`, dan simulasi mode remote menggunakan `HttpServer` bawaan JDK):
```powershell
powershell -ExecutionPolicy Bypass -File .\run-tests.ps1
```

### 4.2 Demo Konsol Riwayat & Laporan (Tanpa JavaFX)
Menampilkan riwayat peminjaman mahasiswa demo, ringkasan per status, serta mencetak dan menyimpan file laporan ke `build/reports/`:
```powershell
powershell -ExecutionPolicy Bypass -File .\run-report.ps1
```
Untuk mencoba demo konsol terhadap server PHP lokal yang sedang berjalan:
```powershell
powershell -ExecutionPolicy Bypass -File .\run-report.ps1 --remote http://localhost:8000
```

### 4.3 Menjalankan Server PHP REST API Secara Manual
Gunakan executable PHP Laragon (jika `php` belum terdaftar di `PATH`):
```powershell
& "D:\laragon\bin\php\php-8.3.37-Win32-vs16-x64\php.exe" -S localhost:8000 -t backend
```
Setelah server berjalan, endpoint dapat diuji lewat browser, `Invoke-RestMethod`, atau dengan mengimpor koleksi Postman [postman/CampusBook.postman_collection.json](../postman/CampusBook.postman_collection.json).

### 4.4 Pengujian End-to-End Otomatis (PowerShell)
Skrip `tests/e2e.ps1` otomatis menyalakan `php -S`, memanggil rangkaian `health -> login -> history -> summary`, mencetak `LULUS`/`GAGAL`, lalu menghentikan proses PHP:
```powershell
powershell -ExecutionPolicy Bypass -File .\tests\e2e.ps1 -PhpPath "D:\laragon\bin\php\php-8.3.37-Win32-vs16-x64\php.exe"
```

---

## 5. Catatan Batasan & Penyederhanaan

1. **Otorisasi `X-User-Role` bersifat sementara:** Endpoint `GET /api/reports/summary.php` memeriksa peran `ADMIN` secara sederhana lewat header HTTP `X-User-Role` karena `backend/api/auth/login.php` belum menerbitkan token JWT maupun sesi server-side. Pada tahap integrasi lanjut atau produksi, header ini harus diganti dengan verifikasi token/sesi yang ditandatangani server.
2. **Ketergantungan pada stub modul anggota lain:** Modul ini dibangun dan diuji terhadap stub `Facility` (milik Asaagama) dan `Booking`/`BookingStatus` (milik Zahir). Perubahan pada `Booking.java` dibuat 100% additif (`studentId`, setter/getter, dan constructor tambahan) agar tidak memutus kode lain.
3. **Endpoint transaksi tulis peminjaman (`POST`/`PUT`/`DELETE`):** Method `save`, `update`, dan `delete` pada `BookingRepository` sudah bekerja penuh pada mode lokal dan menyiapkan panggilan HTTP ke `/api/bookings/index.php` untuk mode remote; implementasi endpoint transaksi tulis dan validasi bentrok jadwal tetap berada pada ruang lingkup modul Peminjaman & Persetujuan (Zahir).
4. **Tampilan Web preview tetap independen:** Sesuai kesepakatan tim, `backend/index.html` dan `backend/assets/*` tetap menggunakan penyimpanan demo `localStorage` dan tidak diubah maupun dihubungkan ke endpoint baru.
