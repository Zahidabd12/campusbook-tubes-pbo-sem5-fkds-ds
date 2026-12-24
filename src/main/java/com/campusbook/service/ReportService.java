package com.campusbook.service;

import com.campusbook.model.Admin;
import com.campusbook.model.Booking;
import com.campusbook.model.BookingStatus;
import com.campusbook.model.Facility;
import com.campusbook.model.Student;
import com.campusbook.model.User;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Layanan riwayat peminjaman dan pembuatan ringkasan laporan CampusBook.
 * Relasi Final Class Diagram: {@code ReportService --> BookingRepository} (dependency).
 */
public class ReportService {
    private static final DateTimeFormatter DISPLAY_TIME_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final DateTimeFormatter FILE_TIMESTAMP_FORMAT =
            DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");
    private static final Comparator<Booking> NEWEST_FIRST = Comparator
            .comparing(Booking::getStartTime, Comparator.nullsLast(Comparator.reverseOrder()))
            .thenComparing(Comparator.comparingInt(Booking::getId).reversed());

    private final BookingRepository bookingRepository;
    private Path reportOutputDir;
    private Path lastGeneratedReportPath;
    private String remoteSummaryRole;

    /**
     * Constructor default menggunakan {@link BookingRepository} mode lokal.
     */
    public ReportService() {
        this(new BookingRepository(), Path.of("build", "reports"));
    }

    /**
     * Constructor dengan dependency injection {@link BookingRepository}.
     *
     * @param bookingRepository sumber data peminjaman
     */
    public ReportService(BookingRepository bookingRepository) {
        this(bookingRepository, Path.of("build", "reports"));
    }

    /**
     * Constructor dengan direktori keluaran laporan yang dapat dikonfigurasi.
     *
     * @param bookingRepository sumber data peminjaman
     * @param reportOutputDir   direktori penyimpanan file laporan teks
     */
    public ReportService(BookingRepository bookingRepository, Path reportOutputDir) {
        if (bookingRepository == null) {
            throw new IllegalArgumentException("BookingRepository tidak boleh kosong.");
        }
        this.bookingRepository = bookingRepository;
        this.reportOutputDir = (reportOutputDir != null) ? reportOutputDir : Path.of("build", "reports");
        this.remoteSummaryRole = Admin.ROLE;
    }

    /**
     * Mengambil riwayat peminjaman milik seorang mahasiswa, diurutkan dari yang terbaru.
     * Signature sesuai Final Class Diagram: {@code + getBookingHistory(Student) : List}
     *
     * @param student mahasiswa yang ingin dilihat riwayatnya
     * @return daftar peminjaman milik mahasiswa (urut terbaru dulu)
     */
    public List<Booking> getBookingHistory(Student student) {
        if (student == null) {
            throw new IllegalArgumentException("Data mahasiswa tidak boleh kosong.");
        }
        List<Booking> bookings = new ArrayList<>(bookingRepository.findByStudent(student.getId()));
        bookings.sort(NEWEST_FIRST);
        return bookings;
    }

    /**
     * Overload helper untuk mengambil riwayat peminjaman seorang mahasiswa dengan filter status.
     *
     * @param student      mahasiswa yang ingin dilihat riwayatnya
     * @param statusFilter status peminjaman yang diinginkan (boleh {@code null} untuk semua status)
     * @return daftar peminjaman milik mahasiswa (urut terbaru dulu)
     */
    public List<Booking> getBookingHistory(Student student, BookingStatus statusFilter) {
        if (student == null) {
            throw new IllegalArgumentException("Data mahasiswa tidak boleh kosong.");
        }
        if (statusFilter == null) {
            return getBookingHistory(student);
        }
        List<Booking> bookings = new ArrayList<>(
                bookingRepository.findByStudentAndStatus(student.getId(), statusFilter)
        );
        bookings.sort(NEWEST_FIRST);
        return bookings;
    }

    /**
     * Mengambil ringkasan jumlah peminjaman untuk setiap {@link BookingStatus}.
     * Pada mode remote memanggil endpoint {@code /api/reports/summary.php};
     * pada mode lokal menghitung langsung dari {@link BookingRepository}.
     * Signature sesuai Final Class Diagram: {@code + getBookingSummary() : Map}
     *
     * @return peta jumlah peminjaman untuk seluruh status (PENDING, APPROVED, REJECTED, CANCELLED)
     */
    public Map<BookingStatus, Integer> getBookingSummary() {
        if (bookingRepository.isUseRemoteApi()) {
            return bookingRepository.fetchSummary(remoteSummaryRole);
        }
        return countByStatus();
    }

    /**
     * Mengambil ringkasan jumlah peminjaman dengan memeriksa peran pengguna peminta.
     * Pada mode lokal menolak non-ADMIN secara langsung; pada mode remote meneruskan
     * header {@code X-User-Role} ke server PHP untuk diverifikasi.
     *
     * @param requester pengguna yang meminta ringkasan laporan
     * @return peta jumlah peminjaman per status
     */
    public Map<BookingStatus, Integer> getBookingSummary(User requester) {
        if (requester == null) {
            throw new IllegalArgumentException("Data pengguna tidak boleh kosong.");
        }
        if (bookingRepository.isUseRemoteApi()) {
            return bookingRepository.fetchSummary(requester.getRole());
        }
        if (!Admin.ROLE.equalsIgnoreCase(requester.getRole())) {
            throw new SecurityException("Akses ditolak: ringkasan laporan hanya dapat diakses oleh ADMIN.");
        }
        return countByStatus();
    }

