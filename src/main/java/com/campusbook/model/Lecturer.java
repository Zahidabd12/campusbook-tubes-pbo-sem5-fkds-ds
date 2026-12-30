package com.campusbook.model;

import com.campusbook.service.BookingRepository;
import com.campusbook.service.BookingService;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Concrete subclass of User representing a university lecturer (Dosen).
 * Lecturers may book any free slot (before, between, or after scheduled courses),
 * and bookings for makeup classes (Mata Kuliah Pengganti) require Academic confirmation.
 */
public class Lecturer extends User {
    public static final String ROLE = "LECTURER";

    private String nip;
    private final List<Booking> bookings;

    public Lecturer(int id, String name, String email, String passwordHash, String nip) {
        super(id, name, email, passwordHash);
        this.nip = nip;
        this.bookings = new ArrayList<>();
    }

    @Override
    public String getRole() {
        return ROLE;
    }

    /**
     * Lecturers are allowed to book any available slot outside scheduled courses.
     *
     * @return true when logged in
     */
    public boolean canBookAnyFreeSlot() {
        return isLoggedIn();
    }

    /**
     * Makeup classes (Mata Kuliah Pengganti) require confirmation to Bagian Akademik.
     *
     * @param isMakeupClass true if the booking is for a makeup class
     * @return true if Academic confirmation is required
     */
    public boolean requiresAcademicConfirmation(boolean isMakeupClass) {
        return isMakeupClass;
    }

    public Booking createBooking(Facility facility, LocalDateTime startTime, LocalDateTime endTime) {
        if (!isLoggedIn()) {
            throw new IllegalStateException("Dosen harus login sebelum membuat pengajuan peminjaman.");
        }
        int nextId = bookings.size() + 1;
        Booking booking = new Booking(nextId, this.id, facility, startTime, endTime);
        booking.submit();
        bookings.add(booking);
        return booking;
    }

    /**
     * Membuat dan menyimpan peminjaman dosen melalui {@link BookingService} dan {@link BookingRepository}
     * sehingga ID booking, validasi bentrok, dan persistensi terintegrasi penuh.
     */
    public Booking createBooking(BookingService bookingService, Facility facility,
                                 LocalDateTime startTime, LocalDateTime endTime) {
        if (bookingService == null) {
            throw new IllegalArgumentException("BookingService tidak boleh null.");
        }
        Booking booking = bookingService.createBooking(this, facility, startTime, endTime);
        bookings.add(booking);
        return booking;
    }

    public List<Booking> viewHistory() {
        if (!isLoggedIn()) {
            throw new IllegalStateException("Dosen harus login untuk melihat riwayat peminjaman.");
        }
        return Collections.unmodifiableList(bookings);
    }

    public List<Booking> viewHistory(BookingRepository repository) {
        if (!isLoggedIn()) {
            throw new IllegalStateException("Dosen harus login untuk melihat riwayat peminjaman.");
        }
        if (repository == null) {
            return viewHistory();
        }
        return repository.findByStudent(this.id);
    }

    public boolean cancelBooking(int bookingId) {
        if (!isLoggedIn()) {
            return false;
        }
        for (Booking booking : bookings) {
            if (booking.getId() == bookingId && booking.getStatus() == BookingStatus.PENDING) {
                booking.cancel();
                return true;
            }
        }
        return false;
    }

    /**
     * Membatalkan peminjaman dosen melalui {@link BookingService} dan {@link BookingRepository}.
     */
    public boolean cancelBooking(BookingService bookingService, int bookingId) {
        if (bookingService == null) {
            return false;
        }
        return bookingService.cancelBooking(this, bookingId);
    }

    public String getNip() {
        return nip;
    }

    public void setNip(String nip) {
        if (nip == null || nip.isBlank()) {
            throw new IllegalArgumentException("NIP dosen tidak boleh kosong.");
        }
        this.nip = nip.trim();
    }

    @Override
    public String toString() {
        return String.format("Lecturer{id=%d, name='%s', nip='%s', email='%s'}", id, name, nip, email);
    }
}
