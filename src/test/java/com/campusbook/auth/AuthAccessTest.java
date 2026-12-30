package com.campusbook.auth;

import com.campusbook.model.Admin;
import com.campusbook.model.Booking;
import com.campusbook.model.BookingStatus;
import com.campusbook.model.Facility;
import com.campusbook.model.Lecturer;
import com.campusbook.model.Student;
import com.campusbook.model.User;
import com.campusbook.service.AuthService;
import com.campusbook.ui.LoginController;

import java.lang.reflect.Modifier;
import java.time.LocalDateTime;

/**
 * Pengujian otomatis untuk Modul Autentikasi, OOP, dan Hak Akses (RBAC) CampusBook.
 * Dapat dijalankan langsung tanpa library eksternal (JUnit tidak wajib).
 */
public class AuthAccessTest {
    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        System.out.println("=== CampusBook: Pengujian Modul Autentikasi & Hak Akses ===\n");

        testOopAbstractionAndPolymorphism();
        testCredentialValidation();
        testStudentLoginAndAccessControl();
        testLecturerLoginAndAccessControl();
        testAdminLoginAndAccessControl();
        testFailedLoginScenarios();
        testLogoutRevokesAccess();
        testLoginControllerFlow();

        System.out.printf("%nRingkasan: %d LULUS, %d GAGAL%n", passed, failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void testOopAbstractionAndPolymorphism() {
        assertTrue("User harus berupa abstract class", Modifier.isAbstract(User.class.getModifiers()));

        User student = new Student(10, "Budi", "budi@campus.ac.id", AuthService.hashPassword("secret12"), "230101010");
        User admin = new Admin(11, "Siti", "siti@campus.ac.id", AuthService.hashPassword("secret12"), "198801012015012001");

        assertEquals("Polymorphism getRole() untuk Student", "STUDENT", student.getRole());
        assertEquals("Polymorphism getRole() untuk Admin", "ADMIN", admin.getRole());
    }

    private static void testCredentialValidation() {
        AuthService auth = new AuthService();

        assertFalse("Email kosong harus ditolak", auth.validateCredentials("", "student123"));
        assertFalse("Email tanpa @ harus ditolak", auth.validateCredentials("zahidcampus.ac.id", "student123"));
        assertFalse("Password < 6 karakter harus ditolak", auth.validateCredentials("zahid@campusbook.ac.id", "12345"));
        assertTrue("Email & password valid harus diterima", auth.validateCredentials("zahid@campusbook.ac.id", "student123"));
    }

    private static void testStudentLoginAndAccessControl() {
        AuthService auth = new AuthService();
        User user = auth.login("zahid@campusbook.ac.id", "student123");

        assertTrue("Login mahasiswa harus berhasil", user != null && user.isLoggedIn());
        assertTrue("Hasil login mahasiswa harus instance Student", user instanceof Student);
        assertTrue("Mahasiswa diizinkan membuat peminjaman", auth.canCreateBooking(user));
        assertFalse("Mahasiswa TIDAK diizinkan akses panel admin", auth.canAccessAdminPanel(user));
        assertFalse("Mahasiswa TIDAK diizinkan kelola fasilitas", auth.canManageFacilities(user));
        assertFalse("Mahasiswa TIDAK diizinkan approve/reject booking", auth.canApproveOrRejectBooking(user));

        Student student = (Student) user;
        Facility lab = new Facility(1, "Lab RPL", "Laboratorium", 40, true, "Lab pemrograman");
        Booking booking = student.createBooking(lab, LocalDateTime.now().plusHours(2), LocalDateTime.now().plusHours(4));
        assertEquals("Status booking baru harus PENDING", BookingStatus.PENDING, booking.getStatus());
        assertEquals("Riwayat booking mahasiswa harus bertambah", 1, student.viewHistory().size());
        assertTrue("Mahasiswa dapat membatalkan booking miliknya", student.cancelBooking(booking.getId()));
        assertEquals("Status booking setelah dibatalkan harus CANCELLED", BookingStatus.CANCELLED, booking.getStatus());
    }

    private static void testAdminLoginAndAccessControl() {
        AuthService auth = new AuthService();
        User user = auth.login("admin@campusbook.ac.id", "admin123");

        assertTrue("Login admin harus berhasil", user != null && user.isLoggedIn());
        assertTrue("Hasil login admin harus instance Admin", user instanceof Admin);
        assertTrue("Admin diizinkan akses panel admin", auth.canAccessAdminPanel(user));
        assertTrue("Admin diizinkan kelola fasilitas", auth.canManageFacilities(user));
        assertTrue("Admin diizinkan approve/reject booking", auth.canApproveOrRejectBooking(user));
        assertFalse("Admin TIDAK diizinkan mengajukan peminjaman sebagai mahasiswa", auth.canCreateBooking(user));

        Admin admin = (Admin) user;
        assertTrue("Admin dapat menyetujui booking", admin.approveBooking(1));
        assertTrue("Admin dapat menolak booking dengan alasan", admin.rejectBooking(2, "Jadwal bentrok"));
        assertFalse("Admin tidak boleh menolak booking tanpa alasan", admin.rejectBooking(2, "  "));
    }

    private static void testFailedLoginScenarios() {
        AuthService auth = new AuthService();

        assertTrue("Password salah harus mengembalikan null",
                auth.login("zahid@campusbook.ac.id", "salahbanget") == null);
        assertTrue("Email tidak terdaftar harus mengembalikan null",
                auth.login("unknown@campusbook.ac.id", "student123") == null);
        assertTrue("Current user tetap null saat login gagal", auth.getCurrentUser() == null);
    }

    private static void testLogoutRevokesAccess() {
        AuthService auth = new AuthService();
        User admin = auth.login("admin@campusbook.ac.id", "admin123");
        assertTrue("Admin aktif sebelum logout", auth.canAccessAdminPanel(admin));

        auth.logout(admin);
        assertFalse("Status loggedIn harus false setelah logout", admin.isLoggedIn());
        assertFalse("Hak akses admin harus dicabut setelah logout", auth.canAccessAdminPanel(admin));
        assertTrue("Current user harus null setelah logout", auth.getCurrentUser() == null);
    }

    private static void testLoginControllerFlow() {
        AuthService auth = new AuthService();
        LoginController controller = new LoginController(auth);

        LoginController.LoginResult emptyResult = controller.handleLogin("", "");
        assertFalse("Controller menolak input kosong", emptyResult.isSuccess());

        LoginController.LoginResult okResult = controller.handleLogin("zahid@campusbook.ac.id", "student123");
        assertTrue("Controller menerima login mahasiswa valid", okResult.isSuccess());
        assertEquals("User dari controller harus STUDENT", "STUDENT", okResult.getUser().getRole());

        controller.handleLogout(okResult.getUser());
        assertFalse("Logout melalui controller menonaktifkan sesi", okResult.getUser().isLoggedIn());
    }

    private static void testLecturerLoginAndAccessControl() {
        AuthService auth = new AuthService();
        User user = auth.login("dosen@campusbook.ac.id", "dosen123");

        assertTrue("Login dosen harus berhasil", user != null && user.isLoggedIn());
        assertTrue("Hasil login dosen harus instance Lecturer", user instanceof Lecturer);
        assertEquals("Polymorphism getRole() untuk Lecturer", "LECTURER", user.getRole());
        assertTrue("Dosen diizinkan membuat peminjaman", auth.canCreateBooking(user));
        assertTrue("Dosen diizinkan meminjam di jam kosong mana saja", auth.canBookAnyFreeSlot(user));
        assertFalse("Dosen TIDAK diizinkan akses panel admin", auth.canAccessAdminPanel(user));

        Lecturer lecturer = (Lecturer) user;
        assertTrue("Mata kuliah pengganti wajib konfirmasi Akademik", lecturer.requiresAcademicConfirmation(true));
        assertFalse("Kegiatan reguler dosen tidak wajib konfirmasi Akademik", lecturer.requiresAcademicConfirmation(false));

        Facility lab = new Facility(122, "APDEV Lab", "Laboratorium", 40, true, "Gedung C SBS Lt. 4");
        Booking booking = lecturer.createBooking(lab, LocalDateTime.now().plusHours(1), LocalDateTime.now().plusHours(3));
        assertEquals("Status booking dosen baru harus PENDING", BookingStatus.PENDING, booking.getStatus());
        assertTrue("Dosen dapat membatalkan booking miliknya", lecturer.cancelBooking(booking.getId()));
    }

    // --- Minimal Assertion Helpers ---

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
