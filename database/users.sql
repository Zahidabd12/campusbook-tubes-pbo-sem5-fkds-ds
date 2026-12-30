-- Skema Tabel Users untuk CampusBook (Modul Autentikasi & Pengguna)
-- Sinkron dengan Rencana Database & Final Class Diagram (User, Student, Admin)

CREATE DATABASE IF NOT EXISTS campusbook
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE campusbook;

CREATE TABLE IF NOT EXISTS users (
    id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    email VARCHAR(150) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role ENUM('STUDENT', 'LECTURER', 'ADMIN') NOT NULL DEFAULT 'STUDENT',
    nim VARCHAR(30) NULL,
    nip VARCHAR(30) NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Akun demo awal (password: student123 dan admin123)
INSERT INTO users (name, email, password_hash, role, nim, nip) VALUES
(
    'Zahid Abdullah Nur Mukhlihsin',
    'zahid@campusbook.ac.id',
    SHA2('student123', 256),
    'STUDENT',
    '230101001',
    NULL
),
(
    'Admin Kampus',
    'admin@campusbook.ac.id',
    SHA2('admin123', 256),
    'ADMIN',
    NULL,
    '198501012010011001'
),
(
    'Dr. Adi Budi Kusuma (ABK)',
    'dosen@campusbook.ac.id',
    SHA2('dosen123', 256),
    'LECTURER',
    NULL,
    '198204152008011002'
)
ON DUPLICATE KEY UPDATE name = VALUES(name), role = VALUES(role);
