package com.campusbook.model;

import java.time.LocalDateTime;

/**
 * Domain model representing a facility booking request.
 * Shared domain class matching the CampusBook Final Class Diagram
 * (primary owner: Muhammad Zahir Mubasysyir).
 */
public class Booking {
    private int id;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private BookingStatus status;
    private String rejectionReason;
    private Facility facility;

    public Booking(int id, LocalDateTime startTime, LocalDateTime endTime) {
        this.id = id;
        this.startTime = startTime;
        this.endTime = endTime;
        this.status = BookingStatus.PENDING;
        this.rejectionReason = "";
    }

    public Booking(int id, Facility facility, LocalDateTime startTime, LocalDateTime endTime) {
        this(id, startTime, endTime);
        this.facility = facility;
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

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public LocalDateTime getEndTime() {
        return endTime;
    }

    public BookingStatus getStatus() {
        return status;
    }

    public String getRejectionReason() {
        return rejectionReason;
    }

    public void setRejectionReason(String rejectionReason) {
        this.rejectionReason = rejectionReason;
    }

    public Facility getFacility() {
        return facility;
    }
}
