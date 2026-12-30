<?php
/**
 * Endpoint Autentikasi Login — CampusBook PHP REST API
 * Method: POST /api/auth/login.php
 * Body JSON: { "email": "...", "password": "..." }
 *
 * Menggunakan MySQL (PDO) sebagai sumber utama.
 * Jika MySQL lokal belum aktif saat demo, otomatis fallback ke akun demo standar
 * agar autentikasi tetap dapat diuji tanpa error 500.
 */

header('Content-Type: application/json; charset=utf-8');
header('Access-Control-Allow-Origin: *');
header('Access-Control-Allow-Methods: POST, OPTIONS');
header('Access-Control-Allow-Headers: Content-Type');

if ($_SERVER['REQUEST_METHOD'] === 'OPTIONS') {
    http_response_code(200);
    exit;
}

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    http_response_code(405);
    echo json_encode([
        'success' => false,
        'message' => 'Method tidak diizinkan. Gunakan POST.'
    ]);
    exit;
}

require_once __DIR__ . '/../../config/database.php';

$rawInput = file_get_contents('php://input');
$data = json_decode($rawInput, true);

$email = isset($data['email']) ? strtolower(trim((string) $data['email'])) : '';
$password = isset($data['password']) ? (string) $data['password'] : '';

if ($email === '' || $password === '' || !filter_var($email, FILTER_VALIDATE_EMAIL)) {
    http_response_code(400);
    echo json_encode([
        'success' => false,
        'message' => 'Format email tidak valid atau kata sandi kosong.'
    ]);
    exit;
}

$fallbackUsers = [
    'zahid@campusbook.ac.id' => [
        'id' => 1,
        'name' => 'Zahid Abdullah Nur Mukhlihsin',
        'email' => 'zahid@campusbook.ac.id',
        'password_hash' => hash('sha256', 'student123'),
        'role' => 'STUDENT',
        'nim' => '230101001',
        'nip' => ''
    ],
    'admin@campusbook.ac.id' => [
        'id' => 2,
        'name' => 'Admin Kampus',
        'email' => 'admin@campusbook.ac.id',
        'password_hash' => hash('sha256', 'admin123'),
        'role' => 'ADMIN',
        'nim' => '',
        'nip' => '198501012010011001'
    ],
    'dosen@campusbook.ac.id' => [
        'id' => 5,
        'name' => 'Dr. Adi Budi Kusuma (ABK)',
        'email' => 'dosen@campusbook.ac.id',
        'password_hash' => hash('sha256', 'dosen123'),
        'role' => 'LECTURER',
        'nim' => '',
        'nip' => '198204152008011002'
    ]
];

$user = null;
$authSource = 'mysql';

try {
    $pdo = getDbConnection();
    $stmt = $pdo->prepare(
        'SELECT id, name, email, password_hash, role, nim, nip FROM users WHERE email = :email LIMIT 1'
    );
    $stmt->execute(['email' => $email]);
    $row = $stmt->fetch();
    if ($row) {
        $user = $row;
    }
} catch (Throwable $e) {
    // MySQL belum aktif — gunakan akun fallback untuk mode demo
    $authSource = 'local-php';
    if (isset($fallbackUsers[$email])) {
        $user = $fallbackUsers[$email];
    }
}

if (!$user) {
    http_response_code(401);
    echo json_encode([
        'success' => false,
        'message' => 'Email atau kata sandi tidak sesuai.'
    ]);
    exit;
}

$storedHash = (string) $user['password_hash'];
$isValid = password_verify($password, $storedHash)
    || hash_equals($storedHash, hash('sha256', $password));

if (!$isValid) {
    http_response_code(401);
    echo json_encode([
        'success' => false,
        'message' => 'Email atau kata sandi tidak sesuai.'
    ]);
    exit;
}

http_response_code(200);
echo json_encode([
    'success' => true,
    'message' => 'Login berhasil.',
    'source' => $authSource,
    'user' => [
        'id' => (int) $user['id'],
        'name' => $user['name'],
        'email' => $user['email'],
        'role' => strtoupper($user['role']),
        'nim' => $user['nim'] ?? '',
        'nip' => $user['nip'] ?? ''
    ]
]);
