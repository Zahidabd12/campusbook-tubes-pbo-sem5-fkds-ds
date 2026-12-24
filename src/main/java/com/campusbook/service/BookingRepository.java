package com.campusbook.service;

import com.campusbook.model.Booking;
import com.campusbook.model.BookingStatus;
import com.campusbook.model.Facility;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Repository akses data peminjaman ({@link Booking}) sesuai Final Class Diagram CampusBook.
 *
 * Mendukung dua mode operasi (mengikuti pola {@link AuthService}):
 * <ol>
 *     <li>Mode Lokal (in-memory) dengan data demo bawaan untuk pengujian mandiri/offline.</li>
 *     <li>Mode Remote melalui {@link ApiClient} ke backend PHP REST API.</li>
 * </ol>
 */
public class BookingRepository {
    private static final DateTimeFormatter MYSQL_DATETIME_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter SHORT_DATETIME_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final Map<Integer, Booking> localStore = new LinkedHashMap<>();
    private final ApiClient apiClient;
    private boolean useRemoteApi;
    private int nextLocalId = 1;

    /**
     * Constructor default menggunakan mode lokal in-memory lengkap dengan data demo.
     */
    public BookingRepository() {
        this(null, false, true);
    }

    /**
     * Constructor mode lokal dengan opsi apakah data demo otomatis diisi.
     *
     * @param seedDemoData {@code true} untuk mengisi data demo awal, {@code false} untuk store kosong
     */
    public BookingRepository(boolean seedDemoData) {
        this(null, false, seedDemoData);
    }

    /**
     * Constructor dengan pilihan mode lokal atau remote PHP REST API.
     *
     * @param apiClient    instance {@link ApiClient} yang mengarah ke server PHP
     * @param useRemoteApi {@code true} untuk mode remote API, {@code false} untuk mode lokal
     */
    public BookingRepository(ApiClient apiClient, boolean useRemoteApi) {
        this(apiClient, useRemoteApi, true);
    }

    /**
     * Constructor lengkap untuk mengatur klien API, mode operasi, dan pengisian data demo lokal.
     *
     * @param apiClient    instance {@link ApiClient} (wajib tidak null bila mode remote aktif)
     * @param useRemoteApi {@code true} untuk mode remote API, {@code false} untuk mode lokal
     * @param seedDemoData {@code true} untuk mengisi data demo lokal
     */
    public BookingRepository(ApiClient apiClient, boolean useRemoteApi, boolean seedDemoData) {
        this.apiClient = apiClient;
        this.useRemoteApi = useRemoteApi;
        if (seedDemoData) {
            seedDemoBookings();
        }
    }

    /**
     * Mengambil seluruh data peminjaman.
     * Signature sesuai Final Class Diagram: {@code + findAll() : List}
     *
     * @return daftar seluruh peminjaman
     */
    public List<Booking> findAll() {
        if (useRemoteApi) {
            return fetchRemoteBookings("/api/bookings/history.php");
        }
        return new ArrayList<>(localStore.values());
    }

    /**
     * Mencari satu data peminjaman berdasarkan ID.
     * Signature sesuai Final Class Diagram: {@code + findById(id) : Booking}
     *
     * @param id ID peminjaman
     * @return objek {@link Booking}, atau {@code null} jika tidak ditemukan
     */
    public Booking findById(int id) {
        if (id <= 0) {
            return null;
        }
        if (useRemoteApi) {
            List<Booking> bookings = fetchRemoteBookings("/api/bookings/history.php?id=" + id);
            for (Booking booking : bookings) {
                if (booking.getId() == id) {
                    return booking;
                }
            }
            return null;
        }
        return localStore.get(id);
    }

    /**
     * Menyimpan data peminjaman baru.
     * Signature sesuai Final Class Diagram: {@code + save(Booking) : boolean}
     *
     * @param booking objek peminjaman baru
     * @return {@code true} jika berhasil disimpan, {@code false} jika data tidak valid atau ID sudah terdaftar
     */
    public boolean save(Booking booking) {
        if (booking == null) {
            return false;
        }
        if (useRemoteApi) {
            ApiClient client = requireApiClient();
            String response = client.postOrThrow("/api/bookings/index.php", toBookingPayload(booking), null);
            Map<String, Object> parsed = JsonUtil.parseObject(response);
            return JsonUtil.getBoolean(parsed, "success", false);
        }

        int id = booking.getId();
        if (id <= 0) {
            id = nextLocalId++;
            booking.setId(id);
        } else {
            if (localStore.containsKey(id)) {
                return false;
            }
            if (id >= nextLocalId) {
                nextLocalId = id + 1;
            }
        }
        localStore.put(id, booking);
        return true;
    }

