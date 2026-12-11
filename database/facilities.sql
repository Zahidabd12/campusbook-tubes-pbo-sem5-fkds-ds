
USE campusbook;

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

    CONSTRAINT chk_facility_capacity
        CHECK (capacity > 0)
);

-- Data fasilitas dummy untuk pengembangan CampusBook
INSERT INTO facilities (name, type, capacity, active, description)
VALUES
(
    'Ruang Kelas A101',
    'Ruangan',
    40,
    TRUE,
    'Ruang kelas untuk perkuliahan dan diskusi mahasiswa.'
),
(
    'Laboratorium Komputer',
    'Laboratorium',
    30,
    TRUE,
    'Laboratorium untuk praktikum pemrograman dan komputer.'
),
(
    'Auditorium Kampus',
    'Aula',
    200,
    TRUE,
    'Digunakan untuk seminar, kuliah umum, dan acara kampus.'
),
(
    'Ruang Rapat Organisasi',
    'Ruangan',
    15,
    TRUE,
    'Ruangan untuk rapat organisasi dan koordinasi mahasiswa.'
),
(
    'Ruang Seminar',
    'Ruangan',
    60,
    TRUE,
    'Ruangan untuk presentasi dan kegiatan seminar.'
),
(
    'Lapangan Basket',
    'Olahraga',
    20,
    TRUE,
    'Lapangan untuk latihan dan kegiatan olahraga basket.'
),
(
    'Lapangan Futsal',
    'Olahraga',
    20,
    TRUE,
    'Lapangan untuk latihan dan pertandingan futsal.'
),
(
    'Studio Multimedia',
    'Laboratorium',
    25,
    TRUE,
    'Studio untuk produksi konten dan kegiatan multimedia.'
),
(
    'Ruang Serbaguna',
    'Ruangan',
    80,
    TRUE,
    'Ruangan untuk kegiatan organisasi dan kemahasiswaan.'
),
(
    'Ruang Diskusi Perpustakaan',
    'Ruangan',
    10,
    TRUE,
    'Ruangan untuk diskusi kelompok dan belajar bersama.'
);
