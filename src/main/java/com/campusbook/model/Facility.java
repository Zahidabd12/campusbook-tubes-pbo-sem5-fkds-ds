package com.campusbook.model;

import java.time.LocalDateTime;

/**
 * Domain model representing a campus facility.
 * Shared domain class matching the CampusBook Final Class Diagram
 * (primary owner: Asaagama Nashrul Haq).
 */
public class Facility {
    private int id;
    private String name;
    private String type;
    private int capacity;
    private boolean active;
    private String description;

    public Facility(int id, String name, String type, int capacity, boolean active, String description) {
        this.id = id;
        this.name = name;
        this.type = type;
        this.capacity = capacity;
        this.active = active;
        this.description = description;
    }

    public boolean isAvailable(LocalDateTime start, LocalDateTime end) {
        return active && start != null && end != null && end.isAfter(start);
    }

    public void updateData() {
        // Placeholder for facility data update integration
    }

    public String getDetails() {
        return String.format("%s (%s) - Kapasitas: %d [%s]",
                name, type, capacity, active ? "Aktif" : "Nonaktif");
    }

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
}
