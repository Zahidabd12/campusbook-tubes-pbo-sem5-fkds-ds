
# CampusBook - Facility Management Module

## 1. Overview

Facility Management merupakan modul pengelolaan data fasilitas kampus pada aplikasi CampusBook.

Modul ini memungkinkan administrator mengelola informasi fasilitas yang tersedia, termasuk menambahkan, melihat, mencari, memfilter, mengedit, menonaktifkan, dan mengaktifkan kembali fasilitas.

Teknologi yang digunakan:

- Java sebagai bahasa pemrograman.
- JavaFX sebagai framework antarmuka desktop.
- PHP sebagai backend REST API.
- MySQL/MariaDB sebagai database.
- JSON sebagai format pertukaran data melalui HTTP.

## 2. Ruang Lingkup Modul

Fitur yang ditangani oleh Facility Management:

1. Menampilkan daftar fasilitas.
2. Menambahkan fasilitas baru.
3. Melihat detail fasilitas.
4. Mengedit informasi fasilitas.
5. Mencari fasilitas berdasarkan nama.
6. Memfilter fasilitas berdasarkan jenis dan status.
7. Menonaktifkan fasilitas menggunakan soft delete.
8. Mengaktifkan kembali fasilitas.
9. Memvalidasi data fasilitas.
10. Mencegah penggunaan nama fasilitas yang duplikat.

Modul ini tidak menangani:

- Pemesanan fasilitas.
- Persetujuan atau penolakan booking.
- Pemeriksaan bentrok jadwal pemesanan.
- Riwayat transaksi booking.

Fitur tersebut merupakan tanggung jawab modul Booking dan modul terkait.

## 3. Struktur Data Fasilitas

Entitas `Facility` memiliki atribut:

| Atribut     | Tipe    | Keterangan                          |
| ----------- | ------- | ----------------------------------- |
| id          | Integer | Primary key dan identitas fasilitas |
| name        | String  | Nama fasilitas                      |
| type        | String  | Jenis fasilitas                     |
| capacity    | Integer | Kapasitas fasilitas                 |
| active      | Boolean | Status aktif/nonaktif               |
| description | String  | Deskripsi fasilitas                 |

Jenis fasilitas yang digunakan pada antarmuka:

- Aula
- Laboratorium
- Olahraga
- Ruangan

Kapasitas harus berupa bilangan bulat positif.

## 4. Database

### 4.1 Tabel facilities

Tabel `facilities` menyimpan informasi fasilitas kampus.

| Kolom           | Tipe Data    | Constraint                  |
| --------------- | ------------ | --------------------------- |
| id              | INT          | Primary Key, AUTO_INCREMENT |
| name            | VARCHAR(150) | NOT NULL                    |
| type            | VARCHAR(100) | NOT NULL                    |
| capacity        | INT          | NOT NULL, lebih dari 0      |
| active          | TINYINT(1)   | NOT NULL, default 1         |
| description     | TEXT         | NULL                        |
| created_at      | TIMESTAMP    | Default CURRENT_TIMESTAMP   |
| updated_at      | TIMESTAMP    | ON UPDATE CURRENT_TIMESTAMP |
| name_normalized | VARCHAR(150) | Generated Column, UNIQUE    |

### 4.2 Aturan Nama Fasilitas Unik

Nama fasilitas harus unik secara global, tanpa membedakan status aktif dan nonaktif.

Normalisasi nama menggunakan:

`LOWER(TRIM(name))`

Aturan:

- Huruf besar dan kecil dianggap sama.
- Spasi di awal dan akhir diabaikan.
- Fasilitas nonaktif tetap dianggap memiliki nama.
- Saat mengedit, fasilitas boleh mempertahankan nama miliknya sendiri.
- Nama yang sudah dimiliki fasilitas lain tidak boleh digunakan.

Contoh:

| Nama tersimpan                        | Nama yang dimasukkan                | Hasil     |
| ------------------------------------- | ----------------------------------- | --------- |
| Ruang Kelas A101                      | ruang kelas a101                    | Ditolak   |
| Ruang Kelas A101                      | Ruang Kelas A101 dengan spasi akhir | Ditolak   |
| Ruang Kelas A101                      | Laboratorium Baru                   | Diizinkan |
| Fasilitas nonaktif bernama Aula Utama | aula utama                          | Ditolak   |

### 4.3 Generated Column dan Unique Index

Database menggunakan generated column `name_normalized` yang menghasilkan nilai otomatis berdasarkan `LOWER(TRIM(name))`.

Unique index yang digunakan:

`uq_facilities_name_normalized`

SQL untuk pembuatan tabel baru:

```sql
CREATE TABLE IF NOT EXISTS facilities (
    id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(150) NOT NULL,
    type VARCHAR(100) NOT NULL,
    capacity INT NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    description TEXT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,
    name_normalized VARCHAR(150)
        GENERATED ALWAYS AS (LOWER(TRIM(name))) PERSISTENT,
    CONSTRAINT chk_facility_capacity CHECK (capacity > 0),
    UNIQUE KEY uq_facilities_name_normalized (name_normalized)
);
```

Untuk database yang sudah memiliki tabel `facilities`, migrasi dilakukan satu kali:

```sql
ALTER TABLE facilities
ADD COLUMN name_normalized VARCHAR(150)
GENERATED ALWAYS AS (LOWER(TRIM(name))) PERSISTENT,
ADD UNIQUE INDEX uq_facilities_name_normalized (name_normalized);
```

Unique index sudah berhasil dibuat dan diuji pada database CampusBook. Percobaan memasukkan `ruang kelas a101` ketika `Ruang Kelas A101` sudah tersedia ditolak MariaDB dengan error `#1062`.

## 5. Backend API

### 5.1 Struktur File

```text
backend/
├── api/
│   └── facilities/
│       └── index.php
└── config/
    └── database.php
```

File `index.php` menangani REST API untuk pengelolaan fasilitas.

### 5.2 Endpoint

Base URL lokal:

`http://localhost/campusbook-api/facilities/`

Tabel berikut menggunakan path relatif terhadap Base URL tersebut.

| Method | Path Relatif      | Fungsi                       |
| ------ | ----------------- | ---------------------------- |
| GET    | (tanpa parameter) | Mengambil seluruh fasilitas  |
| GET    | `?search=...`   | Mencari berdasarkan nama     |
| GET    | `?type=...`     | Memfilter berdasarkan jenis  |
| GET    | `?active=1`     | Mengambil fasilitas aktif    |
| GET    | `?active=0`     | Mengambil fasilitas nonaktif |
| POST   | (tanpa parameter) | Menambahkan fasilitas        |
| PUT    | `?id={id}`      | Memperbarui fasilitas        |
| DELETE | `?id={id}`      | Menonaktifkan fasilitas      |

Contoh alamat lengkap:

- GET seluruh fasilitas: `http://localhost/campusbook-api/facilities/`
- GET pencarian: `http://localhost/campusbook-api/facilities/?search=ruang`
- PUT fasilitas: `http://localhost/campusbook-api/facilities/?id=1`
- DELETE fasilitas: `http://localhost/campusbook-api/facilities/?id=1`

### 5.3 Request POST

Contoh request body:

```json
{
    "name": "Ruang Kelas Baru",
    "type": "Ruangan",
    "capacity": 35,
    "description": "Ruang untuk kegiatan perkuliahan."
}
```

Jika berhasil, API memberikan HTTP `201 Created`.

### 5.4 Request PUT

Contoh request body:

```json
{
    "name": "Ruang Kelas Baru",
    "type": "Ruangan",
    "capacity": 40,
    "active": true,
    "description": "Ruang untuk kegiatan perkuliahan."
}
```

Jika berhasil, API memberikan HTTP `200 OK`.

### 5.5 Validasi Nama Duplikat

Pemeriksaan nama dilakukan pada dua lapisan.

**Backend PHP**

Sebelum INSERT atau UPDATE, backend memeriksa nama menggunakan:

```sql
SELECT id
FROM facilities
WHERE LOWER(TRIM(name)) = LOWER(TRIM(:name))
LIMIT 1;
```

Pada proses UPDATE, ID fasilitas yang sedang diedit dikecualikan dari pemeriksaan.

**Database**

Unique index `uq_facilities_name_normalized` menjadi pengaman terakhir jika dua request dengan nama yang sama masuk hampir bersamaan.

Jika nama sudah digunakan, API memberikan:

- HTTP Status: `409 Conflict`
- JSON Response:

```json
{
    "success": false,
    "message": "Nama fasilitas sudah digunakan. Gunakan nama lain."
}
```

Backend juga menangani SQLSTATE `23000` dan error driver MariaDB `1062` untuk mengembalikan pesan duplikat yang sama.

### 5.6 Soft Delete

Penghapusan fasilitas menggunakan soft delete. Data tidak dihapus permanen, melainkan status `active` diubah menjadi `0`.

Fasilitas nonaktif tetap tersimpan dan namanya tidak boleh digunakan fasilitas baru.

## 6. Integrasi JavaFX

### 6.1 Struktur File

```text
src/main/java/com/campusbook/
├── model/
│   └── Facility.java
├── service/
│   └── FacilityService.java
└── ui/
    ├── FacilityManagementView.java
    └── LoginApp.java
```

### 6.2 Facility.java

Class `Facility` merepresentasikan objek fasilitas.

Tanggung jawab:

- Menyimpan atribut fasilitas.
- Melakukan validasi dasar.
- Menyediakan getter dan setter.
- Memperbarui data fasilitas.
- Menyediakan informasi detail fasilitas.