    /**
     * Memperbarui data peminjaman yang sudah ada.
     * Signature sesuai Final Class Diagram: {@code + update(Booking) : boolean}
     *
     * @param booking objek peminjaman dengan ID yang sudah terdaftar
     * @return {@code true} jika berhasil diperbarui, {@code false} jika tidak valid atau tidak ditemukan
     */
    public boolean update(Booking booking) {
        if (booking == null || booking.getId() <= 0) {
            return false;
        }
        if (useRemoteApi) {
            ApiClient client = requireApiClient();
            String response = client.putOrThrow(
                    "/api/bookings/index.php?id=" + booking.getId(),
                    toBookingPayload(booking),
                    null
            );
            Map<String, Object> parsed = JsonUtil.parseObject(response);
            return JsonUtil.getBoolean(parsed, "success", false);
        }

        if (!localStore.containsKey(booking.getId())) {
            return false;
        }
        localStore.put(booking.getId(), booking);
        return true;
    }

    /**
     * Menghapus data peminjaman berdasarkan ID.
     * Signature sesuai Final Class Diagram: {@code + delete(id) : boolean}
     *
     * @param id ID peminjaman yang akan dihapus
     * @return {@code true} jika berhasil dihapus, {@code false} jika ID tidak ditemukan
     */
    public boolean delete(int id) {
        if (id <= 0) {
            return false;
        }
        if (useRemoteApi) {
            ApiClient client = requireApiClient();
            String response = client.deleteOrThrow("/api/bookings/index.php?id=" + id, null);
            Map<String, Object> parsed = JsonUtil.parseObject(response);
            return JsonUtil.getBoolean(parsed, "success", false);
        }
        return localStore.remove(id) != null;
    }

    // --- Method Query Tambahan ---

    /**
     * Mengambil daftar peminjaman berdasarkan ID mahasiswa.
     *
     * @param studentId ID mahasiswa
     * @return daftar peminjaman milik mahasiswa tersebut
     */
    public List<Booking> findByStudent(int studentId) {
        if (studentId <= 0) {
            return Collections.emptyList();
        }
        if (useRemoteApi) {
            return fetchRemoteBookings("/api/bookings/history.php?student_id=" + studentId);
        }
        List<Booking> result = new ArrayList<>();
        for (Booking booking : localStore.values()) {
            if (booking.getStudentId() == studentId) {
                result.add(booking);
            }
        }
        return result;
    }

    /**
     * Mengambil daftar peminjaman berdasarkan status tertentu.
     *
     * @param status status peminjaman yang dicari
     * @return daftar peminjaman dengan status tersebut
     */
    public List<Booking> findByStatus(BookingStatus status) {
        if (status == null) {
            return Collections.emptyList();
        }
        if (useRemoteApi) {
            return fetchRemoteBookings("/api/bookings/history.php?status=" + status.name());
        }
        List<Booking> result = new ArrayList<>();
        for (Booking booking : localStore.values()) {
            if (booking.getStatus() == status) {
                result.add(booking);
            }
        }
        return result;
    }

    /**
     * Mengambil daftar peminjaman dengan filter kombinasi mahasiswa dan status.
     *
     * @param studentId ID mahasiswa (<= 0 untuk mengabaikan filter mahasiswa)
     * @param status    status peminjaman ({@code null} untuk mengabaikan filter status)
     * @return daftar peminjaman yang cocok
     */
    public List<Booking> findByStudentAndStatus(int studentId, BookingStatus status) {
        if (useRemoteApi) {
            StringBuilder path = new StringBuilder("/api/bookings/history.php");
            boolean hasQuery = false;
            if (studentId > 0) {
                path.append("?student_id=").append(studentId);
                hasQuery = true;
            }
            if (status != null) {
                path.append(hasQuery ? "&" : "?").append("status=").append(status.name());
            }
            return fetchRemoteBookings(path.toString());
        }

        List<Booking> result = new ArrayList<>();
        for (Booking booking : localStore.values()) {
            boolean matchStudent = (studentId <= 0) || (booking.getStudentId() == studentId);
            boolean matchStatus = (status == null) || (booking.getStatus() == status);
            if (matchStudent && matchStatus) {
                result.add(booking);
            }
        }
        return result;
    }

