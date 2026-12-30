package com.campusbook.booking;

import com.campusbook.model.Admin;
import com.campusbook.model.ApprovalPolicy;
import com.campusbook.model.Booking;
import com.campusbook.model.BookingStatus;
import com.campusbook.model.Facility;
import com.campusbook.model.Lecturer;
import com.campusbook.model.Student;
import com.campusbook.service.AuthService;
import com.campusbook.service.BookingRepository;
import com.campusbook.service.BookingService;

import java.time.LocalDateTime;

/**
 * Pengujian otomatis untuk Modul Peminjaman dan Persetujuan CampusBook
 * ({@link ApprovalPolicy}, {@link Admin#canApprove(Booking)}, dan {@link BookingService}).
 * Gaya pengujian selaras dengan AuthAccessTest dan ReportIntegrationTest
 * (tanpa library eksternal / JUnit, menggunakan BookingRepository mode lokal).
 */
public class BookingServiceTest {
    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        System.out.println("=== CampusBook: Pengujian Modul Peminjaman & Persetujuan ===\n");

        testApprovalPolicyAndAdminCanApprove();
        testGetPendingBookings();
        testCreateBookingSuccessAndInvalidInputs();
        testScheduleValidationConflictAndAdjacent();
        testApproveBookingRules();
        testRejectBookingRules();
        testCancelBookingRules();
        testLecturerBookingIntegration();
        testRollbackWhenRepositoryUpdateFails();