Pemeriksaan `isAvailable(start, end)` hanya memeriksa status aktif dan validitas waktu. Pemeriksaan bentrok jadwal booking ditangani modul Booking.

### 6.3 FacilityService.java

Class `FacilityService` bertanggung jawab terhadap komunikasi antara JavaFX dan PHP API.

Fungsi utama:

- Mengambil daftar fasilitas.
- Melakukan pencarian dan filter.
- Menambahkan fasilitas.
- Memperbarui fasilitas.
- Menonaktifkan fasilitas.
- Mengaktifkan fasilitas.

Response JSON diperiksa sebelum data digunakan. Jika API mengembalikan `success: false`, pesan dari backend diteruskan melalui exception agar dapat ditampilkan oleh UI.

### 6.4 FacilityManagementView.java

Class `FacilityManagementView` menangani tampilan dan interaksi pengguna.

Fitur antarmuka:

- Tabel fasilitas.
- Pencarian fasilitas.
- Filter jenis dan status.
- Form tambah fasilitas.
- Form edit fasilitas.
- Detail fasilitas.
- Aktivasi dan deaktivasi fasilitas.
- Pesan keberhasilan dan kesalahan.

UI dirancang untuk menampilkan pesan duplikat yang dikirim backend:

`Nama fasilitas sudah digunakan. Gunakan nama lain.`

Pengujian khusus untuk memastikan pesan tersebut tampil pada UI dicatat pada bagian 8.4.

### 6.5 LoginApp.java

`LoginApp` mengintegrasikan akses Facility Management ke aplikasi utama.

Akses menu pengelolaan fasilitas mengikuti hak akses pengguna yang telah diautentikasi.

Catatan integrasi: URL API lokal saat ini menggunakan `http://localhost/campusbook-api`. URL akhir perlu dikonfirmasi bersama anggota tim yang menangani integrasi autentikasi.

## 7. Menjalankan Project

### 7.1 Persyaratan

- Windows.
- JDK 17.
- PHP dan MySQL/MariaDB melalui XAMPP.
- Apache aktif.
- Database `campusbook`.
- Koneksi internet pada penggunaan pertama jika dependency belum tersedia.

### 7.2 Menjalankan API

1. Jalankan Apache dan MySQL pada XAMPP.
2. Pastikan database `campusbook` tersedia.
3. Pastikan konfigurasi `backend/config/database.php` sesuai dengan database lokal.
4. Pastikan endpoint dapat diakses melalui:

`http://localhost/campusbook-api/facilities/`

### 7.3 Menjalankan Pengujian Java

Jalankan dari folder utama repository:

```powershell
.\run-tests.ps1
```

Script:

- Memeriksa dependency Gson.
- Mengunduh Gson 2.13.2 dari Maven Central jika belum tersedia.
- Membuat folder `tools/lib` jika diperlukan.
- Mengompilasi class pengujian.
- Menjalankan pengujian.
- Memeriksa exit code proses.

### 7.4 Menjalankan Aplikasi JavaFX

Jalankan:

```powershell
.\run-ui.ps1
```

Script:

- Memeriksa JavaFX SDK 21.0.2.
- Mengunduh JavaFX SDK jika belum tersedia.
- Memeriksa Gson 2.13.2.
- Mengompilasi source JavaFX.
- Menjalankan `com.campusbook.ui.LoginApp`.

Dependency hasil unduhan disimpan secara lokal.

### 7.5 .gitignore

Folder `tools/` dan file `*.jar` diabaikan melalui `.gitignore`, sehingga dependency hasil unduhan tidak perlu dimasukkan ke repository.

## 8. Pengujian

### 8.1 Pengujian Java

Pengujian melalui `run-tests.ps1` menghasilkan:

| Keterangan | Hasil |
| ---------- | ----: |
| Test lulus |    37 |
| Test gagal |     0 |

Pengujian mencakup autentikasi dan otorisasi, termasuk validasi login, role, izin booking, persetujuan dan penolakan booking, logout, session, serta LoginController.

Hasil 37/0 tersebut bukan 37 pengujian khusus Facility Management.

### 8.2 Pengujian UI

Script `run-ui.ps1` telah dijalankan dan aplikasi berhasil dibuka pada pengujian.

Pengujian interaksi modul yang pernah dilakukan mencakup:

- Menampilkan fasilitas.
- Pencarian dan filter.
- Detail fasilitas.
- Tambah fasilitas.
- Edit fasilitas.
- Aktivasi dan deaktivasi.
- Perubahan data pada database.

### 8.3 Pengujian API Sebelumnya

Dokumentasi pengujian API sebelumnya mencatat enam pengujian berhasil:

1. GET seluruh fasilitas.
2. Pencarian fasilitas.
3. Filter jenis fasilitas.
4. POST fasilitas.
5. PUT fasilitas.
6. Soft DELETE fasilitas.

