package com.campusbook.model;

/**
 * Concrete subclass of User representing a campus administrator.
 * Has privileges to approve/reject bookings and manage facilities.
 */
public class Admin extends User {
    public static final String ROLE = "ADMIN";

    private String nip;

    public Admin(int id, String name, String email, String passwordHash, String nip) {
        super(id, name, email, passwordHash);
        this.nip = nip;
    }

    @Override
    public String getRole() {
        return ROLE;
    }

    /**
     * Approves a booking request by ID.
     * Matches the Final Class Diagram signature: + approveBooking(id) : boolean
     *
     * @param id booking ID to approve
     * @return true if admin is authenticated and ID is valid
     */
    public boolean approveBooking(int id) {
        if (!isLoggedIn() || id <= 0) {
            return false;
        }
        // Integration hook: BookingService.approveBooking() will persist status change
        return true;
    }

    /**
     * Rejects a booking request by ID with a mandatory reason.
     * Matches the Final Class Diagram signature: + rejectBooking(id, reason) : boolean
     *
     * @param id     booking ID to reject
     * @param reason reason for rejection
     * @return true if admin is authenticated, ID is valid, and reason is provided
     */
    public boolean rejectBooking(int id, String reason) {
        if (!isLoggedIn() || id <= 0 || reason == null || reason.isBlank()) {
            return false;
        }
        // Integration hook: BookingService.rejectBooking() will persist status & reason
        return true;
    }

    /**
     * Entry point for admin facility management capability.
     * Matches the Final Class Diagram signature: + manageFacility() : void
     */
    public void manageFacility() {
        if (!isLoggedIn()) {
            throw new IllegalStateException("Admin harus login untuk mengelola fasilitas.");
        }
        // Integration hook: delegates to FacilityService in the full application
    }

    public String getNip() {
        return nip;
    }

    public void setNip(String nip) {
        if (nip == null || nip.isBlank()) {
            throw new IllegalArgumentException("NIP tidak boleh kosong.");
        }
        this.nip = nip.trim();
    }

    @Override
    public String toString() {
        return String.format("Admin{id=%d, name='%s', email='%s', nip='%s'}",
                id, name, email, nip);
    }
}