        System.out.printf("%nRingkasan: %d LULUS, %d GAGAL%n", passed, failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void testApprovalPolicyAndAdminCanApprove() {
        assertTrue("ApprovalPolicy harus berupa interface", ApprovalPolicy.class.isInterface());

        Admin admin = createDemoAdmin();
        assertTrue("Admin harus mengimplementasikan ApprovalPolicy", admin instanceof ApprovalPolicy);
        ApprovalPolicy policy = admin;

        Facility lab = createActiveLab();
        LocalDateTime start = LocalDateTime.of(2026, 6, 1, 8, 0);
        LocalDateTime end = LocalDateTime.of(2026, 6, 1, 10, 0);

        Booking pendingValid = new Booking(1, 1, lab, start, end, BookingStatus.PENDING, "");
        Booking approvedBooking = new Booking(2, 1, lab, start, end, BookingStatus.APPROVED, "");
        Booking rejectedBooking = new Booking(3, 1, lab, start, end, BookingStatus.REJECTED, "Ditolak");
        Booking cancelledBooking = new Booking(4, 1, lab, start, end, BookingStatus.CANCELLED, "");
        Booking equalTime = new Booking(5, 1, lab, start, start, BookingStatus.PENDING, "");
        Booking reversedTime = new Booking(6, 1, lab, end, start, BookingStatus.PENDING, "");
        Booking nullStart = new Booking(7, 1, lab, null, end, BookingStatus.PENDING, "");
        Booking nullEnd = new Booking(8, 1, lab, start, null, BookingStatus.PENDING, "");

        assertFalse("canApprove(null) harus mengembalikan false", policy.canApprove(null));
        assertTrue("canApprove() true untuk booking PENDING dengan jadwal valid", policy.canApprove(pendingValid));
        assertFalse("canApprove() false untuk booking berstatus APPROVED", policy.canApprove(approvedBooking));
        assertFalse("canApprove() false untuk booking berstatus REJECTED", policy.canApprove(rejectedBooking));
        assertFalse("canApprove() false untuk booking berstatus CANCELLED", policy.canApprove(cancelledBooking));
        assertFalse("canApprove() false jika start == end", policy.canApprove(equalTime));
        assertFalse("canApprove() false jika start > end", policy.canApprove(reversedTime));
        assertFalse("canApprove() false jika start null", policy.canApprove(nullStart));
        assertFalse("canApprove() false jika end null", policy.canApprove(nullEnd));
    }

    private static void testGetPendingBookings() {
        BookingRepository emptyRepo = new BookingRepository(false);
        BookingService emptyService = new BookingService(emptyRepo);

        assertTrue(
                "getPendingBookings() mengembalikan daftar kosong jika tidak ada booking",
                emptyService.getPendingBookings().isEmpty()
        );

        BookingRepository repo = new BookingRepository(false);
        BookingService service = new BookingService(repo);
        Facility lab = createActiveLab();

        LocalDateTime start = LocalDateTime.of(2026, 6, 25, 8, 0);
        LocalDateTime end = LocalDateTime.of(2026, 6, 25, 10, 0);

        repo.save(new Booking(0, 1, lab, start, end, BookingStatus.PENDING, ""));
        repo.save(new Booking(0, 2, lab, start.plusDays(1), end.plusDays(1),
                BookingStatus.PENDING, ""));
        repo.save(new Booking(0, 3, lab, start.plusDays(2), end.plusDays(2),
                BookingStatus.APPROVED, ""));
        repo.save(new Booking(0, 4, lab, start.plusDays(3), end.plusDays(3),
                BookingStatus.REJECTED, "Ditolak"));

        java.util.List<Booking> pendingBookings = service.getPendingBookings();

        assertEquals(
                "getPendingBookings() hanya mengembalikan dua booking PENDING",
                2,
                pendingBookings.size()
        );

        assertTrue(
                "getPendingBookings() tidak menyertakan status selain PENDING",
                pendingBookings.stream().allMatch(
                        booking -> booking.getStatus() == BookingStatus.PENDING
                )
        );
    }
    private static void testCreateBookingSuccessAndInvalidInputs() {
        boolean threwOnNullRepo = false;
        try {
            new BookingService(null);
        } catch (IllegalArgumentException e) {
            threwOnNullRepo = true;
        }
        assertTrue("BookingService(null) melempar IllegalArgumentException", threwOnNullRepo);

        BookingRepository repo = new BookingRepository(false);
        BookingService service = new BookingService(repo);
        Student student = createStudent(1, "Zahid Abdullah", "230101001");
        Facility lab = createActiveLab();
        Facility inactiveStudio = new Facility(5, "Studio Multimedia", "Studio", 20, false, "Perawatan");
        LocalDateTime start = LocalDateTime.of(2026, 6, 5, 9, 0);
        LocalDateTime end = LocalDateTime.of(2026, 6, 5, 11, 0);

        Student loggedOutStudent = createStudent(
                10, "Mahasiswa Belum Login", "230101010"
        );
        loggedOutStudent.logout();

        assertThrowsIllegalState(
                "createBooking() menolak mahasiswa yang belum login",
                () -> service.createBooking(loggedOutStudent, lab, start, end)
        );


        Booking created = service.createBooking(student, lab, start, end);
        assertTrue("createBooking() valid mengembalikan objek Booking", created != null);
        assertTrue("createBooking() menetapkan ID > 0 lewat repository", created.getId() > 0);
        assertEquals("Status awal booking harus PENDING", BookingStatus.PENDING, created.getStatus());
        assertEquals("studentId booking harus sesuai mahasiswa peminjam", 1, created.getStudentId());
        assertEquals("Fasilitas booking harus tersimpan dengan benar", 1, created.getFacility().getId());
        assertTrue("Booking baru tersimpan di BookingRepository", repo.findById(created.getId()) != null);

        // Input tidak valid
        assertThrowsIllegalArg("createBooking() menolak student null",
                () -> service.createBooking(null, lab, start, end));
        assertThrowsIllegalArg("createBooking() menolak student ID <= 0",
                () -> service.createBooking(createStudent(0, "Invalid", "000"), lab, start, end));
        assertThrowsIllegalArg("createBooking() menolak facility null",
                () -> service.createBooking(student, null, start, end));
        assertThrowsIllegalArg("createBooking() menolak facility ID <= 0",
                () -> service.createBooking(student, new Facility(0, "Ruang 0", "Kelas", 10, true, ""), start, end));
        assertThrowsIllegalArg("createBooking() menolak start null",
                () -> service.createBooking(student, lab, null, end));
        assertThrowsIllegalArg("createBooking() menolak end null",
                () -> service.createBooking(student, lab, start, null));
        assertThrowsIllegalArg("createBooking() menolak start == end",
                () -> service.createBooking(student, lab, start, start));
        assertThrowsIllegalArg("createBooking() menolak start > end",
                () -> service.createBooking(student, lab, end, start));
        assertThrowsIllegalState("createBooking() menolak fasilitas nonaktif",
                () -> service.createBooking(student, inactiveStudio, start, end));
    }

    private static void testScheduleValidationConflictAndAdjacent() {
        BookingRepository repo = new BookingRepository(false);
        BookingService service = new BookingService(repo);

        Student student = createStudent(1, "Zahid Abdullah", "230101001");
        Facility lab = createActiveLab();
        Facility diskusi = new Facility(2, "Ruang Diskusi A", "Ruang Diskusi", 12, true, "Proyektor");
        Facility inactiveStudio = new Facility(5, "Studio Multimedia", "Studio", 20, false, "Perawatan");

        // Seed 1 booking APPROVED di Lab RPL: 2026-06-10 08:00 - 10:00
        LocalDateTime baseStart = LocalDateTime.of(2026, 6, 10, 8, 0);
        LocalDateTime baseEnd = LocalDateTime.of(2026, 6, 10, 10, 0);
        repo.save(new Booking(0, 1, lab, baseStart, baseEnd, BookingStatus.APPROVED, ""));

        // Kasus bentrok pada fasilitas yang sama
        assertFalse("validateSchedule() menolak jadwal persis sama (08:00-10:00)",
                service.validateSchedule(lab, baseStart, baseEnd));
        assertFalse("validateSchedule() menolak jadwal di dalam rentang (08:30-09:30)",
                service.validateSchedule(lab,
                        LocalDateTime.of(2026, 6, 10, 8, 30),
                        LocalDateTime.of(2026, 6, 10, 9, 30)));
        assertFalse("validateSchedule() menolak irisan awal (07:00-09:00)",
                service.validateSchedule(lab,
                        LocalDateTime.of(2026, 6, 10, 7, 0),
                        LocalDateTime.of(2026, 6, 10, 9, 0)));
        assertFalse("validateSchedule() menolak irisan akhir (09:00-11:00)",
                service.validateSchedule(lab,
                        LocalDateTime.of(2026, 6, 10, 9, 0),
                        LocalDateTime.of(2026, 6, 10, 11, 0)));
        assertFalse("validateSchedule() menolak jadwal melingkupi (07:00-11:00)",
                service.validateSchedule(lab,
                        LocalDateTime.of(2026, 6, 10, 7, 0),
                        LocalDateTime.of(2026, 6, 10, 11, 0)));

        assertThrowsIllegalState("createBooking() menolak jadwal bentrok dengan APPROVED",
                () -> service.createBooking(student, lab,
                        LocalDateTime.of(2026, 6, 10, 9, 0),
                        LocalDateTime.of(2026, 6, 10, 11, 0)));

        // Kasus menempel tepat TIDAK dianggap bentrok
        LocalDateTime afterStart = LocalDateTime.of(2026, 6, 10, 10, 0);
        LocalDateTime afterEnd = LocalDateTime.of(2026, 6, 10, 12, 0);
        assertTrue("validateSchedule() mengizinkan jadwal menempel tepat sesudah (10:00-12:00)",
                service.validateSchedule(lab, afterStart, afterEnd));
        Booking afterBooking = service.createBooking(student, lab, afterStart, afterEnd);
        assertEquals("createBooking() menempel tepat sesudah berhasil dengan status PENDING",
                BookingStatus.PENDING, afterBooking.getStatus());

        LocalDateTime beforeStart = LocalDateTime.of(2026, 6, 10, 6, 0);
        LocalDateTime beforeEnd = LocalDateTime.of(2026, 6, 10, 8, 0);
        assertTrue("validateSchedule() mengizinkan jadwal menempel tepat sebelum (06:00-08:00)",
                service.validateSchedule(lab, beforeStart, beforeEnd));
        Booking beforeBooking = service.createBooking(student, lab, beforeStart, beforeEnd);
        assertEquals("createBooking() menempel tepat sebelum berhasil dengan status PENDING",
                BookingStatus.PENDING, beforeBooking.getStatus());

        // Fasilitas berbeda pada jam sama tidak bentrok
        assertTrue("validateSchedule() mengizinkan jam sama pada fasilitas berbeda",
                service.validateSchedule(diskusi, baseStart, baseEnd));

        // Booking non-APPROVED (PENDING, REJECTED, CANCELLED) tidak menyebabkan bentrok
        LocalDateTime slotStart = LocalDateTime.of(2026, 6, 11, 13, 0);
        LocalDateTime slotEnd = LocalDateTime.of(2026, 6, 11, 15, 0);
        repo.save(new Booking(0, 1, lab, slotStart, slotEnd, BookingStatus.PENDING, ""));
        repo.save(new Booking(0, 3, lab, slotStart, slotEnd, BookingStatus.REJECTED, "Ditolak"));
        repo.save(new Booking(0, 4, lab, slotStart, slotEnd, BookingStatus.CANCELLED, ""));
        assertTrue("validateSchedule() mengabaikan booking PENDING/REJECTED/CANCELLED",
                service.validateSchedule(lab, slotStart, slotEnd));

        // Fasilitas nonaktif & null
        assertFalse("validateSchedule() false untuk fasilitas nonaktif",
                service.validateSchedule(inactiveStudio, slotStart, slotEnd));
        assertFalse("validateSchedule() false untuk facility null",
                service.validateSchedule(null, slotStart, slotEnd));
    }

    private static void testApproveBookingRules() {
        BookingRepository repo = new BookingRepository(false);
        BookingService service = new BookingService(repo);

        Admin admin = createDemoAdmin();
        Student student1 = createStudent(1, "Zahid Abdullah", "230101001");
        Student student2 = createStudent(3, "Axcell", "103102400075");
        Facility lab = createActiveLab();

        LocalDateTime start = LocalDateTime.of(2026, 6, 12, 9, 0);
        LocalDateTime end = LocalDateTime.of(2026, 6, 12, 11, 0);

        // Dua pengajuan PENDING dengan jadwal bertabrakan
        Booking first = service.createBooking(student1, lab, start, end);
        Booking second = service.createBooking(student2, lab, start.plusMinutes(30), end.plusMinutes(30));

    // Admin yang belum login tidak boleh menyetujui booking.
    admin.logout();

    assertFalse(
                "approveBooking() menolak admin yang belum login",
                service.approveBooking(admin, first.getId())
    );

    assertEquals(
                "Status booking tetap PENDING jika admin belum login",
                BookingStatus.PENDING,
                repo.findById(first.getId()).getStatus()
    );

    // Aktifkan kembali sesi agar pengujian berikutnya tetap valid.
    assertTrue(
            "Admin dapat login kembali setelah logout",
            admin.login()
    );

        assertTrue("approveBooking() berhasil untuk booking PENDING bebas bentrok",
                service.approveBooking(admin, first.getId()));
        assertEquals("Status booking setelah approve harus APPROVED",
                BookingStatus.APPROVED, repo.findById(first.getId()).getStatus());

        assertFalse("approveBooking() tidak bisa menyetujui booking yang sama dua kali",
                service.approveBooking(admin, first.getId()));

        assertFalse("approveBooking() menolak booking PENDING yang kini bentrok dengan APPROVED",
                service.approveBooking(admin, second.getId()));
        assertEquals("Booking kedua yang bentrok tetap berstatus PENDING",
                BookingStatus.PENDING, repo.findById(second.getId()).getStatus());

        // Booking REJECTED dan CANCELLED tidak dapat disetujui
        Booking rejected = new Booking(0, 1, lab,
                LocalDateTime.of(2026, 6, 13, 8, 0), LocalDateTime.of(2026, 6, 13, 10, 0),
                BookingStatus.REJECTED, "Sudah ditolak");
        repo.save(rejected);
        assertFalse("approveBooking() menolak booking REJECTED", service.approveBooking(admin, rejected.getId()));

        Booking cancelled = new Booking(0, 1, lab,
                LocalDateTime.of(2026, 6, 13, 10, 0), LocalDateTime.of(2026, 6, 13, 12, 0),
                BookingStatus.CANCELLED, "");
        repo.save(cancelled);
        assertFalse("approveBooking() menolak booking CANCELLED", service.approveBooking(admin, cancelled.getId()));

        // Guard null & ID tidak ditemukan
        assertFalse("approveBooking() menolak admin null", service.approveBooking(null, second.getId()));
        assertFalse("approveBooking() menolak ID tidak ditemukan", service.approveBooking(admin, 999));
        assertFalse("approveBooking() menolak ID <= 0", service.approveBooking(admin, 0));
    }

    private static void testRejectBookingRules() {
        BookingRepository repo = new BookingRepository(false);
        BookingService service = new BookingService(repo);

        Admin admin = createDemoAdmin();
        Student student = createStudent(1, "Zahid Abdullah", "230101001");
        Facility lab = createActiveLab();

        Booking pending = service.createBooking(student, lab,
                LocalDateTime.of(2026, 6, 14, 8, 0),
                LocalDateTime.of(2026, 6, 14, 10, 0));

        // Admin yang belum login tidak boleh menolak booking.
        admin.logout();

        assertFalse(
                "rejectBooking() menolak admin yang belum login",
                service.rejectBooking(admin, pending.getId(), "Alasan penolakan")
        );

        assertEquals(
                "Status booking tetap PENDING jika admin belum login",
                BookingStatus.PENDING,
                repo.findById(pending.getId()).getStatus()
        );

        // Aktifkan kembali sesi agar pengujian berikutnya tetap valid.
        assertTrue(
                "Admin dapat login kembali setelah logout",
                admin.login()
        );

        assertFalse("rejectBooking() menolak alasan null", service.rejectBooking(admin, pending.getId(), null));
        assertFalse("rejectBooking() menolak alasan kosong", service.rejectBooking(admin, pending.getId(), ""));
        assertFalse("rejectBooking() menolak alasan spasi saja", service.rejectBooking(admin, pending.getId(), "   "));
        assertEquals("Status tetap PENDING saat alasan ditolak",
                BookingStatus.PENDING, repo.findById(pending.getId()).getStatus());

        assertTrue("rejectBooking() berhasil dengan alasan valid",
                service.rejectBooking(admin, pending.getId(), "  Ruang dipakai ujian praktikum  "));
        Booking updated = repo.findById(pending.getId());
        assertEquals("Status setelah reject harus REJECTED", BookingStatus.REJECTED, updated.getStatus());
        assertEquals("Alasan penolakan tersimpan dan di-trim",
                "Ruang dipakai ujian praktikum", updated.getRejectionReason());

        assertFalse("rejectBooking() menolak booking yang sudah REJECTED",
                service.rejectBooking(admin, pending.getId(), "Alasan kedua"));

        Booking approved = service.createBooking(student, lab,
                LocalDateTime.of(2026, 6, 14, 13, 0),
                LocalDateTime.of(2026, 6, 14, 15, 0));
        service.approveBooking(admin, approved.getId());
        assertFalse("rejectBooking() menolak booking yang sudah APPROVED",
                service.rejectBooking(admin, approved.getId(), "Terlambat menolak"));

        assertFalse("rejectBooking() menolak admin null", service.rejectBooking(null, approved.getId(), "Alasan"));
        assertFalse("rejectBooking() menolak ID tidak ditemukan", service.rejectBooking(admin, 999, "Alasan"));
    }

    private static void testCancelBookingRules() {
        BookingRepository repo = new BookingRepository(false);
        BookingService service = new BookingService(repo);

        Admin admin = createDemoAdmin();
        Student owner = createStudent(1, "Zahid Abdullah", "230101001");
        Student otherStudent = createStudent(3, "Axcell", "103102400075");
        Facility lab = createActiveLab();

        Booking pending = service.createBooking(owner, lab,
                LocalDateTime.of(2026, 6, 15, 8, 0),
                LocalDateTime.of(2026, 6, 15, 10, 0));
        Booking approved = service.createBooking(owner, lab,
                LocalDateTime.of(2026, 6, 15, 10, 0),
                LocalDateTime.of(2026, 6, 15, 12, 0));
        service.approveBooking(admin, approved.getId());

        Booking rejected = service.createBooking(owner, lab,
                LocalDateTime.of(2026, 6, 15, 13, 0),
                LocalDateTime.of(2026, 6, 15, 15, 0));
        service.rejectBooking(admin, rejected.getId(), "Bentrok agenda jurusan");
        // Mahasiswa yang belum login tidak boleh membatalkan booking.
        owner.logout();

        assertFalse(
                "cancelBooking() menolak mahasiswa yang belum login",
                service.cancelBooking(owner, pending.getId())
        );

        assertEquals(
                "Status booking tetap PENDING jika mahasiswa belum login",
                BookingStatus.PENDING,
                repo.findById(pending.getId()).getStatus()
        );

        assertTrue(
                "Mahasiswa dapat login kembali setelah logout",
                owner.login()
        );
        // Mahasiswa lain tidak boleh membatalkan booking milik owner
        assertFalse("cancelBooking() menolak pembatalan PENDING oleh mahasiswa bukan pemilik",
                service.cancelBooking(otherStudent, pending.getId()));
        assertEquals("Status PENDING tidak berubah setelah ditolak cancel oleh non-pemilik",
                BookingStatus.PENDING, repo.findById(pending.getId()).getStatus());

        assertFalse("cancelBooking() menolak pembatalan APPROVED oleh mahasiswa bukan pemilik",
                service.cancelBooking(otherStudent, approved.getId()));
        assertEquals("Status APPROVED tidak berubah setelah ditolak cancel oleh non-pemilik",
                BookingStatus.APPROVED, repo.findById(approved.getId()).getStatus());

        // Pemilik boleh membatalkan PENDING dan APPROVED
        assertTrue("cancelBooking() mengizinkan pemilik membatalkan booking PENDING",
                service.cancelBooking(owner, pending.getId()));
        assertEquals("Status booking PENDING setelah dibatalkan harus CANCELLED",
                BookingStatus.CANCELLED, repo.findById(pending.getId()).getStatus());

        assertFalse("cancelBooking() menolak pembatalan booking yang sudah CANCELLED",
                service.cancelBooking(owner, pending.getId()));

        assertTrue("cancelBooking() mengizinkan pemilik membatalkan booking APPROVED",
                service.cancelBooking(owner, approved.getId()));
        assertEquals("Status booking APPROVED setelah dibatalkan harus CANCELLED",
                BookingStatus.CANCELLED, repo.findById(approved.getId()).getStatus());

        assertTrue("Slot jadwal yang sebelumnya APPROVED kembali tersedia setelah dibatalkan",
                service.validateSchedule(lab,
                        LocalDateTime.of(2026, 6, 15, 10, 0),
                        LocalDateTime.of(2026, 6, 15, 12, 0)));

        // Tidak boleh membatalkan REJECTED
        assertFalse("cancelBooking() menolak pembatalan booking berstatus REJECTED",
                service.cancelBooking(owner, rejected.getId()));
        assertEquals("Status REJECTED tidak berubah",
                BookingStatus.REJECTED, repo.findById(rejected.getId()).getStatus());

        // Guard null & ID tidak valid
        assertFalse("cancelBooking() menolak student null", service.cancelBooking(null, pending.getId()));
        assertFalse("cancelBooking() menolak ID tidak ditemukan", service.cancelBooking(owner, 999));
    }

    private static void testLecturerBookingIntegration() {
        BookingRepository repo = new BookingRepository(false);
        BookingService service = new BookingService(repo);

        Admin admin = createDemoAdmin();
        Lecturer lecturer = new Lecturer(
                5,
                "Dr. Aris Pratama, M.Kom.",
                "dosen@campusbook.ac.id",
                AuthService.hashPassword("dosen123"),
                "198204152008011002"
        );
        Facility lab = createActiveLab();
        LocalDateTime start = LocalDateTime.of(2026, 6, 18, 9, 0);
        LocalDateTime end = LocalDateTime.of(2026, 6, 18, 11, 0);

        // Dosen belum login harus ditolak
        assertThrowsIllegalState("createBooking() menolak dosen yang belum login",
                () -> service.createBooking(lecturer, lab, start, end));

        // Admin bukan peminjam harus ditolak
        assertThrowsIllegalArg("createBooking() menolak peran Admin sebagai peminjam",
                () -> service.createBooking(admin, lab, start, end));

        assertTrue("Dosen dapat login sebelum mengajukan booking", lecturer.login());

        // Pengajuan melalui Lecturer -> BookingService -> BookingRepository
        Booking lecturerBooking = lecturer.createBooking(service, lab, start, end);
        assertTrue("Lecturer.createBooking(service, ...) menghasilkan ID > 0 dari repository",
                lecturerBooking != null && lecturerBooking.getId() > 0);
        assertEquals("Status booking dosen harus PENDING", BookingStatus.PENDING, lecturerBooking.getStatus());
        assertEquals("ID peminjam pada booking dosen harus sesuai ID dosen", 5, lecturerBooking.getStudentId());
        assertTrue("Booking dosen tersimpan di BookingRepository", repo.findById(lecturerBooking.getId()) != null);
        assertEquals("viewHistory(repo) mengembalikan 1 booking dosen", 1, lecturer.viewHistory(repo).size());

        // Admin dapat menyetujui booking dosen dan dosen dapat membatalkan miliknya
        assertTrue("Admin dapat menyetujui booking milik dosen", service.approveBooking(admin, lecturerBooking.getId()));
        assertEquals("Status booking dosen setelah disetujui harus APPROVED",
                BookingStatus.APPROVED, repo.findById(lecturerBooking.getId()).getStatus());

        assertTrue("Dosen dapat membatalkan booking miliknya melalui BookingService",
                lecturer.cancelBooking(service, lecturerBooking.getId()));
        assertEquals("Status booking dosen setelah dibatalkan harus CANCELLED",
                BookingStatus.CANCELLED, repo.findById(lecturerBooking.getId()).getStatus());
    }

    private static class FailingUpdateBookingRepository
        extends BookingRepository {

    public FailingUpdateBookingRepository() {
        super(false);
    }

    @Override
    public boolean update(Booking booking) {
        return false;
    }
        }

    // --- Test Fixtures & Assertion Helpers ---
    private static void testRollbackWhenRepositoryUpdateFails() {
    System.out.println("\n=== Pengujian Rollback BookingService ===");

    Admin admin = createDemoAdmin();
    Student student = createStudent(1, "Zahid Abdullah", "230101001");
    Facility lab = createActiveLab();

    LocalDateTime start = LocalDateTime.of(2026, 6, 20, 8, 0);
    LocalDateTime end = LocalDateTime.of(2026, 6, 20, 10, 0);

    // APPROVAL ROLLBACK

    FailingUpdateBookingRepository approvalRepo =
            new FailingUpdateBookingRepository();

    BookingService approvalService =
            new BookingService(approvalRepo);

    Booking approvalBooking =
            approvalService.createBooking(student, lab, start, end);

    approvalBooking.setRejectionReason("Catatan sebelumnya");

    assertFalse(
            "Approval harus gagal jika repository.update() gagal",
            approvalService.approveBooking(admin, approvalBooking.getId())
    );

    assertEquals(
            "Status approval harus rollback menjadi PENDING",
            BookingStatus.PENDING,
            approvalRepo.findById(approvalBooking.getId()).getStatus()
    );

    assertEquals(
            "Alasan sebelumnya harus dipulihkan setelah approval gagal",
            "Catatan sebelumnya",
            approvalRepo.findById(approvalBooking.getId()).getRejectionReason()
    );

    // REJECTION ROLLBACK

    FailingUpdateBookingRepository rejectionRepo =
            new FailingUpdateBookingRepository();

    BookingService rejectionService =
            new BookingService(rejectionRepo);

    Booking rejectionBooking =
            rejectionService.createBooking(student, lab, start.plusDays(1), end.plusDays(1));

    rejectionBooking.setRejectionReason("Alasan lama");

    assertFalse(
            "Rejection harus gagal jika repository.update() gagal",
            rejectionService.rejectBooking(
                    admin,
                    rejectionBooking.getId(),
                    "Alasan penolakan baru"
            )
    );

    assertEquals(
            "Status rejection harus rollback menjadi PENDING",
            BookingStatus.PENDING,
            rejectionRepo.findById(rejectionBooking.getId()).getStatus()
    );

    assertEquals(
            "Alasan lama harus dipulihkan setelah rejection gagal",
            "Alasan lama",
            rejectionRepo.findById(rejectionBooking.getId()).getRejectionReason()
    );

    // CANCELLATION ROLLBACK

    FailingUpdateBookingRepository cancellationRepo =
            new FailingUpdateBookingRepository();

    BookingService cancellationService =
            new BookingService(cancellationRepo);

    Booking cancellationBooking =
            cancellationService.createBooking(student, lab, start.plusDays(2), end.plusDays(2));

    assertFalse(
            "Cancellation harus gagal jika repository.update() gagal",
            cancellationService.cancelBooking(
                    student,
                    cancellationBooking.getId()
            )
    );

    assertEquals(
            "Status cancellation harus rollback menjadi PENDING",
            BookingStatus.PENDING,
            cancellationRepo.findById(cancellationBooking.getId()).getStatus()
    );
        }

    private static Admin createDemoAdmin() {
    Admin admin = new Admin(
            2,
            "Admin Kampus",
            "admin@campusbook.ac.id",
            AuthService.hashPassword("admin123"),
            "198501012010011001"
    );

    if (!admin.login()) {
        throw new IllegalStateException(
                "Gagal mengaktifkan sesi admin untuk pengujian."
        );
    }

    return admin;
}

    private static Student createStudent(int id, String name, String nim) {
        Student student = new Student(
            id,
            name,
            "student" + id + "@campusbook.ac.id",
            AuthService.hashPassword("student123"),
            nim
    );

        if (!student.login()) {
                        throw new IllegalStateException(
                                "Gagal mengaktifkan sesi mahasiswa untuk pengujian."
                        );
                }

                return student;
        }

    private static Facility createActiveLab() {
        return new Facility(1, "Lab RPL", "Laboratorium", 40, true, "Lab Rekayasa Perangkat Lunak");
    }

    private static void assertThrowsIllegalArg(String label, Runnable action) {
        boolean thrown = false;
        try {
            action.run();
        } catch (IllegalArgumentException e) {
            thrown = e.getMessage() != null && !e.getMessage().isBlank();
        }
        assertTrue(label, thrown);
    }

    private static void assertThrowsIllegalState(String label, Runnable action) {
        boolean thrown = false;
        try {
            action.run();
        } catch (IllegalStateException e) {
            thrown = e.getMessage() != null && !e.getMessage().isBlank();
        }
        assertTrue(label, thrown);
    }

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
