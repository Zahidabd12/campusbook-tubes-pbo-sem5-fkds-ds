# CampusBook — Modul Autentikasi dan Pengguna

Bagian pengerjaan **Zahid Abdullah Nur Mukhlihsin** untuk Tugas Besar Pemrograman Berbasis Objek (PBO): **CampusBook (Sistem Peminjaman Fasilitas Kampus)**.

## Ruang Lingkup Modul (Sesuai Pembagian Tugas & Final Class Diagram)

- **Model OOP (`com.campusbook.model`)**
  - `User` (`<<abstract>>`): atribut `# id`, `# name`, `# email`, `# passwordHash`; method `+ login() : boolean`, `+ logout() : void`, `+ getRole() : String {abstract}`.
  - `Student extends User`: atribut `- nim : String`; method `+ getRole()`, `+ createBooking()`, `+ viewHistory()`, `+ cancelBooking(id)`.
  - `Admin extends User`: atribut `- nip : String`; method `+ getRole()`, `+ approveBooking(id)`, `+ rejectBooking(id, reason)`, `+ manageFacility()`.
  - Stub domain pendukung agar kompilasi mandiri berjalan mulus & siap integrasi: `Booking`, `BookingStatus`, `Facility`.
- **Service & API Client (`com.campusbook.service`)**
  - `AuthService`: `+ login(email, password) : User`, `+ validateCredentials() : boolean`, `+ logout(User) : void`, hashing SHA-256, pemeriksaan hak akses berbasis peran (RBAC), serta dukungan mode **Lokal** (demo offline) dan **Remote PHP REST API**.
  - `ApiClient`: HTTP/JSON client berbasis `java.net.http.HttpClient` (`get`, `post`, `put`, `delete`).
- **Antarmuka JavaFX (`com.campusbook.ui`)**
  - `LoginApp`: layar login JavaFX lengkap dengan pilihan mode Lokal/PHP API dan pratinjau dashboard berbeda untuk peran **Mahasiswa** vs **Admin**.
  - `LoginController`: pemisahan logika validasi/autentikasi dari tampilan UI (*Separation of Concerns*).
- **Backend PHP REST API & Database (`backend/`, `database/`)**
  - `backend/config/database.php`: koneksi PDO MySQL.
  - `backend/api/auth/login.php` & `backend/api/auth/logout.php`: endpoint autentikasi JSON.
  - `database/users.sql`: skema tabel `users` (`id`, `name`, `email`, `password_hash`, `role`, `nim`, `nip`) + data dummy awal.
- **Pengujian Hak Akses (`src/test/java/com/campusbook/auth/AuthAccessTest.java`)**
  - Menguji abstraksi, inheritance, polymorphism, validasi kredensial, login sukses/gagal, logout, dan kontrol hak akses Mahasiswa vs Admin.

## Akun Demo

| Peran | Email | Password | NIM / NIP |
| :--- | :--- | :--- | :--- |
| Mahasiswa (`STUDENT`) | `zahid@campusbook.ac.id` | `student123` | `230101001` |
| Admin (`ADMIN`) | `admin@campusbook.ac.id` | `admin123` | `198501012010011001` |

## Cara Menjalankan

### 1. Menjalankan Pengujian Otomatis (Tanpa Maven/Library Eksternal)
```powershell
New-Item -ItemType Directory -Force -Path build/classes | Out-Null
javac -d build/classes src/main/java/com/campusbook/model/*.java src/main/java/com/campusbook/service/*.java src/main/java/com/campusbook/ui/LoginController.java src/test/java/com/campusbook/auth/AuthAccessTest.java
java -cp build/classes com.campusbook.auth.AuthAccessTest
```

### 2. Menjalankan Layar Login JavaFX
Menggunakan Maven (IntelliJ IDEA / NetBeans / VS Code):
```powershell
mvn javafx:run
```
Atau jika menggunakan JavaFX SDK lokal:
```powershell
javac --module-path "PATH_KE_JAVAFX_SDK/lib" --add-modules javafx.controls,javafx.fxml -d build/classes src/main/java/com/campusbook/model/*.java src/main/java/com/campusbook/service/*.java src/main/java/com/campusbook/ui/*.java
java --module-path "PATH_KE_JAVAFX_SDK/lib" --add-modules javafx.controls,javafx.fxml -cp build/classes com.campusbook.ui.LoginApp
```

### 3. Menjalankan Backend PHP REST API (Integrasi MySQL)
1. Import `database/users.sql` ke MySQL (phpMyAdmin / CLI).
2. Jalankan server PHP bawaan dari folder `backend/`:
   ```powershell
   php -S localhost:8000 -t backend
   ```
3. Centang opsi **Gunakan Backend PHP API** di layar login JavaFX, atau uji langsung dengan Postman ke `POST http://localhost:8000/api/auth/login.php`.