    /**
     * Mengambil ringkasan jumlah peminjaman per status.
     * Pada mode remote memanggil {@code GET /api/reports/summary.php} dengan header {@code X-User-Role}.
     *
     * @param userRole nilai header peran pengguna (misalnya {@code "ADMIN"})
     * @return peta jumlah peminjaman untuk seluruh {@link BookingStatus}
     */
    public Map<BookingStatus, Integer> fetchSummary(String userRole) {
        if (!useRemoteApi) {
            Map<BookingStatus, Integer> summary = createEmptyStatusSummary();
            for (Booking booking : localStore.values()) {
                BookingStatus status = booking.getStatus();
                if (status != null) {
                    summary.put(status, summary.get(status) + 1);
                }
            }
            return summary;
        }

        ApiClient client = requireApiClient();
        Map<String, String> headers = new LinkedHashMap<>();
        if (userRole != null && !userRole.isBlank()) {
            headers.put("X-User-Role", userRole.trim().toUpperCase());
        }
        String response = client.getOrThrow("/api/reports/summary.php", headers);
        return parseSummaryResponse(response);
    }

    // --- Konfigurasi Mode ---

    public boolean isUseRemoteApi() {
        return useRemoteApi;
    }

    public void setUseRemoteApi(boolean useRemoteApi) {
        this.useRemoteApi = useRemoteApi;
    }

    public ApiClient getApiClient() {
        return apiClient;
    }

    // --- Helper Parsing JSON & Serialisasi ---

    /**
     * Mem-parse respons JSON dari endpoint {@code /api/bookings/history.php} menjadi daftar {@link Booking}.
     *
     * @param json teks JSON respons dari server PHP
     * @return daftar objek {@link Booking}
     */
    public static List<Booking> parseBookingsResponse(String json) {
        Map<String, Object> root = JsonUtil.parseObject(json);
        boolean success = JsonUtil.getBoolean(root, "success", false);
        if (!success) {
            String message = JsonUtil.getString(root, "message", "Gagal memuat riwayat peminjaman dari server.");
            throw new ApiClient.ApiException(message, 200, json);
        }

        List<Object> rawItems;
        Map<String, Object> dataObject = JsonUtil.getObject(root, "data");
        if (dataObject != null) {
            rawItems = JsonUtil.getList(dataObject, "bookings");
        } else {
            rawItems = JsonUtil.getList(root, "data");
        }

        List<Booking> result = new ArrayList<>();
        for (Object item : rawItems) {
            if (item instanceof Map<?, ?> rawMap) {
                @SuppressWarnings("unchecked")
                Map<String, Object> bookingMap = (Map<String, Object>) rawMap;
                result.add(mapToBooking(bookingMap));
            }
        }
        return result;
    }

    /**
     * Mem-parse respons JSON dari endpoint {@code /api/reports/summary.php} menjadi peta ringkasan status.
     *
     * @param json teks JSON respons dari server PHP
     * @return peta jumlah peminjaman per {@link BookingStatus}
     */
    public static Map<BookingStatus, Integer> parseSummaryResponse(String json) {
        Map<String, Object> root = JsonUtil.parseObject(json);
        boolean success = JsonUtil.getBoolean(root, "success", false);
        if (!success) {
            String message = JsonUtil.getString(root, "message", "Gagal memuat ringkasan laporan dari server.");
            throw new ApiClient.ApiException(message, 200, json);
        }

        Map<BookingStatus, Integer> summary = createEmptyStatusSummary();
        Map<String, Object> dataObject = JsonUtil.getObject(root, "data");
        if (dataObject == null) {
            return summary;
        }

        Map<String, Object> byStatus = JsonUtil.getObject(dataObject, "by_status");
        Map<String, Object> source = (byStatus != null) ? byStatus : dataObject;

        for (BookingStatus status : BookingStatus.values()) {
            int count = JsonUtil.getInt(source, status.name(), 0);
            summary.put(status, Math.max(0, count));
        }
        return summary;
    }

