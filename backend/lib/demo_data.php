<?php
/**
 * Dataset demo fallback untuk endpoint Riwayat dan Laporan CampusBook.
 * Dipakai otomatis apabila server MySQL lokal belum aktif saat pengujian/demo
 * (mengikuti pola fallback pada backend/api/auth/login.php).
 *
 * Data disinkronkan dengan database/schema.sql dan BookingRepository.java.
 */

/**
 * Daftar pengguna demo (hanya metadata identitas, tanpa kredensial).
 *
 * @return array<int, array<string, mixed>>
 */
function getDemoStudentsById(): array
{
    return [
        1 => [
            'id' => 1,
            'name' => 'Zahid Abdullah Nur Mukhlihsin',
            'nim' => '230101001',
        ],
        3 => [
            'id' => 3,
            'name' => 'Al Falaq Axcellio Gais Blantran de Rozari',
            'nim' => '103102400075',
        ],
        4 => [
            'id' => 4,
            'name' => 'Asaagama Nashrul Haq',
            'nim' => '103102400065',
        ],
    ];
}

/**
 * Daftar fasilitas demo terindeks berdasarkan ID fasilitas.
 *
 * @return array<int, array<string, mixed>>
 */
function getDemoFacilitiesById(): array
{
    return [
        1 => [
            'id' => 1,
            'name' => 'Lab RPL',
            'type' => 'Laboratorium',
            'capacity' => 40,
            'active' => true,
            'description' => 'Laboratorium Rekayasa Perangkat Lunak Gedung B Lt. 2',
        ],
        2 => [
            'id' => 2,
            'name' => 'Ruang Diskusi A',
            'type' => 'Ruang Diskusi',
            'capacity' => 12,
            'active' => true,
            'description' => 'Ruang diskusi kelompok dilengkapi papan tulis dan proyektor',
        ],
        3 => [
            'id' => 3,
            'name' => 'Auditorium Utama',
            'type' => 'Auditorium',
            'capacity' => 250,
            'active' => true,
            'description' => 'Auditorium utama untuk seminar, kuliah umum, dan kegiatan organisasi',
        ],
        4 => [
            'id' => 4,
            'name' => 'Ruang Kelas 302',
            'type' => 'Ruang Kelas',
            'capacity' => 45,
            'active' => true,
            'description' => 'Ruang kelas reguler Gedung C Lt. 3',
        ],
        5 => [
            'id' => 5,
            'name' => 'Studio Multimedia',
            'type' => 'Studio',
            'capacity' => 20,
            'active' => false,
            'description' => 'Studio audio visual sedang dalam perawatan berkala',
        ],
    ];
}

/**
 * Daftar 10 peminjaman demo mencakup seluruh status (PENDING, APPROVED, REJECTED, CANCELLED),
 * sudah dilengkapi informasi fasilitas dan mahasiswa hasil JOIN setara MySQL.
 *
 * @return array<int, array<string, mixed>>
 */
function getDemoBookingsEnriched(): array
{
    $students = getDemoStudentsById();
    $facilities = getDemoFacilitiesById();

    $rawBookings = [
        [
            'id' => 1,
            'student_id' => 1,
            'facility_id' => 1,
            'start_time' => '2026-05-04 08:00:00',
            'end_time' => '2026-05-04 10:00:00',
            'status' => 'APPROVED',
            'rejection_reason' => '',
            'created_at' => '2026-04-25 09:00:00',
        ],
        [
            'id' => 2,
            'student_id' => 1,
            'facility_id' => 2,
            'start_time' => '2026-05-06 13:00:00',
            'end_time' => '2026-05-06 15:00:00',
            'status' => 'PENDING',
            'rejection_reason' => '',
            'created_at' => '2026-04-26 10:15:00',
        ],
        [
            'id' => 3,
            'student_id' => 1,
            'facility_id' => 3,
            'start_time' => '2026-05-02 09:00:00',
            'end_time' => '2026-05-02 12:00:00',
            'status' => 'REJECTED',
            'rejection_reason' => 'Bentrok dengan jadwal seminar nasional fakultas',
            'created_at' => '2026-04-24 14:30:00',
        ],
        [
            'id' => 4,
            'student_id' => 1,
            'facility_id' => 4,
            'start_time' => '2026-04-28 15:00:00',
            'end_time' => '2026-04-28 17:00:00',
            'status' => 'CANCELLED',
            'rejection_reason' => '',
            'created_at' => '2026-04-22 11:00:00',
        ],
        [
            'id' => 5,
            'student_id' => 1,
            'facility_id' => 1,
            'start_time' => '2026-05-10 10:00:00',
            'end_time' => '2026-05-10 12:00:00',
            'status' => 'APPROVED',
            'rejection_reason' => '',
            'created_at' => '2026-04-29 08:45:00',
        ],
        [
            'id' => 6,
            'student_id' => 3,
            'facility_id' => 2,
            'start_time' => '2026-05-08 09:00:00',
            'end_time' => '2026-05-08 11:00:00',
            'status' => 'APPROVED',
            'rejection_reason' => '',
            'created_at' => '2026-04-27 13:20:00',
        ],
        [
            'id' => 7,
            'student_id' => 3,
            'facility_id' => 3,
            'start_time' => '2026-05-12 13:00:00',
            'end_time' => '2026-05-12 16:00:00',
            'status' => 'PENDING',
            'rejection_reason' => '',
            'created_at' => '2026-04-30 16:00:00',
        ],
        [
            'id' => 8,
            'student_id' => 3,
            'facility_id' => 5,
            'start_time' => '2026-05-05 14:00:00',
            'end_time' => '2026-05-05 16:00:00',
            'status' => 'REJECTED',
            'rejection_reason' => 'Fasilitas sedang dalam perawatan berkala',
            'created_at' => '2026-04-26 15:10:00',
        ],
        [
            'id' => 9,
            'student_id' => 4,
            'facility_id' => 4,
            'start_time' => '2026-05-09 08:00:00',
            'end_time' => '2026-05-09 10:00:00',
            'status' => 'PENDING',
            'rejection_reason' => '',
            'created_at' => '2026-04-28 09:30:00',
        ],
        [
            'id' => 10,
            'student_id' => 4,
            'facility_id' => 2,
            'start_time' => '2026-05-01 10:00:00',
            'end_time' => '2026-05-01 12:00:00',
            'status' => 'CANCELLED',
            'rejection_reason' => '',
            'created_at' => '2026-04-23 12:00:00',
        ],
    ];

    $enriched = [];
    foreach ($rawBookings as $row) {
        $student = $students[$row['student_id']] ?? ['name' => 'Mahasiswa #' . $row['student_id'], 'nim' => ''];
        $facility = $facilities[$row['facility_id']] ?? [
            'id' => $row['facility_id'],
            'name' => 'Fasilitas #' . $row['facility_id'],
            'type' => 'Umum',
            'capacity' => 0,
            'active' => true,
            'description' => '',
        ];

        $enriched[] = [
            'id' => $row['id'],
            'student_id' => $row['student_id'],
            'student_name' => $student['name'],
            'student_nim' => $student['nim'],
            'facility_id' => $facility['id'],
            'facility_name' => $facility['name'],
            'facility_type' => $facility['type'],
            'facility_capacity' => $facility['capacity'],
            'facility_active' => $facility['active'],
            'facility_description' => $facility['description'],
            'start_time' => $row['start_time'],
            'end_time' => $row['end_time'],
            'status' => $row['status'],
            'rejection_reason' => $row['rejection_reason'],
            'created_at' => $row['created_at'],
        ];
    }

    return $enriched;
}