    /**
     * Menghitung jumlah peminjaman per status langsung dari seluruh data di repository.
     *
     * @return peta jumlah peminjaman untuk seluruh status
     */
    public Map<BookingStatus, Integer> countByStatus() {
        Map<BookingStatus, Integer> counts = new EnumMap<>(BookingStatus.class);
        for (BookingStatus status : BookingStatus.values()) {
            counts.put(status, 0);
        }
        for (Booking booking : bookingRepository.findAll()) {
            BookingStatus status = booking.getStatus();
            if (status != null) {
                counts.put(status, counts.get(status) + 1);
            }
        }
        return counts;
    }

    /**
     * Menyusun teks laporan peminjaman lengkap berisi ringkasan per status dan
     * daftar detail peminjaman terurut terbaru dulu.
     *
     * @return teks laporan siap cetak/simpan
     */
    public String buildReportText() {
        Map<BookingStatus, Integer> summary = getBookingSummary();
        List<Booking> allBookings = new ArrayList<>(bookingRepository.findAll());
        allBookings.sort(NEWEST_FIRST);

        int total = 0;
        for (int count : summary.values()) {
            total += count;
        }

        String sourceLabel = bookingRepository.isUseRemoteApi()
                ? "Remote PHP REST API (" + bookingRepository.getApiClient().getBaseUrl() + ")"
                : "Lokal (In-Memory Demo)";

        StringBuilder sb = new StringBuilder();
        sb.append("================================================================================\n");
        sb.append("              LAPORAN PEMINJAMAN FASILITAS KAMPUS - CAMPUSBOOK                  \n");
        sb.append("================================================================================\n");
        sb.append("Waktu Cetak : ").append(LocalDateTime.now().format(DISPLAY_TIME_FORMAT)).append('\n');
        sb.append("Sumber Data : ").append(sourceLabel).append('\n');
        sb.append("--------------------------------------------------------------------------------\n");
        sb.append("RINGKASAN STATUS PEMINJAMAN\n");
        sb.append("--------------------------------------------------------------------------------\n");

        for (BookingStatus status : BookingStatus.values()) {
            int count = summary.getOrDefault(status, 0);
            double percentage = (total > 0) ? (count * 100.0 / total) : 0.0;
            sb.append(String.format("  %-12s : %3d (%5.1f%%)%n", status.name(), count, percentage));
        }
        sb.append("  -----------------------------\n");
        sb.append(String.format("  %-12s : %3d%n", "TOTAL", total));

        sb.append("--------------------------------------------------------------------------------\n");
        sb.append("DETAIL PEMINJAMAN (URUT TERBARU)\n");
        sb.append("--------------------------------------------------------------------------------\n");

        if (allBookings.isEmpty()) {
            sb.append("  (Belum ada data peminjaman yang tercatat.)\n");
        } else {
            int index = 1;
            for (Booking booking : allBookings) {
                Facility facility = booking.getFacility();
                String facilityInfo = (facility != null)
                        ? String.format("%s (%s, kap. %d)",
                                facility.getName(), facility.getType(), facility.getCapacity())
                        : "Fasilitas tidak tersedia";
                String startText = (booking.getStartTime() != null)
                        ? booking.getStartTime().format(DISPLAY_TIME_FORMAT)
                        : "-";
                String endText = (booking.getEndTime() != null)
                        ? booking.getEndTime().format(DISPLAY_TIME_FORMAT)
                        : "-";

                sb.append(String.format(
                        "%2d. [Booking #%d] Mahasiswa ID: %d | Status: %s%n",
                        index++, booking.getId(), booking.getStudentId(), booking.getStatus()
                ));
                sb.append(String.format("    Fasilitas : %s%n", facilityInfo));
                sb.append(String.format("    Jadwal    : %s s/d %s%n", startText, endText));
                if (booking.getRejectionReason() != null && !booking.getRejectionReason().isBlank()) {
                    sb.append(String.format("    Alasan    : %s%n", booking.getRejectionReason()));
                }
            }
        }
        sb.append("================================================================================\n");
        return sb.toString();
    }

    /**
     * Menghasilkan laporan peminjaman, mencetaknya ke konsol, dan menyimpannya ke
     * direktori {@code build/reports/} (atau direktori yang dikonfigurasi).
     * Signature sesuai Final Class Diagram: {@code + generateReport() : void}
     */
    public void generateReport() {
        String reportText = buildReportText();
        System.out.println(reportText);

        String fileName = "laporan-peminjaman-" + LocalDateTime.now().format(FILE_TIMESTAMP_FORMAT) + ".txt";
        Path outputFile = reportOutputDir.resolve(fileName);
        try {
            Files.createDirectories(reportOutputDir);
            Files.writeString(outputFile, reportText, StandardCharsets.UTF_8);
            this.lastGeneratedReportPath = outputFile;
            System.out.println("Laporan berhasil disimpan ke: " + outputFile.toAbsolutePath());
        } catch (IOException e) {
            throw new RuntimeException(
                    "Gagal menyimpan file laporan ke " + outputFile.toAbsolutePath() + ": " + e.getMessage(), e
            );
        }
    }

    public BookingRepository getBookingRepository() {
        return bookingRepository;
    }

    public Path getReportOutputDir() {
        return reportOutputDir;
    }

    public void setReportOutputDir(Path reportOutputDir) {
        if (reportOutputDir == null) {
            throw new IllegalArgumentException("Direktori keluaran laporan tidak boleh kosong.");
        }
        this.reportOutputDir = reportOutputDir;
    }

    public Path getLastGeneratedReportPath() {
        return lastGeneratedReportPath;
    }

    public String getRemoteSummaryRole() {
        return remoteSummaryRole;
    }

    public void setRemoteSummaryRole(String remoteSummaryRole) {
        this.remoteSummaryRole = remoteSummaryRole;
    }
}