    /**
     * Mem-parse string tanggal/waktu format MySQL atau ISO-8601 menjadi {@link LocalDateTime}.
     *
     * @param value string tanggal/waktu
     * @return objek {@link LocalDateTime}, atau {@code null} jika string kosong
     */
    public static LocalDateTime parseDateTime(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String trimmed = value.trim();
        try {
            return LocalDateTime.parse(trimmed, MYSQL_DATETIME_FORMAT);
        } catch (DateTimeParseException ignored) {
            // Coba format alternatif
        }
        try {
            return LocalDateTime.parse(trimmed, SHORT_DATETIME_FORMAT);
        } catch (DateTimeParseException ignored) {
            // Coba ISO-8601
        }
        try {
            return LocalDateTime.parse(trimmed);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Format waktu peminjaman tidak dikenali: " + value, e);
        }
    }

    private List<Booking> fetchRemoteBookings(String endpointPath) {
        ApiClient client = requireApiClient();
        String response = client.getOrThrow(endpointPath);
        return parseBookingsResponse(response);
    }

    private ApiClient requireApiClient() {
        if (apiClient == null) {
            throw new IllegalStateException("ApiClient belum dikonfigurasi untuk mode remote API.");
        }
        return apiClient;
    }

    private static Booking mapToBooking(Map<String, Object> map) {
        int id = JsonUtil.getInt(map, "id", 0);
        int studentId = JsonUtil.getInt(map, "student_id", 0);
        LocalDateTime startTime = parseDateTime(JsonUtil.getString(map, "start_time", ""));
        LocalDateTime endTime = parseDateTime(JsonUtil.getString(map, "end_time", ""));
        String statusText = JsonUtil.getString(map, "status", BookingStatus.PENDING.name());
        BookingStatus status = parseStatus(statusText);
        String rejectionReason = JsonUtil.getString(map, "rejection_reason", "");

        Facility facility = mapToFacility(map);
        return new Booking(id, studentId, facility, startTime, endTime, status, rejectionReason);
    }

    private static Facility mapToFacility(Map<String, Object> bookingMap) {
        Map<String, Object> nested = JsonUtil.getObject(bookingMap, "facility");
        if (nested != null) {
            return new Facility(
                    JsonUtil.getInt(nested, "id", JsonUtil.getInt(bookingMap, "facility_id", 0)),
                    JsonUtil.getString(nested, "name", "Fasilitas Tidak Diketahui"),
                    JsonUtil.getString(nested, "type", "Umum"),
                    JsonUtil.getInt(nested, "capacity", 0),
                    JsonUtil.getBoolean(nested, "active", true),
                    JsonUtil.getString(nested, "description", "")
            );
        }

        int facilityId = JsonUtil.getInt(bookingMap, "facility_id", 0);
        String facilityName = JsonUtil.getString(bookingMap, "facility_name", "");
        if (facilityId <= 0 && facilityName.isBlank()) {
            return null;
        }
        return new Facility(
                facilityId,
                facilityName.isBlank() ? "Fasilitas #" + facilityId : facilityName,
                JsonUtil.getString(bookingMap, "facility_type", "Umum"),
                JsonUtil.getInt(bookingMap, "facility_capacity", 0),
                JsonUtil.getBoolean(bookingMap, "facility_active", true),
                JsonUtil.getString(bookingMap, "facility_description", "")
        );
    }

