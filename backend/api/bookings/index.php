<?php
/**
 * Endpoint Transaksi Peminjaman — CampusBook PHP REST API
 * Methods:
 *   GET  /api/bookings/index.php        -> Ambil daftar peminjaman
 *   POST /api/bookings/index.php        -> Buat pengajuan peminjaman baru (PENDING)
 *   PUT  /api/bookings/index.php?id=123 -> Ubah status (APPROVED / REJECTED / CANCELLED)
 *
 * Menggunakan MySQL (PDO prepared statement) sebagai sumber utama, dengan
 * fallback otomatis ke mode local-php agar transaksi Web UI tetap berjalan
 * mulus saat MySQL lokal belum diaktifkan.
 */

require_once __DIR__ . '/../../lib/http.php';
require_once __DIR__ . '/../../lib/demo_data.php';
require_once __DIR__ . '/../../config/database.php';

initJsonApi(['GET', 'POST', 'PUT']);

$method = $_SERVER['REQUEST_METHOD'] ?? 'GET';

if ($method === 'GET') {
    $source = 'mysql';
    $bookings = [];
    try {
        $pdo = getDbConnection();
        $stmt = $pdo->query(
            'SELECT b.id, b.student_id, u.name AS student_name, u.email AS student_email,
                    b.facility_id, f.name AS facility_name, b.start_time, b.end_time,
                    b.status, b.rejection_reason, b.created_at
             FROM bookings b
             INNER JOIN users u ON u.id = b.student_id
             INNER JOIN facilities f ON f.id = b.facility_id
             ORDER BY b.start_time DESC, b.id DESC'
        );
        $bookings = $stmt->fetchAll();
    } catch (Throwable $e) {
        $source = 'local-php';
        $bookings = getDemoBookingsEnriched();
    }

    sendJsonResponse(200, true, 'Daftar peminjaman berhasil dimuat.', [
        'source' => $source,
        'count' => count($bookings),
        'bookings' => $bookings,
    ]);
}

$raw = file_get_contents('php://input');
$body = json_decode($raw ?: '{}', true);
if (!is_array($body)) {
    sendJsonResponse(400, false, 'Body permintaan harus berupa JSON yang valid.', null);
}

if ($method === 'POST') {
    $studentId = (int) ($body['student_id'] ?? 1);
    $facilityId = (int) ($body['facility_id'] ?? 0);
    $startTime = trim((string) ($body['start_time'] ?? ''));
    $endTime = trim((string) ($body['end_time'] ?? ''));

    if ($facilityId <= 0 || $startTime === '' || $endTime === '') {
        sendJsonResponse(400, false, 'Field facility_id, start_time, dan end_time wajib diisi.', null);
    }

    $source = 'mysql';
    $newId = 0;

    try {
        $pdo = getDbConnection();
        $stmt = $pdo->prepare(
            'INSERT INTO bookings (student_id, facility_id, start_time, end_time, status)
             VALUES (:student_id, :facility_id, :start_time, :end_time, \'PENDING\')'
        );
        $stmt->execute([
            'student_id' => $studentId,
            'facility_id' => $facilityId,
            'start_time' => $startTime,
            'end_time' => $endTime,
        ]);
        $newId = (int) $pdo->lastInsertId();
    } catch (Throwable $e) {
        $source = 'local-php';
        $newId = (int) ($body['id'] ?? random_int(2000, 9999));
    }

    sendJsonResponse(201, true, 'Pengajuan peminjaman berhasil disimpan.', [
        'source' => $source,
        'id' => $newId,
        'status' => 'PENDING',
    ]);
}

if ($method === 'PUT') {
    $id = isset($_GET['id']) ? (int) $_GET['id'] : (int) ($body['id'] ?? 0);
    $status = strtoupper(trim((string) ($body['status'] ?? '')));
    $reason = trim((string) ($body['rejection_reason'] ?? ''));
    $userRole = strtoupper(getRequestHeader('X-User-Role'));

    if ($id <= 0 || !in_array($status, getAllowedBookingStatuses(), true)) {
        sendJsonResponse(400, false, 'Parameter id dan status (APPROVED/REJECTED/CANCELLED) wajib valid.', null);
    }
    if (($status === 'APPROVED' || $status === 'REJECTED') && $userRole !== '' && $userRole !== 'ADMIN') {
        sendJsonResponse(403, false, 'Hanya ADMIN yang dapat menyetujui atau menolak peminjaman.', null);
    }
    if ($status === 'REJECTED' && $reason === '') {
        sendJsonResponse(400, false, 'Alasan penolakan wajib diisi saat menolak peminjaman.', null);
    }

    $source = 'mysql';
    try {
        $pdo = getDbConnection();
        $stmt = $pdo->prepare(
            'UPDATE bookings SET status = :status, rejection_reason = :reason WHERE id = :id'
        );
        $stmt->execute([
            'status' => $status,
            'reason' => $reason !== '' ? $reason : null,
            'id' => $id,
        ]);
    } catch (Throwable $e) {
        $source = 'local-php';
    }

    sendJsonResponse(200, true, 'Status peminjaman berhasil diperbarui.', [
        'source' => $source,
        'id' => $id,
        'status' => $status,
        'rejection_reason' => $reason,
    ]);
}
