package com.campusbook.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Concrete subclass of User representing a university student.
 * Association: Student (1) creates (0..*) Booking.
 */
public class Student extends User {
    public static final String ROLE = "STUDENT";

    private String nim;
    private final List<Booking> bookings;

    public Student(int id, String name, String email, String passwordHash, String nim) {
        super(id, name, email, passwordHash);
        this.nim = nim;
        this.bookings = new ArrayList<>();
    }

    @Override
    public String getRole() {
        return ROLE;
    }

    /**
     * Creates a default draft booking associated with this student.
     * Matches the Final Class Diagram signature: + createBooking() : Booking
     *
     * @return newly created Booking instance
     */
    public Booking createBooking() {
        LocalDateTime now = LocalDateTime.now().plusHours(1);
        return createBooking(null, now, now.plusHours(2));
    }

    /**
     * Overloaded helper to create a booking with explicit facility and time range.
     *
     * @param facility  facility being booked
     * @param startTime start date/time
     * @param endTime   end date/time
     * @return newly created Booking instance
     */
    public Booking createBooking(Facility facility, LocalDateTime startTime, LocalDateTime endTime) {
        if (!isLoggedIn()) {
            throw new IllegalStateException("Mahasiswa harus login sebelum membuat pengajuan peminjaman.");
        }
        int nextId = bookings.size() + 1;
        Booking booking = new Booking(nextId, facility, startTime, endTime);
        booking.submit();
        bookings.add(booking);
        return booking;
    }

    /**
     * Returns an unmodifiable view of this student's booking history.
     * Matches the Final Class Diagram signature: + viewHistory() : List
     *
     * @return list of bookings created by this student
     */
    public List<Booking> viewHistory() {
        if (!isLoggedIn()) {
            throw new IllegalStateException("Mahasiswa harus login untuk melihat riwayat peminjaman.");
        }
        return Collections.unmodifiableList(bookings);
    }

    /**
     * Cancels a booking owned by this student by its booking ID.
     * Matches the Final Class Diagram signature: + cancelBooking(id) : boolean
     *
     * @param id booking ID to cancel
     * @return true if found and cancelled, false otherwise
     */
    public boolean cancelBooking(int id) {
        if (!isLoggedIn()) {
            return false;
        }
        for (Booking booking : bookings) {
            if (booking.getId() == id && booking.getStatus() == BookingStatus.PENDING) {
                booking.cancel();
                return true;
            }
        }
        return false;
    }

    public String getNim() {
        return nim;
    }

    public void setNim(String nim) {
        if (nim == null || nim.isBlank()) {
            throw new IllegalArgumentException("NIM tidak boleh kosong.");
        }
        this.nim = nim.trim();
    }

    @Override
    public String toString() {
        return String.format("Student{id=%d, name='%s', email='%s', nim='%s'}",
                id, name, email, nim);
    }
}
