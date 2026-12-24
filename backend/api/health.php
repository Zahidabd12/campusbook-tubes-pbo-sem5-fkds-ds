<?php
/**
 * Endpoint Health Check — CampusBook PHP REST API
 * Method: GET /api/health.php
 *
 * Memeriksa ketersediaan runtime PHP dan status koneksi database MySQL.
 * Apabila MySQL belum aktif, endpoint tetap mengembalikan HTTP 200 dengan
 * indikator mode demo-fallback agar pemantauan integrasi tetap berjalan jelas.
 */

require_once __DIR__ . '/../lib/http.php';
require_once __DIR__ . '/../config/database.php';

initJsonApi(['GET']);

$dbConnected = false;
$dbMode = 'demo-fallback';
$dbMessage = 'Database MySQL belum aktif; endpoint menggunakan mode fallback data demo.';

try {
    $pdo = getDbConnection();
    $stmt = $pdo->query('SELECT 1');
    if ($stmt !== false) {
        $dbConnected = true;
        $dbMode = 'mysql';
        $dbMessage = 'Koneksi database MySQL aktif.';
    }
} catch (Throwable $e) {
    // Tetap aman tanpa membocorkan kredensial/detail internal server
    $dbConnected = false;
    $dbMode = 'demo-fallback';
}

sendJsonResponse(200, true, 'Layanan API CampusBook aktif.', [
    'service' => 'CampusBook PHP REST API',
    'status' => 'ok',
    'php_version' => PHP_VERSION,
    'database' => [
        'connected' => $dbConnected,
        'mode' => $dbMode,
        'message' => $dbMessage,
    ],
    'timestamp' => date(DATE_ATOM),
]);
