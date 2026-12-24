<?php
/**
 * Endpoint Riwayat Peminjaman — CampusBook PHP REST API
 * Method: GET /api/bookings/history.php?student_id=&status=&id=
 *
 * Mengambil riwayat peminjaman yang digabung (JOIN) dengan data fasilitas
 * (nama, jenis, kapasitas, status aktif, deskripsi) dan alasan penolakan,
 * diurutkan dari waktu mulai terbaru.
 *
 * Menggunakan MySQL (PDO prepared statement) sebagai sumber utama.
 * Apabila MySQL belum aktif, otomatis fallback ke data demo agar tetap dapat diuji.
 */

require_once __DIR__ . '/../../lib/http.php';
require_once __DIR__ . '/../../lib/demo_data.php';
require_once __DIR__ . '/../../config/database.php';

initJsonApi(['GET']);

/**
 * Memformat satu baris data peminjaman menjadi struktur JSON konsisten
 * (menyediakan kolom flat sekaligus objek nested facility).
 *
 * @param array<string, mixed> $row
 * @return array<string, mixed>
 */
function formatBookingRow(array $row): array
{
    $facilityId = (int) ($row['facility_id'] ?? 0);
    $facilityName = (string) ($row['facility_name'] ?? '');
    $facilityType = (string) ($row['facility_type'] ?? '');
    $facilityCapacity = (int) ($row['facility_capacity'] ?? 0);
    $facilityActive = (bool) ($row['facility_active'] ?? true);
    $facilityDescription = (string) ($row['facility_description'] ?? '');

    return [
        'id' => (int) ($row['id'] ?? 0),
        'student_id' => (int) ($row['student_id'] ?? 0),
        'student_name' => (string) ($row['student_name'] ?? ''),
        'student_nim' => (string) ($row['student_nim'] ?? ''),
        'facility_id' => $facilityId,
        'facility_name' => $facilityName,
        'facility_type' => $facilityType,
        'facility_capacity' => $facilityCapacity,
        'facility_active' => $facilityActive,
        'facility_description' => $facilityDescription,
        'facility' => [
            'id' => $facilityId,
            'name' => $facilityName,
            'type' => $facilityType,
            'capacity' => $facilityCapacity,
            'active' => $facilityActive,
            'description' => $facilityDescription,
        ],
        'start_time' => (string) ($row['start_time'] ?? ''),
        'end_time' => (string) ($row['end_time'] ?? ''),
        'status' => strtoupper((string) ($row['status'] ?? 'PENDING')),
        'rejection_reason' => (string) ($row['rejection_reason'] ?? ''),
        'created_at' => (string) ($row['created_at'] ?? ''),
    ];
}

// --- Validasi parameter query ---

$bookingId = null;
if (isset($_GET['id']) && trim((string) $_GET['id']) !== '') {
    $rawId = trim((string) $_GET['id']);
    if (!ctype_digit($rawId) || (int) $rawId <= 0) {
        sendJsonResponse(400, false, 'Parameter id harus berupa bilangan bulat positif.', null);
    }
    $bookingId = (int) $rawId;
}

$studentId = null;
if (isset($_GET['student_id']) && trim((string) $_GET['student_id']) !== '') {
    $rawStudentId = trim((string) $_GET['student_id']);
    if (!ctype_digit($rawStudentId) || (int) $rawStudentId <= 0) {
        sendJsonResponse(400, false, 'Parameter student_id harus berupa bilangan bulat positif.', null);
    }
    $studentId = (int) $rawStudentId;
}

$statusFilter = null;
if (isset($_GET['status']) && trim((string) $_GET['status']) !== '') {
    $candidateStatus = strtoupper(trim((string) $_GET['status']));
    if (!in_array($candidateStatus, getAllowedBookingStatuses(), true)) {
        sendJsonResponse(
            400,
            false,
            'Parameter status tidak valid. Gunakan: PENDING, APPROVED, REJECTED, atau CANCELLED.',
            null
        );
    }
    $statusFilter = $candidateStatus;
}

// --- Ambil data dari MySQL (atau fallback demo jika MySQL tidak aktif) ---

$source = 'mysql';
$bookings = [];

try {
    $pdo = getDbConnection();

    $conditions = [];
    $params = [];

    if ($bookingId !== null) {
        $conditions[] = 'b.id = :booking_id';
        $params['booking_id'] = $bookingId;
    }
    if ($studentId !== null) {
        $conditions[] = 'b.student_id = :student_id';
        $params['student_id'] = $studentId;
    }
    if ($statusFilter !== null) {
        $conditions[] = 'b.status = :status';
        $params['status'] = $statusFilter;
    }

    $sql = 'SELECT
                b.id,
                b.student_id,
                COALESCE(u.name, "") AS student_name,
                COALESCE(u.nim, "") AS student_nim,
                b.facility_id,
                f.name AS facility_name,
                f.type AS facility_type,
                f.capacity AS facility_capacity,
                f.active AS facility_active,
                COALESCE(f.description, "") AS facility_description,
                b.start_time,
                b.end_time,
                b.status,
                COALESCE(b.rejection_reason, "") AS rejection_reason,
                b.created_at
            FROM bookings b
            INNER JOIN facilities f ON b.facility_id = f.id
            LEFT JOIN users u ON b.student_id = u.id';

    if (!empty($conditions)) {
        $sql .= ' WHERE ' . implode(' AND ', $conditions);
    }

    $sql .= ' ORDER BY b.start_time DESC, b.id DESC';

    $stmt = $pdo->prepare($sql);
    $stmt->execute($params);
    $rows = $stmt->fetchAll();

    foreach ($rows as $row) {
        $bookings[] = formatBookingRow($row);
    }
} catch (Throwable $e) {
    // MySQL belum aktif atau tabel belum dibuat — gunakan data demo fallback
    $source = 'demo-fallback';
    $demoRows = getDemoBookingsEnriched();

    $filtered = array_filter($demoRows, static function (array $row) use ($bookingId, $studentId, $statusFilter): bool {
        if ($bookingId !== null && (int) $row['id'] !== $bookingId) {
            return false;
        }
        if ($studentId !== null && (int) $row['student_id'] !== $studentId) {
            return false;
        }
        if ($statusFilter !== null && strtoupper((string) $row['status']) !== $statusFilter) {
            return false;
        }
        return true;
    });

    usort($filtered, static function (array $a, array $b): int {
        $cmp = strcmp((string) $b['start_time'], (string) $a['start_time']);
        return $cmp !== 0 ? $cmp : ((int) $b['id'] <=> (int) $a['id']);
    });

    foreach ($filtered as $row) {
        $bookings[] = formatBookingRow($row);
    }
}

sendJsonResponse(200, true, 'Riwayat peminjaman berhasil dimuat.', [
    'source' => $source,
    'filters' => [
        'id' => $bookingId,
        'student_id' => $studentId,
        'status' => $statusFilter,
    ],
    'total' => count($bookings),
    'bookings' => $bookings,
]);
