<?php
/**
 * Endpoint Ringkasan Laporan Peminjaman — CampusBook PHP REST API
 * Method: GET /api/reports/summary.php
 * Header wajib: X-User-Role: ADMIN
 *
 * Mengembalikan jumlah peminjaman per status (PENDING, APPROVED, REJECTED, CANCELLED)
 * beserta total keseluruhan.
 *
 * CATATAN PENYEDERHANAAN OTORISASI:
 * Pemeriksaan peran ADMIN dilakukan secara sederhana melalui header HTTP `X-User-Role`
 * karena modul autentikasi saat ini belum menerbitkan token JWT atau sesi server-side.
 * Untuk lingkungan produksi, otorisasi ini harus diganti dengan verifikasi token/sesi.
 */

require_once __DIR__ . '/../../lib/http.php';
require_once __DIR__ . '/../../lib/demo_data.php';
require_once __DIR__ . '/../../config/database.php';

initJsonApi(['GET']);

// --- Validasi peran ADMIN sederhana via header X-User-Role ---

$userRole = strtoupper(getRequestHeader('X-User-Role'));

if ($userRole === '') {
    sendJsonResponse(
        401,
        false,
        'Akses memerlukan header X-User-Role (contoh: X-User-Role: ADMIN).',
        null
    );
}

if ($userRole !== 'ADMIN') {
    sendJsonResponse(
        403,
        false,
        'Akses ditolak. Ringkasan laporan hanya dapat diakses oleh ADMIN.',
        null
    );
}

// --- Hitung ringkasan per status dari MySQL (atau fallback demo) ---

$byStatus = [
    'PENDING' => 0,
    'APPROVED' => 0,
    'REJECTED' => 0,
    'CANCELLED' => 0,
];
$source = 'mysql';

try {
    $pdo = getDbConnection();
    $stmt = $pdo->prepare(
        'SELECT status, COUNT(*) AS total FROM bookings GROUP BY status'
    );
    $stmt->execute();
    $rows = $stmt->fetchAll();

    foreach ($rows as $row) {
        $statusKey = strtoupper((string) ($row['status'] ?? ''));
        if (array_key_exists($statusKey, $byStatus)) {
            $byStatus[$statusKey] = (int) $row['total'];
        }
    }
} catch (Throwable $e) {
    // MySQL belum aktif atau tabel belum dibuat — gunakan data demo fallback
    $source = 'demo-fallback';
    foreach (getDemoBookingsEnriched() as $booking) {
        $statusKey = strtoupper((string) ($booking['status'] ?? ''));
        if (array_key_exists($statusKey, $byStatus)) {
            $byStatus[$statusKey]++;
        }
    }
}

$total = array_sum($byStatus);

sendJsonResponse(200, true, 'Ringkasan laporan peminjaman berhasil dimuat.', [
    'source' => $source,
    'by_status' => $byStatus,
    'total' => $total,
]);
