
<?php
/**
 * CampusBook - Facility Management API
 *
 * GET    : Menampilkan, mencari, dan memfilter fasilitas
 * POST   : Menambahkan fasilitas
 * PUT    : Memperbarui fasilitas
 * DELETE : Menonaktifkan fasilitas (soft delete)
 *
 * Aturan nama:
 * - Nama tidak boleh kosong.
 * - Nama unik tanpa membedakan huruf besar/kecil.
 * - Spasi di awal dan akhir diabaikan.
 * - Fasilitas nonaktif tetap dihitung.
 */

header('Content-Type: application/json; charset=utf-8');
header('Access-Control-Allow-Origin: *');
header('Access-Control-Allow-Methods: GET, POST, PUT, DELETE, OPTIONS');
header('Access-Control-Allow-Headers: Content-Type');

if ($_SERVER['REQUEST_METHOD'] === 'OPTIONS') {
    http_response_code(204);
    exit;
}

require_once __DIR__ . '/../../config/database.php';

/**
 * Mengirim response JSON.
 */
function sendResponse(int $status, array $data): void
{
    http_response_code($status);
    echo json_encode($data, JSON_UNESCAPED_UNICODE);
    exit;
}

/**
 * Membaca JSON dari request body.
 */
function getRequestData(): array
{
    $rawData = file_get_contents('php://input');
    $data = json_decode($rawData, true);

    if (!is_array($data)) {
        sendResponse(400, [
            'success' => false,
            'message' => 'Format JSON tidak valid.'
        ]);
    }

    return $data;
}

/**
 * Memeriksa apakah nama fasilitas sudah digunakan.
 *
 * LOWER(TRIM(name)) membuat pemeriksaan:
 * - Tidak membedakan huruf besar dan kecil.
 * - Mengabaikan spasi di awal dan akhir.
 *
 * Fasilitas nonaktif tetap diperiksa.
 *
 * Parameter $excludeId digunakan saat edit agar fasilitas
 * boleh mempertahankan nama miliknya sendiri.
 */
function isFacilityNameUsed(PDO $db, string $name, ?int $excludeId = null): bool
{
    $sql = "
        SELECT id
        FROM facilities
        WHERE LOWER(TRIM(name)) = LOWER(TRIM(:name))
    ";

    $params = [
        'name' => $name
    ];

    if ($excludeId !== null) {
        $sql .= " AND id <> :exclude_id";
        $params['exclude_id'] = $excludeId;
    }

    $sql .= " LIMIT 1";

    $stmt = $db->prepare($sql);
    $stmt->execute($params);

    return $stmt->fetch(PDO::FETCH_ASSOC) !== false;
}

/**
 * Mengirim response khusus ketika nama fasilitas duplikat.
 */
function sendDuplicateNameResponse(): void
{
    sendResponse(409, [
        'success' => false,
        'message' => 'Nama fasilitas sudah digunakan. Gunakan nama lain.'
    ]);
}

/**
 * Memeriksa apakah PDOException merupakan duplicate key.
 *
 * SQLSTATE 23000 = integrity constraint violation.
 * Error driver 1062 = duplicate entry pada MySQL/MariaDB.
 */
function isDuplicateKeyError(PDOException $e): bool
{
    $errorInfo = $e->errorInfo ?? [];

    return ($errorInfo[0] ?? $e->getCode()) === '23000'
        && (int) ($errorInfo[1] ?? 0) === 1062;
}

