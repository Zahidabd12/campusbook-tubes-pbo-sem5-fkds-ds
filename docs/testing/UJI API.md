
# Pengujian API - Facility Management

**Proyek:** CampusBook
**Modul:** Facility Management
**Tools:** Thunder Client, XAMPP, MariaDB
**Tanggal Pengujian:** 9 Desember 2026

## Hasil Pengujian

| No. | Pengujian                          | Method | Hasil    |
| --- | ---------------------------------- | ------ | -------- |
| 1   | Menampilkan seluruh fasilitas      | GET    | Berhasil |
| 2   | Mencari fasilitas berdasarkan nama | GET    | Berhasil |
| 3   | Filter berdasarkan jenis fasilitas | GET    | Berhasil |
| 4   | Menambahkan fasilitas baru         | POST   | Berhasil |
| 5   | Mengubah data fasilitas            | PUT    | Berhasil |
| 6   | Menonaktifkan fasilitas            | DELETE | Berhasil |

## Detail Pengujian

### 1. GET - Menampilkan Fasilitas

- Endpoint: `/facilities/`
- Hasil: Berhasil menampilkan 10 data fasilitas.
- Status: LULUS.

### 2. SEARCH - Pencarian Fasilitas

- Endpoint: `/facilities/?search=Basket`
- Hasil: Menampilkan Lapangan Basket.
- Status: LULUS.

### 3. FILTER - Jenis Fasilitas

- Endpoint: `/facilities/?type=Olahraga`
- Hasil: Menampilkan Lapangan Basket dan Lapangan Futsal.
- Status: LULUS.

### 4. CREATE - Menambahkan Fasilitas

- Method: POST.
- Data: Ruang Praktikum PBO.
- ID: 11.
- Kapasitas: 25.
- Hasil: Data berhasil ditambahkan.
- Status: LULUS.

### 5. UPDATE - Mengubah Fasilitas

- Method: PUT.
- ID: 11.
- Perubahan kapasitas: 25 menjadi 35.
- Hasil: Data berhasil diperbarui.
- Status: LULUS.

### 6. DELETE - Menonaktifkan Fasilitas

- Method: DELETE.
- ID: 11.
- Hasil: Fasilitas berhasil dinonaktifkan (`active = 0`).
- Catatan: Menggunakan soft delete, bukan penghapusan permanen.
- Status: LULUS.

## Kesimpulan

Berdasarkan enam pengujian yang dilakukan menggunakan Thunder Client, seluruh endpoint utama Facility Management berhasil dijalankan. API dapat menampilkan, mencari, memfilter, menambahkan, memperbarui, dan menonaktifkan data fasilitas.

```log
Login Success

---------------- Running Request: ----------------
Request Url: http://localhost/campusbook-api/facilities/
Method: GET
Request Headers:
{
  "Accept": "*/*",
  "User-Agent": "Thunder Client (https://www.thunderclient.com)"
}


---------------- Running Request: ----------------
Request Url: http://localhost/campusbook-api/facilities/?search=Basket
Method: GET
Request Headers:
{
  "Accept": "*/*",
  "User-Agent": "Thunder Client (https://www.thunderclient.com)"
}


---------------- Running Request: ----------------
Request Url: http://localhost/campusbook-api/facilities/?type=Olahraga
Method: GET
Request Headers:
{
  "Accept": "*/*",
  "User-Agent": "Thunder Client (https://www.thunderclient.com)"
}


---------------- Running Request: ----------------
Request Url: http://localhost/campusbook-api/facilities/
Method: POST
Request Headers:
{
  "Accept": "*/*",
  "Content-Type": "application/json",
  "User-Agent": "Thunder Client (https://www.thunderclient.com)"
}
Request Body:
{
  "name": "Ruang Praktikum PBO",
  "type": "Ruangan",
  "capacity": 25,
  "description": "Fasilitas untuk pengujian API CampusBook."
}


---------------- Running Request: ----------------
Request Url: http://localhost/campusbook-api/facilities/?id=11
Method: PUT
Request Headers:
{
  "Accept": "*/*",
  "Content-Type": "application/json",
  "User-Agent": "Thunder Client (https://www.thunderclient.com)"
}
Request Body:
{
  "name": "Ruang Praktikum PBO",
  "type": "Ruangan",
  "capacity": 35,
  "active": true,
  "description": "Fasilitas untuk pengujian API CampusBook."
}


---------------- Running Request: ----------------
Request Url: http://localhost/campusbook-api/facilities
Method: GET
Request Headers:
{
  "Accept": "*/*",
  "Content-Type": "application/json",
  "User-Agent": "Thunder Client (https://www.thunderclient.com)"
}
Request Body:
{
  "name": "Ruang Praktikum PBO",
  "type": "Ruangan",
  "capacity": 35,
  "active": true,
  "description": "Fasilitas untuk pengujian API CampusBook."
}

Redirected to Url: http://localhost/campusbook-api/facilities/

---------------- Running Request: ----------------
Request Url: http://localhost/campusbook-api/facilities/?id=11
Method: DELETE
Request Headers:
{
  "Accept": "*/*",
  "Content-Type": "application/json",
  "User-Agent": "Thunder Client (https://www.thunderclient.com)"
}
Request Body:
{
  "name": "Ruang Praktikum PBO",
  "type": "Ruangan",
  "capacity": 35,
  "active": true,
  "description": "Fasilitas untuk pengujian API CampusBook."
}


---------------- Running Request: ----------------
Request Url: http://localhost/campusbook-api/facilities/
Method: GET
Request Headers:
{
  "Accept": "*/*",
  "Content-Type": "application/json",
  "User-Agent": "Thunder Client (https://www.thunderclient.com)"
}
Request Body:
{
  "name": "Ruang Praktikum PBO",
  "type": "Ruangan",
  "capacity": 35,
  "active": true,
  "description": "Fasilitas untuk pengujian API CampusBook."
}
```
