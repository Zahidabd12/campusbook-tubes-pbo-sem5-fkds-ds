-- Skema Database Lengkap untuk CampusBook (Sistem Peminjaman Fasilitas Kampus)
-- Sinkron dengan Tabel 3 (Rancangan Database) & Final Class Diagram:
--   users, facilities, bookings (dengan Foreign Key dan rejection_reason)
-- Catatan: database/users.sql tetap dipertahankan untuk kompatibilitas modul Autentikasi.

CREATE DATABASE IF NOT EXISTS campusbook
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE campusbook;

-- 1. Tabel Pengguna (User / Student / Admin)
CREATE TABLE IF NOT EXISTS users (
    id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    email VARCHAR(150) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role ENUM('STUDENT', 'LECTURER', 'ADMIN') NOT NULL DEFAULT 'STUDENT',
    nim VARCHAR(30) NULL,
    nip VARCHAR(30) NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2. Tabel Fasilitas Kampus (Facility)
CREATE TABLE IF NOT EXISTS facilities (
    id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    type VARCHAR(80) NOT NULL,
    capacity INT NOT NULL DEFAULT 1,
    active TINYINT(1) NOT NULL DEFAULT 1,
    description TEXT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_facilities_type (type),
    INDEX idx_facilities_active (active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 3. Tabel Peminjaman Fasilitas (Booking & BookingStatus)
CREATE TABLE IF NOT EXISTS bookings (
    id INT AUTO_INCREMENT PRIMARY KEY,
    student_id INT NOT NULL,
    facility_id INT NOT NULL,
    start_time DATETIME NOT NULL,
    end_time DATETIME NOT NULL,
    status ENUM('PENDING', 'APPROVED', 'REJECTED', 'CANCELLED') NOT NULL DEFAULT 'PENDING',
    rejection_reason TEXT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_bookings_student
        FOREIGN KEY (student_id) REFERENCES users(id)
        ON UPDATE CASCADE
        ON DELETE RESTRICT,
    CONSTRAINT fk_bookings_facility
        FOREIGN KEY (facility_id) REFERENCES facilities(id)
        ON UPDATE CASCADE
        ON DELETE RESTRICT,
    INDEX idx_bookings_student_id (student_id),
    INDEX idx_bookings_facility_id (facility_id),
    INDEX idx_bookings_status (status),
    INDEX idx_bookings_schedule (facility_id, start_time, end_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =============================================================================
-- DATA SEED DEMO (Idempoten — aman dijalankan berulang kali)
-- =============================================================================

-- Pengguna demo (akun utama selaras dengan database/users.sql)
INSERT INTO users (id, name, email, password_hash, role, nim, nip) VALUES
(
    1,
    'Zahid Abdullah Nur Mukhlihsin',
    'zahid@campusbook.ac.id',
    SHA2('student123', 256),
    'STUDENT',
    '230101001',
    NULL
),
(
    2,
    'Admin Kampus',
    'admin@campusbook.ac.id',
    SHA2('admin123', 256),
    'ADMIN',
    NULL,
    '198501012010011001'
),
(
    3,
    'Al Falaq Axcellio Gais Blantran de Rozari',
    'axcell@campusbook.ac.id',
    SHA2('student123', 256),
    'STUDENT',
    '103102400075',
    NULL
),
(
    4,
    'Asaagama Nashrul Haq',
    'asaagama@campusbook.ac.id',
    SHA2('student123', 256),
    'STUDENT',
    '103102400065',
    NULL
),
(
    5,
    'Dr. Adi Budi Kusuma (ABK)',
    'dosen@campusbook.ac.id',
    SHA2('dosen123', 256),
    'LECTURER',
    NULL,
    '198204152008011002'
)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    role = VALUES(role),
    nim = VALUES(nim),
    nip = VALUES(nip);

-- Fasilitas demo (5 fasilitas mencakup laboratorium, ruang diskusi, auditorium, kelas, studio)
INSERT INTO facilities (id, name, type, capacity, active, description) VALUES
(1, 'Lab RPL', 'Laboratorium', 40, 1, 'Laboratorium Rekayasa Perangkat Lunak Gedung B Lt. 2'),
(2, 'Ruang Diskusi A', 'Ruang Diskusi', 12, 1, 'Ruang diskusi kelompok dilengkapi papan tulis dan proyektor'),
(3, 'Auditorium Utama', 'Auditorium', 250, 1, 'Auditorium utama untuk seminar, kuliah umum, dan kegiatan organisasi'),
(4, 'Ruang Kelas 302', 'Ruang Kelas', 45, 1, 'Ruang kelas reguler Gedung C Lt. 3'),
(5, 'Studio Multimedia', 'Studio', 20, 0, 'Studio audio visual sedang dalam perawatan berkala')
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    type = VALUES(type),
    capacity = VALUES(capacity),
    active = VALUES(active),
    description = VALUES(description);

-- Peminjaman demo (10 peminjaman mencakup seluruh status: PENDING, APPROVED, REJECTED, CANCELLED)
INSERT INTO bookings (id, student_id, facility_id, start_time, end_time, status, rejection_reason, created_at) VALUES
(1,  1, 1, '2026-05-04 08:00:00', '2026-05-04 10:00:00', 'APPROVED',  NULL, '2026-04-25 09:00:00'),
(2,  1, 2, '2026-05-06 13:00:00', '2026-05-06 15:00:00', 'PENDING',   NULL, '2026-04-26 10:15:00'),
(3,  1, 3, '2026-05-02 09:00:00', '2026-05-02 12:00:00', 'REJECTED',  'Bentrok dengan jadwal seminar nasional fakultas', '2026-04-24 14:30:00'),
(4,  1, 4, '2026-04-28 15:00:00', '2026-04-28 17:00:00', 'CANCELLED', NULL, '2026-04-22 11:00:00'),
(5,  1, 1, '2026-05-10 10:00:00', '2026-05-10 12:00:00', 'APPROVED',  NULL, '2026-04-29 08:45:00'),
(6,  3, 2, '2026-05-08 09:00:00', '2026-05-08 11:00:00', 'APPROVED',  NULL, '2026-04-27 13:20:00'),
(7,  3, 3, '2026-05-12 13:00:00', '2026-05-12 16:00:00', 'PENDING',   NULL, '2026-04-30 16:00:00'),
(8,  3, 5, '2026-05-05 14:00:00', '2026-05-05 16:00:00', 'REJECTED',  'Fasilitas sedang dalam perawatan berkala', '2026-04-26 15:10:00'),
(9,  4, 4, '2026-05-09 08:00:00', '2026-05-09 10:00:00', 'PENDING',   NULL, '2026-04-28 09:30:00'),
(10, 4, 2, '2026-05-01 10:00:00', '2026-05-01 12:00:00', 'CANCELLED', NULL, '2026-04-23 12:00:00')
ON DUPLICATE KEY UPDATE
    student_id = VALUES(student_id),
    facility_id = VALUES(facility_id),
    start_time = VALUES(start_time),
    end_time = VALUES(end_time),
    status = VALUES(status),
    rejection_reason = VALUES(rejection_reason);