    private static BookingStatus parseStatus(String rawStatus) {
        if (rawStatus == null || rawStatus.isBlank()) {
            return BookingStatus.PENDING;
        }
        try {
            return BookingStatus.valueOf(rawStatus.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Status peminjaman dari server tidak valid: " + rawStatus, e);
        }
    }

    private static String toBookingPayload(Booking booking) {
        Map<String, Object> payload = new LinkedHashMap<>();
        if (booking.getId() > 0) {
            payload.put("id", booking.getId());
        }
        payload.put("student_id", booking.getStudentId());
        payload.put("facility_id", booking.getFacility() != null ? booking.getFacility().getId() : 0);
        payload.put("start_time", booking.getStartTime() != null
                ? booking.getStartTime().format(MYSQL_DATETIME_FORMAT) : null);
        payload.put("end_time", booking.getEndTime() != null
                ? booking.getEndTime().format(MYSQL_DATETIME_FORMAT) : null);
        payload.put("status", booking.getStatus() != null ? booking.getStatus().name() : BookingStatus.PENDING.name());
        payload.put("rejection_reason", booking.getRejectionReason() != null ? booking.getRejectionReason() : "");
        return JsonUtil.toJson(payload);
    }

    private static Map<BookingStatus, Integer> createEmptyStatusSummary() {
        Map<BookingStatus, Integer> summary = new EnumMap<>(BookingStatus.class);
        for (BookingStatus status : BookingStatus.values()) {
            summary.put(status, 0);
        }
        return summary;
    }

    /**
     * Mengisi data peminjaman demo lokal (10 peminjaman, 5 fasilitas, mencakup seluruh status)
     * yang selaras dengan {@code database/schema.sql} dan {@code backend/lib/demo_data.php}.
     */
    private void seedDemoBookings() {
        Facility labRpl = new Facility(1, "Lab RPL", "Laboratorium", 40, true,
                "Laboratorium Rekayasa Perangkat Lunak Gedung B Lt. 2");
        Facility ruangDiskusi = new Facility(2, "Ruang Diskusi A", "Ruang Diskusi", 12, true,
                "Ruang diskusi kelompok dilengkapi papan tulis dan proyektor");
        Facility auditorium = new Facility(3, "Auditorium Utama", "Auditorium", 250, true,
                "Auditorium utama untuk seminar, kuliah umum, dan kegiatan organisasi");
        Facility ruangKelas = new Facility(4, "Ruang Kelas 302", "Ruang Kelas", 45, true,
                "Ruang kelas reguler Gedung C Lt. 3");
        Facility studioMulti = new Facility(5, "Studio Multimedia", "Studio", 20, false,
                "Studio audio visual sedang dalam perawatan berkala");

        save(new Booking(1, 1, labRpl,
                LocalDateTime.of(2026, 5, 4, 8, 0), LocalDateTime.of(2026, 5, 4, 10, 0),
                BookingStatus.APPROVED, ""));
        save(new Booking(2, 1, ruangDiskusi,
                LocalDateTime.of(2026, 5, 6, 13, 0), LocalDateTime.of(2026, 5, 6, 15, 0),
                BookingStatus.PENDING, ""));
        save(new Booking(3, 1, auditorium,
                LocalDateTime.of(2026, 5, 2, 9, 0), LocalDateTime.of(2026, 5, 2, 12, 0),
                BookingStatus.REJECTED, "Bentrok dengan jadwal seminar nasional fakultas"));
        save(new Booking(4, 1, ruangKelas,
                LocalDateTime.of(2026, 4, 28, 15, 0), LocalDateTime.of(2026, 4, 28, 17, 0),
                BookingStatus.CANCELLED, ""));
        save(new Booking(5, 1, labRpl,
                LocalDateTime.of(2026, 5, 10, 10, 0), LocalDateTime.of(2026, 5, 10, 12, 0),
                BookingStatus.APPROVED, ""));

        save(new Booking(6, 3, ruangDiskusi,
                LocalDateTime.of(2026, 5, 8, 9, 0), LocalDateTime.of(2026, 5, 8, 11, 0),
                BookingStatus.APPROVED, ""));
        save(new Booking(7, 3, auditorium,
                LocalDateTime.of(2026, 5, 12, 13, 0), LocalDateTime.of(2026, 5, 12, 16, 0),
                BookingStatus.PENDING, ""));
        save(new Booking(8, 3, studioMulti,
                LocalDateTime.of(2026, 5, 5, 14, 0), LocalDateTime.of(2026, 5, 5, 16, 0),
                BookingStatus.REJECTED, "Fasilitas sedang dalam perawatan berkala"));

        save(new Booking(9, 4, ruangKelas,
                LocalDateTime.of(2026, 5, 9, 8, 0), LocalDateTime.of(2026, 5, 9, 10, 0),
                BookingStatus.PENDING, ""));
        save(new Booking(10, 4, ruangDiskusi,
                LocalDateTime.of(2026, 5, 1, 10, 0), LocalDateTime.of(2026, 5, 1, 12, 0),
                BookingStatus.CANCELLED, ""));
    }
}
