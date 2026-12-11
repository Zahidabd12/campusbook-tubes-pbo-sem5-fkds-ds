
package com.campusbook.model;

import java.time.LocalDateTime;

/**
 * Domain model representing a campus facility.
 * Shared domain class matching the CampusBook Final Class Diagram
 * (primary owner: Asaagama Nashrul Haq).
 */
public class Facility {

    // Attributes
    private int id;
    private String name;
    private String type;
    private int capacity;
    private boolean active;
    private String description;

    // Constructor
    public Facility(int id, String name, String type,
                    int capacity, boolean active, String description) {

        if (id < 0) {
            throw new IllegalArgumentException(
                    "ID fasilitas tidak valid."
            );
        }

        this.id = id;
        setName(name);
        setType(type);
        setCapacity(capacity);
        this.active = active;
        setDescription(description);
    }

    /**
     * Checks basic facility availability and time validity.
     * Booking conflicts must be checked by the Booking module.
     */
    public boolean isAvailable(LocalDateTime start, LocalDateTime end) {
        return active
                && start != null
                && end != null
                && end.isAfter(start);
    }

    /**
     * Updates facility data.
     */
    public void updateData(String name, String type,
                           int capacity, boolean active,
                           String description) {

        setName(name);
        setType(type);
        setCapacity(capacity);
        setActive(active);
        setDescription(description);
    }

    /**
     * Displays facility details.
     */
    public String getDetails() {
        return String.format(
                "%s (%s) - Kapasitas: %d [%s]",
                name,
                type,
                capacity,
                active ? "Aktif" : "Nonaktif"
        );
    }

    // Getters
    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getType() {
        return type;
    }

    public int getCapacity() {
        return capacity;
    }

    public boolean isActive() {
        return active;
    }

    public String getDescription() {
        return description;
    }

    // Setters with validation
    public void setName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException(
                    "Nama fasilitas tidak boleh kosong."
            );
        }

        this.name = name.trim();
    }

    public void setType(String type) {
        if (type == null || type.isBlank()) {
            throw new IllegalArgumentException(
                    "Jenis fasilitas tidak boleh kosong."
            );
        }

        this.type = type.trim();
    }

    public void setCapacity(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException(
                    "Kapasitas harus lebih dari 0."
            );
        }

        this.capacity = capacity;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public void setDescription(String description) {
        this.description = description == null
                ? ""
                : description.trim();
    }
}
