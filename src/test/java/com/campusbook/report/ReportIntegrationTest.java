package com.campusbook.report;

import com.campusbook.model.Admin;
import com.campusbook.model.Booking;
import com.campusbook.model.BookingStatus;
import com.campusbook.model.Facility;
import com.campusbook.model.Student;
import com.campusbook.model.User;
import com.campusbook.service.ApiClient;
import com.campusbook.service.AuthService;
import com.campusbook.service.BookingRepository;
import com.campusbook.service.JsonUtil;
import com.campusbook.service.ReportService;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Pengujian otomatis untuk Modul Riwayat, Laporan, dan Integrasi CampusBook.
 * Gaya pengujian selaras dengan AuthAccessTest (tanpa library eksternal / JUnit).
 *
 * Menguji:
 * 1. Perubahan additif pada Booking (kompatibilitas constructor lama & baru)
 * 2. Parser & serializer JSON murni Java (JsonUtil)
 * 3. BookingRepository mode lokal (CRUD & filter)
 * 4. ReportService mode lokal (riwayat terurut terbaru, ringkasan status, generateReport)
 * 5. Mode remote dengan HttpServer bawaan JDK (AuthService 200 & 401, history, summary 200/403, error 500)
 */
public class ReportIntegrationTest {
    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        System.out.println("=== CampusBook: Pengujian Modul Riwayat, Laporan, & Integrasi ===\n");

        testBookingAdditiveCompatibility();
        testJsonUtilParsingAndSerialization();
        testLocalBookingRepositoryCrudAndQueries();
        testReportServiceLocalBehaviorAndFileExport();
        testRemoteModeWithEmbeddedHttpServer();

