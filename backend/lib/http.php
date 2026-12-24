<?php
/**
 * Helper HTTP/JSON & CORS standar untuk endpoint PHP REST API CampusBook.
 * Mengikuti konvensi format respons { success, message, data }.
 */

/**
 * Menginisialisasi header JSON & CORS, menangani preflight OPTIONS,
 * serta memvalidasi HTTP method yang diizinkan.
 *
 * @param array<int, string> $allowedMethods daftar method HTTP yang diizinkan (mis. ['GET'])
 */
function initJsonApi(array $allowedMethods = ['GET']): void
{
    $methodsHeader = implode(', ', array_unique(array_merge($allowedMethods, ['OPTIONS'])));

    header('Content-Type: application/json; charset=utf-8');
    header('Access-Control-Allow-Origin: *');
    header('Access-Control-Allow-Methods: ' . $methodsHeader);
    header('Access-Control-Allow-Headers: Content-Type, X-User-Role');

    $requestMethod = strtoupper($_SERVER['REQUEST_METHOD'] ?? 'GET');

    if ($requestMethod === 'OPTIONS') {
        http_response_code(200);
        exit;
    }

    $normalizedAllowed = array_map('strtoupper', $allowedMethods);
    if (!in_array($requestMethod, $normalizedAllowed, true)) {
        sendJsonResponse(
            405,
            false,
            'Method tidak diizinkan. Gunakan: ' . implode(', ', $normalizedAllowed) . '.',
            null
        );
    }
}

/**
 * Mengirim respons JSON terstruktur dan langsung menghentikan eksekusi skrip.
 *
 * @param int    $statusCode kode status HTTP
 * @param bool   $success    indikator keberhasilan operasi
 * @param string $message    pesan berbahasa Indonesia
 * @param mixed  $data       muatan data (array, object, atau null)
 */
function sendJsonResponse(int $statusCode, bool $success, string $message, $data = null): void
{
    http_response_code($statusCode);
    echo json_encode([
        'success' => $success,
        'message' => $message,
        'data' => $data,
    ], JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES);
    exit;
}

/**
 * Membaca nilai HTTP request header secara case-insensitive dan portabel
 * di PHP built-in server (php -S), Apache, maupun CGI/FastCGI.
 *
 * @param string $headerName nama header (mis. 'X-User-Role')
 * @return string nilai header yang sudah di-trim, atau string kosong jika tidak ada
 */
function getRequestHeader(string $headerName): string
{
    $serverKey = 'HTTP_' . strtoupper(str_replace('-', '_', $headerName));
    if (isset($_SERVER[$serverKey]) && trim((string) $_SERVER[$serverKey]) !== '') {
        return trim((string) $_SERVER[$serverKey]);
    }

    if (function_exists('getallheaders')) {
        $headers = getallheaders();
        if (is_array($headers)) {
            foreach ($headers as $key => $value) {
                if (strcasecmp((string) $key, $headerName) === 0) {
                    return trim((string) $value);
                }
            }
        }
    }

    return '';
}

/**
 * Daftar nilai status peminjaman yang sah sesuai enum BookingStatus.
 *
 * @return array<int, string>
 */
function getAllowedBookingStatuses(): array
{
    return ['PENDING', 'APPROVED', 'REJECTED', 'CANCELLED'];
}
