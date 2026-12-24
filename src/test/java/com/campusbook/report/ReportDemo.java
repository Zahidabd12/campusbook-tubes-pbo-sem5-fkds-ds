package com.campusbook.report;

import com.campusbook.model.Booking;
import com.campusbook.model.BookingStatus;
import com.campusbook.model.Facility;
import com.campusbook.model.Student;
import com.campusbook.service.ApiClient;
import com.campusbook.service.AuthService;
import com.campusbook.service.BookingRepository;
import com.campusbook.service.ReportService;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * Demo konsol pengganti UI untuk Modul Riwayat, Laporan, dan Integrasi CampusBook.
 * Menampilkan riwayat peminjaman satu mahasiswa demo, ringkasan per status,
 * dan mencetak sekaligus menyimpan laporan lengkap melalui {@link ReportService#generateReport()}.
 *
 * Penggunaan opsional:
 * - Mode lokal (default): {@code java -cp build/classes com.campusbook.report.ReportDemo}
 * - Mode remote PHP API : {@code java -cp build/classes com.campusbook.report.ReportDemo --remote http://localhost:8000}
 */
public class ReportDemo {
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    public static void main(String[] args) {
        boolean useRemote = false;
        String baseUrl = "http://localhost:8000";

        for (int i = 0; i < args.length; i++) {
            if ("--remote".equalsIgnoreCase(args[i])) {
                useRemote = true;
                if (i + 1 < args.length && !args[i + 1].startsWith("--")) {
                    baseUrl = args[++i];
                }
            }
        }

        BookingRepository repository = useRemote
                ? new BookingRepository(new ApiClient(baseUrl), true)
                : new BookingRepository();
        ReportService reportService = new ReportService(repository);

        Student demoStudent = new Student(
                1,
                "Zahid Abdullah Nur Mukhlihsin",
                "zahid@campusbook.ac.id",
                AuthService.hashPassword("student123"),
                "230101001"
        );

        System.out.println("================================================================================");
        System.out.println("       CAMPUSBOOK - DEMO KONSOL RIWAYAT & LAPORAN PEMINJAMAN FASILITAS          ");
        System.out.println("================================================================================");
        System.out.println("Mode Data : " + (useRemote ? "Remote PHP REST API (" + baseUrl + ")" : "Lokal (In-Memory Demo)"));
        System.out.println("Mahasiswa : " + demoStudent.getName() + " (ID: " + demoStudent.getId()
                + ", NIM: " + demoStudent.getNim() + ")");

        // 1. Riwayat Peminjaman Mahasiswa Demo (urut terbaru dulu)
        System.out.println("\n--- 1. RIWAYAT PEMINJAMAN MAHASISWA DEMO (URUT TERBARU) ---");
        List<Booking> history = reportService.getBookingHistory(demoStudent);
        if (history.isEmpty()) {
            System.out.println("Belum ada riwayat peminjaman untuk mahasiswa ini.");
        } else {
            int number = 1;
            for (Booking booking : history) {
                Facility facility = booking.getFacility();
                String facilityDesc = (facility != null)
                        ? String.format("%s [%s, kap. %d]",
                                facility.getName(), facility.getType(), facility.getCapacity())
                        : "N/A";
                String start = booking.getStartTime() != null ? booking.getStartTime().format(TIME_FORMAT) : "-";
                String end = booking.getEndTime() != null ? booking.getEndTime().format(TIME_FORMAT) : "-";

                System.out.printf("%d. Booking #%d | %-9s | %s s/d %s | %s%n",
                        number++, booking.getId(), booking.getStatus(), start, end, facilityDesc);
                if (booking.getRejectionReason() != null && !booking.getRejectionReason().isBlank()) {
                    System.out.println("   Alasan Penolakan: " + booking.getRejectionReason());
                }
            }
        }

        // 2. Ringkasan Peminjaman per Status
        System.out.println("\n--- 2. RINGKASAN JUMLAH PEMINJAMAN PER STATUS ---");
        Map<BookingStatus, Integer> summary = reportService.getBookingSummary();
        int total = 0;
        for (BookingStatus status : BookingStatus.values()) {
            int count = summary.getOrDefault(status, 0);
            total += count;
            System.out.printf("  %-12s : %d%n", status.name(), count);
        }
        System.out.printf("  %-12s : %d%n", "TOTAL", total);

        // 3. Cetak & Simpan Laporan Lengkap ke build/reports/
        System.out.println("\n--- 3. GENERATE REPORT (KONSOL & FILE build/reports/) ---");
        reportService.generateReport();
    }
}