        System.out.printf("%nRingkasan: %d LULUS, %d GAGAL%n", passed, failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void testBookingAdditiveCompatibility() {
        Facility lab = new Facility(1, "Lab RPL", "Laboratorium", 40, true, "Lab pemrograman");
        LocalDateTime start = LocalDateTime.of(2026, 5, 10, 9, 0);
        LocalDateTime end = LocalDateTime.of(2026, 5, 10, 11, 0);

        Booking legacy1 = new Booking(101, start, end);
        assertEquals("Constructor lama Booking(id, start, end) default studentId = 0", 0, legacy1.getStudentId());
        assertEquals("Constructor lama default status = PENDING", BookingStatus.PENDING, legacy1.getStatus());

        Booking legacy2 = new Booking(102, lab, start, end);
        assertEquals("Constructor lama Booking(id, facility, start, end) tetap menyimpan facility",
                "Lab RPL", legacy2.getFacility().getName());

        Booking extended = new Booking(103, 7, lab, start, end, BookingStatus.REJECTED, "Ruang dipakai ujian");
        assertEquals("Constructor additif menyimpan studentId", 7, extended.getStudentId());
        assertEquals("Constructor additif menyimpan status REJECTED", BookingStatus.REJECTED, extended.getStatus());
        assertEquals("Constructor additif menyimpan rejectionReason", "Ruang dipakai ujian", extended.getRejectionReason());

        extended.setStudentId(9);
        assertEquals("Setter additif setStudentId berfungsi", 9, extended.getStudentId());
    }

    private static void testJsonUtilParsingAndSerialization() {
        String sample = "{\"success\":true,\"count\":2,\"ratio\":0.5,\"note\":null,"
                + "\"text\":\"Halo \\\"Kampus\\\"\\nBaris 2\","
                + "\"nested\":{\"id\":10,\"active\":false},"
                + "\"items\":[1,\"dua\",true]}";

        Map<String, Object> obj = JsonUtil.parseObject(sample);
        assertTrue("JsonUtil parse boolean true", JsonUtil.getBoolean(obj, "success", false));
        assertEquals("JsonUtil parse integer", 2, JsonUtil.getInt(obj, "count", -1));
        assertEquals("JsonUtil parse null dengan default", "kosong", JsonUtil.getString(obj, "note", "kosong"));
        assertEquals("JsonUtil unescape kutip dan newline", "Halo \"Kampus\"\nBaris 2",
                JsonUtil.getString(obj, "text", ""));

        Map<String, Object> nested = JsonUtil.getObject(obj, "nested");
        assertTrue("JsonUtil parse nested object tidak null", nested != null);
        assertEquals("JsonUtil parse nested int", 10, JsonUtil.getInt(nested, "id", 0));
        assertFalse("JsonUtil parse nested boolean false", JsonUtil.getBoolean(nested, "active", true));

        List<Object> items = JsonUtil.getList(obj, "items");
        assertEquals("JsonUtil parse array panjang 3", 3, items.size());
        assertEquals("JsonUtil parse elemen array string", "dua", items.get(1));

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("email", "zahid@campusbook.ac.id");
        payload.put("reason", "Bentrok \"jadwal\"");
        payload.put("count", 4);
        String serialized = JsonUtil.toJson(payload);
        Map<String, Object> roundTrip = JsonUtil.parseObject(serialized);
        assertEquals("JsonUtil round-trip string ber-escape", "Bentrok \"jadwal\"",
                JsonUtil.getString(roundTrip, "reason", ""));
        assertEquals("JsonUtil round-trip angka", 4, JsonUtil.getInt(roundTrip, "count", 0));

        boolean threwInvalid = false;
        try {
            JsonUtil.parse("{invalid json");
        } catch (IllegalArgumentException e) {
            threwInvalid = true;
        }
        assertTrue("JsonUtil menolak format JSON rusak dengan IllegalArgumentException", threwInvalid);
    }

    private static void testLocalBookingRepositoryCrudAndQueries() {
        BookingRepository repo = new BookingRepository();

        List<Booking> all = repo.findAll();
        assertEquals("Repository lokal memuat 10 data demo", 10, all.size());

        Booking rejected = repo.findById(3);
        assertTrue("findById(3) menemukan data booking", rejected != null);
        assertEquals("Booking #3 berstatus REJECTED", BookingStatus.REJECTED, rejected.getStatus());
        assertTrue("Booking #3 memiliki alasan penolakan",
                rejected.getRejectionReason() != null && !rejected.getRejectionReason().isBlank());
        assertEquals("Booking #3 merujuk Auditorium Utama", "Auditorium Utama", rejected.getFacility().getName());

        assertEquals("findByStudent(1) mengembalikan 5 peminjaman", 5, repo.findByStudent(1).size());
        assertEquals("findByStatus(PENDING) mengembalikan 3 peminjaman", 3, repo.findByStatus(BookingStatus.PENDING).size());
        assertEquals("findByStatus(APPROVED) mengembalikan 3 peminjaman", 3, repo.findByStatus(BookingStatus.APPROVED).size());
        assertEquals("findByStatus(REJECTED) mengembalikan 2 peminjaman", 2, repo.findByStatus(BookingStatus.REJECTED).size());
        assertEquals("findByStatus(CANCELLED) mengembalikan 2 peminjaman", 2, repo.findByStatus(BookingStatus.CANCELLED).size());
        assertEquals("findByStudentAndStatus(1, APPROVED) mengembalikan 2 peminjaman",
                2, repo.findByStudentAndStatus(1, BookingStatus.APPROVED).size());

        // Uji CRUD pada repository kosong
        BookingRepository emptyRepo = new BookingRepository(false);
        assertEquals("Repository tanpa seed berawal kosong", 0, emptyRepo.findAll().size());

        Facility lab = new Facility(1, "Lab RPL", "Laboratorium", 40, true, "Lab");
        Booking baru = new Booking(0, 1, lab,
                LocalDateTime.of(2026, 6, 1, 8, 0),
                LocalDateTime.of(2026, 6, 1, 10, 0));
        assertTrue("save() booking baru berhasil", emptyRepo.save(baru));
        assertTrue("save() otomatis menetapkan ID > 0", baru.getId() > 0);
        assertFalse("save() ID duplikat ditolak", emptyRepo.save(baru));

        baru.updateStatus(BookingStatus.APPROVED);
        assertTrue("update() booking terdaftar berhasil", emptyRepo.update(baru));
        assertEquals("Status setelah update tersimpan sebagai APPROVED",
                BookingStatus.APPROVED, emptyRepo.findById(baru.getId()).getStatus());

        assertTrue("delete() booking terdaftar berhasil", emptyRepo.delete(baru.getId()));
        assertTrue("findById() setelah delete mengembalikan null", emptyRepo.findById(baru.getId()) == null);
        assertFalse("delete() ID tidak ada mengembalikan false", emptyRepo.delete(999));
    }

    private static void testReportServiceLocalBehaviorAndFileExport() {
        BookingRepository repo = new BookingRepository();
        ReportService reportService = new ReportService(repo);

        Student zahid = new Student(1, "Zahid Abdullah Nur Mukhlihsin",
                "zahid@campusbook.ac.id", AuthService.hashPassword("student123"), "230101001");
        Admin admin = new Admin(2, "Admin Kampus",
                "admin@campusbook.ac.id", AuthService.hashPassword("admin123"), "198501012010011001");

        // Null guard
        boolean threwOnNullStudent = false;
        try {
            reportService.getBookingHistory(null);
        } catch (IllegalArgumentException e) {
            threwOnNullStudent = true;
        }
        assertTrue("getBookingHistory(null) melempar IllegalArgumentException", threwOnNullStudent);

        // Riwayat mahasiswa urut terbaru dulu
        List<Booking> history = reportService.getBookingHistory(zahid);
        assertEquals("Riwayat Zahid berisi 5 peminjaman", 5, history.size());
        assertEquals("Riwayat paling atas harus Booking #5 (2026-05-10)", 5, history.get(0).getId());
        assertEquals("Riwayat paling bawah harus Booking #4 (2026-04-28)", 4, history.get(4).getId());

        boolean sortedNewestFirst = true;
        for (int i = 0; i < history.size() - 1; i++) {
            if (history.get(i).getStartTime().isBefore(history.get(i + 1).getStartTime())) {
                sortedNewestFirst = false;
                break;
            }
        }
        assertTrue("Seluruh riwayat terurut dari waktu mulai terbaru ke terlama", sortedNewestFirst);

        // Ringkasan per status
        Map<BookingStatus, Integer> summary = reportService.getBookingSummary();
        assertEquals("Ringkasan memuat tepat 4 status enum", 4, summary.size());
        assertEquals("Ringkasan lokal PENDING = 3", 3, summary.get(BookingStatus.PENDING));
        assertEquals("Ringkasan lokal APPROVED = 3", 3, summary.get(BookingStatus.APPROVED));
        assertEquals("Ringkasan lokal REJECTED = 2", 2, summary.get(BookingStatus.REJECTED));
        assertEquals("Ringkasan lokal CANCELLED = 2", 2, summary.get(BookingStatus.CANCELLED));

        // RBAC pada getBookingSummary(User)
        Map<BookingStatus, Integer> adminSummary = reportService.getBookingSummary(admin);
        assertEquals("Admin diizinkan mengambil ringkasan lokal", 3, adminSummary.get(BookingStatus.APPROVED));

        boolean studentDenied = false;
        try {
            reportService.getBookingSummary(zahid);
        } catch (SecurityException e) {
            studentDenied = true;
        }
        assertTrue("Mahasiswa ditolak saat memanggil getBookingSummary(student) lokal", studentDenied);

        // buildReportText & generateReport -> tulis file ke build/reports/
        String reportText = reportService.buildReportText();
        assertTrue("Teks laporan memuat judul CampusBook", reportText.contains("LAPORAN PEMINJAMAN FASILITAS KAMPUS"));
        assertTrue("Teks laporan memuat status REJECTED dan alasan penolakan",
                reportText.contains("REJECTED") && reportText.contains("Bentrok dengan jadwal seminar nasional fakultas"));

        reportService.generateReport();
        Path savedFile = reportService.getLastGeneratedReportPath();
        assertTrue("generateReport() mencatat path file tersimpan", savedFile != null);
        assertTrue("File laporan tersimpan di direktori build/reports/",
                savedFile != null && savedFile.toString().replace('\\', '/').contains("build/reports/"));
        assertTrue("File laporan benar-benar ada di disk", savedFile != null && Files.exists(savedFile));

        if (savedFile != null && Files.exists(savedFile)) {
            try {
                String content = Files.readString(savedFile, StandardCharsets.UTF_8);
                assertTrue("Isi file laporan di disk memuat ringkasan TOTAL", content.contains("TOTAL"));
            } catch (IOException e) {
                assertTrue("Gagal membaca file laporan hasil generateReport(): " + e.getMessage(), false);
            }
        }
    }

    private static void testRemoteModeWithEmbeddedHttpServer() {
        HttpServer server = null;
        try {
            server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            int port = server.getAddress().getPort();
            String baseUrl = "http://127.0.0.1:" + port;

            // Mock /api/auth/login.php (menguji kompatibilitas AuthService untuk 200 & 401 JSON)
            server.createContext("/api/auth/login.php", exchange -> {
                String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                Map<String, Object> req = JsonUtil.parseObject(body);
                String email = JsonUtil.getString(req, "email", "");
                String password = JsonUtil.getString(req, "password", "");

                if ("zahid@campusbook.ac.id".equalsIgnoreCase(email) && "student123".equals(password)) {
                    String okJson = "{\"success\":true,\"message\":\"Login berhasil.\","
                            + "\"user\":{\"id\":1,\"name\":\"Zahid Abdullah Nur Mukhlihsin\","
                            + "\"email\":\"zahid@campusbook.ac.id\",\"role\":\"STUDENT\",\"nim\":\"230101001\",\"nip\":\"\"}}";
                    writeJson(exchange, 200, okJson);
                } else {
                    String unauthJson = "{\"success\":false,\"message\":\"Email atau kata sandi tidak sesuai.\"}";
                    writeJson(exchange, 401, unauthJson);
                }
            });

            // Mock /api/bookings/history.php
            server.createContext("/api/bookings/history.php", exchange -> {
                String query = exchange.getRequestURI().getQuery();
                if (query != null && query.contains("status=INVALID")) {
                    writeJson(exchange, 400,
                            "{\"success\":false,\"message\":\"Parameter status tidak valid.\",\"data\":null}");
                    return;
                }

                String booking1 = "{\"id\":21,\"student_id\":1,\"facility_id\":1,"
                        + "\"facility\":{\"id\":1,\"name\":\"Lab RPL\",\"type\":\"Laboratorium\",\"capacity\":40,\"active\":true,\"description\":\"Lab B2\"},"
                        + "\"start_time\":\"2026-05-03 08:00:00\",\"end_time\":\"2026-05-03 10:00:00\","
                        + "\"status\":\"REJECTED\",\"rejection_reason\":\"Bentrok \\\"Seminar\\\" Kampus\"}";
                String booking2 = "{\"id\":22,\"student_id\":1,\"facility_id\":2,"
                        + "\"facility_name\":\"Ruang Diskusi A\",\"facility_type\":\"Ruang Diskusi\",\"facility_capacity\":12,\"facility_active\":true,"
                        + "\"start_time\":\"2026-05-11 13:00:00\",\"end_time\":\"2026-05-11 15:00:00\","
                        + "\"status\":\"APPROVED\",\"rejection_reason\":\"\"}";
                String booking3 = "{\"id\":23,\"student_id\":3,\"facility_id\":3,"
                        + "\"facility\":{\"id\":3,\"name\":\"Auditorium Utama\",\"type\":\"Auditorium\",\"capacity\":250,\"active\":true,\"description\":\"Utama\"},"
                        + "\"start_time\":\"2026-05-12 09:00:00\",\"end_time\":\"2026-05-12 12:00:00\","
                        + "\"status\":\"PENDING\",\"rejection_reason\":\"\"}";

                String itemsJson;
                if (query != null && query.contains("student_id=1") && query.contains("status=REJECTED")) {
                    itemsJson = "[" + booking1 + "]";
                } else if (query != null && query.contains("student_id=1")) {
                    itemsJson = "[" + booking1 + "," + booking2 + "]";
                } else if (query != null && query.contains("id=21")) {
                    itemsJson = "[" + booking1 + "]";
                } else {
                    itemsJson = "[" + booking1 + "," + booking2 + "," + booking3 + "]";
                }

                String response = "{\"success\":true,\"message\":\"Riwayat dimuat.\","
                        + "\"data\":{\"source\":\"mock\",\"bookings\":" + itemsJson + "}}";
                writeJson(exchange, 200, response);
            });

            // Mock /api/reports/summary.php
            server.createContext("/api/reports/summary.php", exchange -> {
                String role = exchange.getRequestHeaders().getFirst("X-User-Role");
                if (role == null || role.isBlank()) {
                    writeJson(exchange, 401,
                            "{\"success\":false,\"message\":\"Akses memerlukan header X-User-Role.\",\"data\":null}");
                } else if (!"ADMIN".equalsIgnoreCase(role)) {
                    writeJson(exchange, 403,
                            "{\"success\":false,\"message\":\"Akses ditolak. Hanya untuk ADMIN.\",\"data\":null}");
                } else {
                    writeJson(exchange, 200,
                            "{\"success\":true,\"message\":\"Ringkasan dimuat.\","
                                    + "\"data\":{\"source\":\"mock\",\"by_status\":"
                                    + "{\"PENDING\":1,\"APPROVED\":1,\"REJECTED\":1,\"CANCELLED\":0},\"total\":3}}");
                }
            });

            // Mock endpoint HTTP 500
            server.createContext("/api/error500.php", exchange ->
                    writeJson(exchange, 500, "{\"success\":false,\"message\":\"Simulasi gangguan basis data.\"}"));

            server.start();

            ApiClient apiClient = new ApiClient(baseUrl);

            // 1. Kompatibilitas AuthService remote (200 & 401 JSON)
            AuthService remoteAuth = new AuthService(apiClient, true);
            User loggedIn = remoteAuth.login("zahid@campusbook.ac.id", "student123");
            assertTrue("AuthService remote login valid tetap berhasil (HTTP 200)",
                    loggedIn instanceof Student && loggedIn.isLoggedIn());

            User invalidLogin = remoteAuth.login("zahid@campusbook.ac.id", "passwordsalah");
            assertTrue("AuthService remote login gagal (HTTP 401 JSON) mengembalikan null tanpa crash",
                    invalidLogin == null);
            assertEquals("ApiClient mencatat lastStatusCode = 401 setelah login gagal",
                    401, apiClient.getLastStatusCode());

            // 2. BookingRepository & ReportService mode remote
            BookingRepository remoteRepo = new BookingRepository(apiClient, true, false);
            ReportService remoteReport = new ReportService(remoteRepo);

            List<Booking> allRemote = remoteRepo.findAll();
            assertEquals("Mode remote findAll() memuat 3 booking dari mock server", 3, allRemote.size());

            Booking foundById = remoteRepo.findById(21);
            assertTrue("Mode remote findById(21) menemukan booking", foundById != null);
            assertEquals("Mode remote parsing rejectionReason dengan kutip ter-escape",
                    "Bentrok \"Seminar\" Kampus", foundById.getRejectionReason());
            assertEquals("Mode remote parsing nested facility", "Lab RPL", foundById.getFacility().getName());

            Student zahid = (Student) loggedIn;
            List<Booking> remoteHistory = remoteReport.getBookingHistory(zahid);
            assertEquals("Mode remote getBookingHistory(zahid) mengembalikan 2 item", 2, remoteHistory.size());
            assertEquals("Mode remote riwayat diurutkan terbaru dulu (Booking #22 duluan)",
                    22, remoteHistory.get(0).getId());
            assertEquals("Mode remote parsing kolom flat facility_name",
                    "Ruang Diskusi A", remoteHistory.get(0).getFacility().getName());

            // 3. Ringkasan remote (ADMIN 200 vs STUDENT 403)
            Map<BookingStatus, Integer> remoteSummary = remoteReport.getBookingSummary();
            assertEquals("Mode remote summary PENDING = 1", 1, remoteSummary.get(BookingStatus.PENDING));
            assertEquals("Mode remote summary APPROVED = 1", 1, remoteSummary.get(BookingStatus.APPROVED));
            assertEquals("Mode remote summary REJECTED = 1", 1, remoteSummary.get(BookingStatus.REJECTED));
            assertEquals("Mode remote summary CANCELLED = 0", 0, remoteSummary.get(BookingStatus.CANCELLED));

            boolean got403 = false;
            try {
                remoteReport.getBookingSummary(zahid);
            } catch (ApiClient.ApiException ex) {
                got403 = (ex.getStatusCode() == 403) && ex.getMessage().contains("HTTP 403");
            }
            assertTrue("Mode remote summary dengan peran STUDENT melempar ApiException HTTP 403 berbahasa Indonesia",
                    got403);

            // 4. Penanganan HTTP 500 di ApiClient
            boolean got500 = false;
            try {
                apiClient.get("/api/error500.php");
            } catch (ApiClient.ApiException ex) {
                got500 = (ex.getStatusCode() == 500)
                        && ex.getMessage().contains("HTTP 500")
                        && ex.getMessage().contains("Simulasi gangguan basis data.");
            }
            assertTrue("ApiClient melempar ApiException berbahasa Indonesia pada HTTP 500", got500);

        } catch (IOException e) {
            assertTrue("Gagal menjalankan embedded HttpServer untuk pengujian remote: " + e.getMessage(), false);
        } finally {
            if (server != null) {
                server.stop(0);
            }
        }
    }

    private static void writeJson(HttpExchange exchange, int statusCode, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(statusCode, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }

    // --- Minimal Assertion Helpers (gaya AuthAccessTest) ---

    private static void assertTrue(String label, boolean condition) {
        if (condition) {
            passed++;
            System.out.println("[PASS] " + label);
        } else {
            failed++;
            System.err.println("[FAIL] " + label);
        }
    }

    private static void assertFalse(String label, boolean condition) {
        assertTrue(label, !condition);
    }

    private static void assertEquals(String label, Object expected, Object actual) {
        boolean eq = (expected == null) ? (actual == null) : expected.equals(actual);
        if (eq) {
            passed++;
            System.out.println("[PASS] " + label);
        } else {
            failed++;
            System.err.printf("[FAIL] %s (expected=%s, actual=%s)%n", label, expected, actual);
        }
    }
}
