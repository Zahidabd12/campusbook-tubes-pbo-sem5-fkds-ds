package com.campusbook.model;

import java.time.LocalDateTime;

/**
 * Domain model representing a facility booking request.
 * Shared domain class matching the CampusBook Final Class Diagram
 * (primary owner: Muhammad Zahir Mubasysyir).
 */
public class Booking {
    private int id;
    private int studentId;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private BookingStatus status;
    private String rejectionReason;
    private Facility facility;

    public Booking(int id, LocalDateTime startTime, LocalDateTime endTime) {
        this.id = id;
        this.studentId = 0;
        this.startTime = startTime;
        this.endTime = endTime;
        this.status = BookingStatus.PENDING;
        this.rejectionReason = "";
    }

    public Booking(int id, Facility facility, LocalDateTime startTime, LocalDateTime endTime) {
        this(id, startTime, endTime);
        this.facility = facility;
    }

    /**
     * Constructor tambahan (additif) yang menyertakan referensi studentId sesuai tabel bookings.
     *
     * @param id        ID peminjaman
     * @param studentId ID mahasiswa peminjam
     * @param facility  fasilitas yang dipinjam
     * @param startTime waktu mulai peminjaman
     * @param endTime   waktu selesai peminjaman
     */
    public Booking(int id, int studentId, Facility facility, LocalDateTime startTime, LocalDateTime endTime) {
        this(id, facility, startTime, endTime);
        this.studentId = studentId;
    }

    /**
     * Constructor tambahan (additif) lengkap termasuk status dan alasan penolakan,
     * digunakan saat rekonstruksi data dari repository atau respons JSON API.
     *
     * @param id              ID peminjaman
     * @param studentId       ID mahasiswa peminjam
     * @param facility        fasilitas yang dipinjam
     * @param startTime       waktu mulai peminjaman
     * @param endTime         waktu selesai peminjaman
     * @param status          status peminjaman
     * @param rejectionReason alasan penolakan (kosong jika tidak ditolak)
     */
    public Booking(int id, int studentId, Facility facility, LocalDateTime startTime,
                   LocalDateTime endTime, BookingStatus status, String rejectionReason) {
        this(id, studentId, facility, startTime, endTime);
        if (status != null) {
            this.status = status;
        }
        this.rejectionReason = (rejectionReason != null) ? rejectionReason : "";
    }

    public void submit() {
        this.status = BookingStatus.PENDING;
    }

    public void cancel() {
        if (this.status == BookingStatus.PENDING || this.status == BookingStatus.APPROVED) {
            this.status = BookingStatus.CANCELLED;
        }
    }

    public void updateStatus(BookingStatus status) {
        if (status != null) {
            this.status = status;
        }
    }

    public String getDetails() {
        String facilityName = (facility != null) ? facility.getName() : "N/A";
        return String.format("Booking #%d | Fasilitas: %s | %s s/d %s | Status: %s",
                id, facilityName, startTime, endTime, status);
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getStudentId() {
        return studentId;
    }

    public void setStudentId(int studentId) {
        this.studentId = studentId;
    }

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalDateTime startTime) {
        this.startTime = startTime;
    }

    public LocalDateTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalDateTime endTime) {
        this.endTime = endTime;
    }

    public BookingStatus getStatus() {
        return status;
    }

    public String getRejectionReason() {
        return rejectionReason;
    }

    public void setRejectionReason(String rejectionReason) {
        this.rejectionReason = (rejectionReason != null) ? rejectionReason : "";
    }

    public Facility getFacility() {
        return facility;
    }

    public void setFacility(Facility facility) {
        this.facility = facility;
    }
}