Dokumentasi tersebut tetap disimpan di:

`docs/testing/UJI API.md`

### 8.4 Pengujian Unique Name

Unique index telah berhasil dibuat pada database MariaDB.

Percobaan INSERT dengan nama `ruang kelas a101` ketika `Ruang Kelas A101` sudah tersedia ditolak MariaDB dengan error:

`#1062 - Duplicate entry ... for key 'uq_facilities_name_normalized'`

Pengujian berikut masih harus dilakukan setelah pembaruan backend:

| No. | Skenario                                       | Hasil yang diharapkan                    |
| --- | ---------------------------------------------- | ---------------------------------------- |
| 1   | POST nama yang sudah ada                       | HTTP 409                                 |
| 2   | POST nama sama dengan kapitalisasi berbeda     | HTTP 409                                 |
| 3   | POST nama sama dengan spasi awal/akhir         | HTTP 409                                 |
| 4   | PUT mempertahankan nama fasilitas sendiri      | HTTP 200                                 |
| 5   | PUT mengganti nama menjadi nama fasilitas lain | HTTP 409                                 |
| 6   | POST memakai nama fasilitas nonaktif           | HTTP 409                                 |
| 7   | POST nama baru                                 | HTTP 201                                 |
| 8   | UI menampilkan pesan duplikat                  | Pesan kesalahan tampil                   |
| 9   | Database setelah request ditolak               | Tidak ada baris baru atau perubahan nama |

Pengujian tersebut harus dicatat sebagai hasil baru setelah backend diperbarui, bukan dianggap lulus sebelum dijalankan.

### 8.5 Validasi Sintaks PHP

File yang diperiksa:

`backend/api/facilities/index.php`

Perintah yang dijalankan:

```powershell
& "C:\xampp\php\php.exe" -l "backend/api/facilities/index.php"
```

Hasil pengujian:

```text
No syntax errors detected in backend/api/facilities/index.php
```

**Status:** Berhasil. Tidak ditemukan kesalahan sintaks pada file PHP yang diperiksa.

## 9. Integrasi dengan Anggota Tim

Pembagian tanggung jawab modul:

| Anggota                                           | Tanggung Jawab                   |
| ------------------------------------------------- | -------------------------------- |
| Zahid Abdullah Nur Mukhlihsin                     | Authentication dan Users         |
| Gama                                              | Facility Management              |
| Muhammad Zahir Mubasyir                           | Booking dan Approval             |
| Al Falaq Axcellio Gais Blantran De Rozari (Axcel) | History, Report, dan Integration |

Koordinasi:

- Autentikasi dan role mengikuti implementasi modul Authentication.
- Booking menggunakan data fasilitas dari tabel `facilities`.
- Konflik jadwal pemesanan ditangani modul Booking.
- Integrasi akhir perlu memastikan URL API dan struktur database konsisten.

## 10. Bukti Implementasi

Bukti yang perlu disimpan untuk laporan dan presentasi:

1. Struktur tabel `facilities`.
2. Unique index `uq_facilities_name_normalized`.
3. Hasil penolakan INSERT duplikat di phpMyAdmin.
4. Response HTTP 409 dari pengujian API.
5. Pesan kesalahan duplikat pada JavaFX setelah pengujian dilakukan.
6. Hasil pengujian POST dan PUT.
7. Tampilan daftar fasilitas.
8. Tampilan form tambah dan edit.
9. Hasil pengujian aktivasi dan deaktivasi.
10. Terminal hasil `run-tests.ps1` (37 lulus, 0 gagal).
11. Bukti aplikasi berhasil dijalankan melalui `run-ui.ps1`.
12. Hasil validasi sintaks PHP (`No syntax errors detected`).

### 10.1 Lokasi Screenshot

Screenshot implementasi dan pengujian disimpan pada folder:

`docs/testing/image/`

Nama file screenshot yang tersedia:

- `1796990877574.png`
- `Screenshot 2026-12-11 200415.png`
- `Screenshot 2026-12-11 200452.png`
- `Screenshot 2026-12-11 200506.png`

Setiap screenshot digunakan sebagai bukti sesuai aktivitas atau hasil pengujian yang ditampilkan.

Simpan bukti tambahan pada folder dokumentasi atau folder laporan project.

## 11. Catatan Pengembangan

- Nama fasilitas harus unik secara global, termasuk fasilitas nonaktif.
- Penghapusan menggunakan soft delete.
- Database menjadi pengaman akhir untuk integritas nama fasilitas.
- Backend menyediakan pesan error yang dapat dipahami pengguna.
- Pengujian integrasi akhir perlu dilakukan setelah semua modul digabungkan.
- Tanggung jawab modul Booking tetap terpisah dari Facility Management.