try {
    $db = getDbConnection();
    $method = $_SERVER['REQUEST_METHOD'];

    switch ($method) {

        // GET: Menampilkan dan mencari fasilitas
        case 'GET':
            $search = trim($_GET['search'] ?? '');
            $type = trim($_GET['type'] ?? '');
            $active = $_GET['active'] ?? '';

            $sql = "
                SELECT
                    id,
                    name,
                    type,
                    capacity,
                    active,
                    description,
                    created_at,
                    updated_at
                FROM facilities
                WHERE 1=1
            ";

            $params = [];

            if ($search !== '') {
                $sql .= " AND name LIKE :search";
                $params['search'] = "%{$search}%";
            }

            if ($type !== '') {
                $sql .= " AND type = :type";
                $params['type'] = $type;
            }

            if ($active !== '') {
                if (!in_array($active, ['0', '1'], true)) {
                    sendResponse(400, [
                        'success' => false,
                        'message' => 'Filter active harus bernilai 0 atau 1.'
                    ]);
                }

                $sql .= " AND active = :active";
                $params['active'] = (int) $active;
            }

            $sql .= " ORDER BY id ASC";

            $stmt = $db->prepare($sql);
            $stmt->execute($params);

            sendResponse(200, [
                'success' => true,
                'message' => 'Daftar fasilitas berhasil diambil.',
                'data' => $stmt->fetchAll(PDO::FETCH_ASSOC)
            ]);

        // POST: Menambahkan fasilitas
        case 'POST':
            $data = getRequestData();

            $name = trim($data['name'] ?? '');
            $type = trim($data['type'] ?? '');
            $capacity = filter_var(
                $data['capacity'] ?? null,
                FILTER_VALIDATE_INT
            );
            $description = trim($data['description'] ?? '');

            if (
                $name === '' ||
                $type === '' ||
                $capacity === false ||
                $capacity === null ||
                $capacity <= 0
            ) {
                sendResponse(422, [
                    'success' => false,
                    'message' => 'Nama, jenis, dan kapasitas lebih dari 0 wajib diisi.'
                ]);
            }

            // Pemeriksaan awal untuk memberikan pesan yang ramah.
            if (isFacilityNameUsed($db, $name)) {
                sendDuplicateNameResponse();
            }

            $stmt = $db->prepare("
                INSERT INTO facilities
                    (name, type, capacity, active, description)
                VALUES
                    (:name, :type, :capacity, :active, :description)
            ");

            $stmt->execute([
                'name' => $name,
                'type' => $type,
                'capacity' => $capacity,
                'active' => 1,
                'description' => $description
            ]);

            sendResponse(201, [
                'success' => true,
                'message' => 'Fasilitas berhasil ditambahkan.',
                'id' => (int) $db->lastInsertId()
            ]);

        // PUT: Memperbarui fasilitas
        case 'PUT':
            $id = filter_var(
                $_GET['id'] ?? null,
                FILTER_VALIDATE_INT
            );

            if ($id === false || $id === null || $id <= 0) {
                sendResponse(400, [
                    'success' => false,
                    'message' => 'ID fasilitas tidak valid.'
                ]);
            }

            $data = getRequestData();

            $name = trim($data['name'] ?? '');
            $type = trim($data['type'] ?? '');
            $capacity = filter_var(
                $data['capacity'] ?? null,
                FILTER_VALIDATE_INT
            );
            $description = trim($data['description'] ?? '');
            $active = filter_var(
                $data['active'] ?? null,
                FILTER_VALIDATE_BOOLEAN,
                FILTER_NULL_ON_FAILURE
            );

            if (
                $name === '' ||
                $type === '' ||
                $capacity === false ||
                $capacity === null ||
                $capacity <= 0 ||
                $active === null
            ) {
                sendResponse(422, [
                    'success' => false,
                    'message' => 'Data fasilitas tidak valid.'
                ]);
            }

            // Pastikan fasilitas yang diedit memang ada.
            $check = $db->prepare("
                SELECT id
                FROM facilities
                WHERE id = :id
                LIMIT 1
            ");
            $check->execute(['id' => $id]);

            if (!$check->fetch(PDO::FETCH_ASSOC)) {
                sendResponse(404, [
                    'success' => false,
                    'message' => 'Fasilitas tidak ditemukan.'
                ]);
            }

            // Kecualikan ID sendiri agar nama lama tetap boleh digunakan.
            if (isFacilityNameUsed($db, $name, $id)) {
                sendDuplicateNameResponse();
            }

            $stmt = $db->prepare("
                UPDATE facilities
                SET
                    name = :name,
                    type = :type,
                    capacity = :capacity,
                    active = :active,
                    description = :description
                WHERE id = :id
            ");

            $stmt->execute([
                'name' => $name,
                'type' => $type,
                'capacity' => $capacity,
                'active' => (int) $active,
                'description' => $description,
                'id' => $id
            ]);

            sendResponse(200, [
                'success' => true,
                'message' => 'Fasilitas berhasil diperbarui.'
            ]);

        // DELETE: Menonaktifkan fasilitas (soft delete)
        case 'DELETE':
            $id = filter_var(
                $_GET['id'] ?? null,
                FILTER_VALIDATE_INT
            );

            if ($id === false || $id === null || $id <= 0) {
                sendResponse(400, [
                    'success' => false,
                    'message' => 'ID fasilitas tidak valid.'
                ]);
            }

            $stmt = $db->prepare("
                UPDATE facilities
                SET active = 0
                WHERE id = :id AND active = 1
            ");

            $stmt->execute(['id' => $id]);

            if ($stmt->rowCount() === 0) {
                $check = $db->prepare("
                    SELECT id
                    FROM facilities
                    WHERE id = :id
                ");
                $check->execute(['id' => $id]);

                if (!$check->fetch(PDO::FETCH_ASSOC)) {
                    sendResponse(404, [
                        'success' => false,
                        'message' => 'Fasilitas tidak ditemukan.'
                    ]);
                }

                sendResponse(200, [
                    'success' => true,
                    'message' => 'Fasilitas sudah dalam keadaan nonaktif.'
                ]);
            }

            sendResponse(200, [
                'success' => true,
                'message' => 'Fasilitas berhasil dinonaktifkan.'
            ]);

        default:
            sendResponse(405, [
                'success' => false,
                'message' => 'HTTP method tidak didukung.'
            ]);
    }

} catch (PDOException $e) {
    error_log('Facility API Database Error: ' . $e->getMessage());

    // Pengaman terakhir jika terjadi duplicate key,
    // misalnya dua request masuk hampir bersamaan.
    if (isDuplicateKeyError($e)) {
        sendDuplicateNameResponse();
    }

    sendResponse(500, [
        'success' => false,
        'message' => 'Terjadi kesalahan pada database.'
    ]);

} catch (Throwable $e) {
    error_log('Facility API Error: ' . $e->getMessage());

    sendResponse(500, [
        'success' => false,
        'message' => 'Terjadi kesalahan pada server.'
    ]);
}
