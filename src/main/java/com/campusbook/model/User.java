package com.campusbook.model;

/**
 * Abstract base class representing a user in CampusBook.
 * Implements OOP concepts: Abstraction, Inheritance, and Encapsulation.
 */
public abstract class User {
    protected int id;
    protected String name;
    protected String email;
    protected String passwordHash;
    protected boolean loggedIn;

    public User(int id, String name, String email, String passwordHash) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.passwordHash = passwordHash;
        this.loggedIn = false;
    }

    /**
     * Marks this user session as logged in if account data is valid.
     *
     * @return true if login state is activated, false otherwise
     */
    public boolean login() {
        if (this.email == null || this.email.isBlank()
                || this.passwordHash == null || this.passwordHash.isBlank()) {
            return false;
        }
        this.loggedIn = true;
        return true;
    }

    /**
     * Ends the current user session.
     */
    public void logout() {
        this.loggedIn = false;
    }

    /**
     * Returns the role name of this user (e.g., "STUDENT", "ADMIN").
     * Must be implemented by every concrete subclass.
     *
     * @return role identifier
     */
    public abstract String getRole();

    // Encapsulation: Getters & Setters

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Nama pengguna tidak boleh kosong.");
        }
        this.name = name.trim();
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        if (email == null || !email.contains("@")) {
            throw new IllegalArgumentException("Format email tidak valid.");
        }
        this.email = email.trim().toLowerCase();
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        if (passwordHash == null || passwordHash.isBlank()) {
            throw new IllegalArgumentException("Password hash tidak boleh kosong.");
        }
        this.passwordHash = passwordHash;
    }

    public boolean isLoggedIn() {
        return loggedIn;
    }

    @Override
    public String toString() {
        return String.format("%s{id=%d, name='%s', email='%s', role='%s'}",
                getClass().getSimpleName(), id, name, email, getRole());
    }
}
