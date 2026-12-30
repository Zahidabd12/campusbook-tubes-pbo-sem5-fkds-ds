package com.campusbook.service;

import com.campusbook.model.Admin;
import com.campusbook.model.Lecturer;
import com.campusbook.model.Student;
import com.campusbook.model.User;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Service responsible for user authentication, credential validation,
 * session lifecycle (login/logout), and role-based access control (RBAC).
 *
 * Supports two modes:
 * 1. Local/in-memory mode (default) — ready for standalone testing & demo.
 * 2. Remote PHP REST API mode — communicates with backend/api/auth/login.php via ApiClient.
 */
public class AuthService {
    private final Map<String, User> localUsers = new HashMap<>();
    private final ApiClient apiClient;
    private boolean useRemoteApi;

    private String pendingEmail;
    private String pendingPassword;
    private User currentUser;

    /**
     * Default constructor using local in-memory demo accounts.
     */
    public AuthService() {
        this(null, false);
    }

    /**
     * Constructor with optional remote PHP REST API client.
     *
     * @param apiClient    ApiClient pointing to the PHP backend base URL
     * @param useRemoteApi true to authenticate against PHP API, false for local accounts
     */
    public AuthService(ApiClient apiClient, boolean useRemoteApi) {
        this.apiClient = apiClient;
        this.useRemoteApi = useRemoteApi;
        seedDefaultUsers();
    }

    private void seedDefaultUsers() {
        registerLocalUser(new Student(
                1,
                "Zahid Abdullah Nur Mukhlihsin",
                "zahid@campusbook.ac.id",
                hashPassword("student123"),
                "230101001"
        ));
        registerLocalUser(new Admin(
                2,
                "Admin Kampus",
                "admin@campusbook.ac.id",
                hashPassword("admin123"),
                "198501012010011001"
        ));
        registerLocalUser(new Lecturer(
                5,
                "Dr. Adi Budi Kusuma (ABK)",
                "dosen@campusbook.ac.id",
                hashPassword("dosen123"),
                "198204152008011002"
        ));
    }

    public void registerLocalUser(User user) {
        if (user != null && user.getEmail() != null) {
            localUsers.put(user.getEmail().trim().toLowerCase(), user);
        }
    }

    /**
     * Authenticates a user using email and plain-text password.
     * Matches the Final Class Diagram signature: + login(email, password) : User
     *
     * @param email    user email
     * @param password plain-text password
     * @return authenticated User (Student or Admin), or null if authentication fails
     */
    public User login(String email, String password) {
        this.pendingEmail = email;
        this.pendingPassword = password;

        if (!validateCredentials()) {
            return null;
        }

        User authenticatedUser = useRemoteApi
                ? authenticateViaApi(email.trim().toLowerCase(), password)
                : authenticateLocally(email.trim().toLowerCase(), password);

        if (authenticatedUser != null && authenticatedUser.login()) {
            this.currentUser = authenticatedUser;
            return authenticatedUser;
        }
        return null;
    }

    /**
     * Validates the currently staged credentials (format & non-empty checks).
     * Matches the Final Class Diagram signature: + validateCredentials() : boolean
     *
     * @return true if email format and password meet minimum requirements
     */
    public boolean validateCredentials() {
        return validateCredentials(this.pendingEmail, this.pendingPassword);
    }

    /**
     * Validates provided email and password format.
     *
     * @param email    email to check
     * @param password password to check
     * @return true if valid format, false otherwise
     */
    public boolean validateCredentials(String email, String password) {
        if (email == null || email.isBlank() || password == null || password.isBlank()) {
            return false;
        }
        String trimmedEmail = email.trim();
        int atIndex = trimmedEmail.indexOf('@');
        int dotIndex = trimmedEmail.lastIndexOf('.');
        boolean validEmail = atIndex > 0 && dotIndex > atIndex + 1 && dotIndex < trimmedEmail.length() - 1;
        boolean validPassword = password.length() >= 6;
        return validEmail && validPassword;
    }

    /**
     * Logs out the specified user and clears active session state.
     * Matches the Final Class Diagram signature: + logout(User) : void
     *
     * @param user user to log out
     */
    public void logout(User user) {
        if (user == null) {
            return;
        }
        if (useRemoteApi && apiClient != null) {
            try {
                apiClient.post("/api/auth/logout.php", "{\"user_id\":" + user.getId() + "}");
            } catch (RuntimeException ignored) {
                // Keep local logout resilient even if backend is temporarily unreachable
            }
        }
        user.logout();
        if (this.currentUser == user) {
            this.currentUser = null;
        }
        this.pendingEmail = null;
        this.pendingPassword = null;
    }

    // --- Role-Based Access Control (RBAC) Helpers ---

    public boolean hasRole(User user, String expectedRole) {
        return user != null
                && user.isLoggedIn()
                && expectedRole != null
                && expectedRole.equalsIgnoreCase(user.getRole());
    }

    public boolean canAccessAdminPanel(User user) {
        return hasRole(user, Admin.ROLE) && user instanceof Admin;
    }

    public boolean canManageFacilities(User user) {
        return canAccessAdminPanel(user);
    }

    public boolean canApproveOrRejectBooking(User user) {
        return canAccessAdminPanel(user);
    }

    public boolean canCreateBooking(User user) {
        return (hasRole(user, Student.ROLE) && user instanceof Student)
                || (hasRole(user, Lecturer.ROLE) && user instanceof Lecturer);
    }

    public boolean canBookAnyFreeSlot(User user) {
        return hasRole(user, Lecturer.ROLE) && user instanceof Lecturer;
    }

    public User getCurrentUser() {
        return currentUser;
    }

    public boolean isUseRemoteApi() {
        return useRemoteApi;
    }

    public void setUseRemoteApi(boolean useRemoteApi) {
        this.useRemoteApi = useRemoteApi;
    }

    /**
     * Hashes a plain-text password using SHA-256.
     *
     * @param plainPassword raw password
     * @return lowercase hex-encoded SHA-256 hash
     */
    public static String hashPassword(String plainPassword) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] encoded = digest.digest(plainPassword.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : encoded) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm tidak tersedia.", e);
        }
    }

    // --- Private Authentication Implementations ---

    private User authenticateLocally(String normalizedEmail, String password) {
        User candidate = localUsers.get(normalizedEmail);
        if (candidate == null) {
            return null;
        }
        String inputHash = hashPassword(password);
        if (inputHash.equals(candidate.getPasswordHash())) {
            return candidate;
        }
        return null;
    }

    private User authenticateViaApi(String normalizedEmail, String password) {
        if (apiClient == null) {
            throw new IllegalStateException("ApiClient belum dikonfigurasi untuk mode remote API.");
        }
        String payload = String.format("{\"email\":\"%s\",\"password\":\"%s\"}",
                escapeJson(normalizedEmail), escapeJson(password));
        String response = apiClient.post("/api/auth/login.php", payload);
        if (response == null || !response.contains("\"success\":true")) {
            return null;
        }

        int id = extractJsonInt(response, "id", 0);
        String name = extractJsonString(response, "name");
        String email = extractJsonString(response, "email");
        String role = extractJsonString(response, "role");
        String nim = extractJsonString(response, "nim");
        String nip = extractJsonString(response, "nip");
        String passwordHash = hashPassword(password);

        if (Admin.ROLE.equalsIgnoreCase(role)) {
            return new Admin(id, name, email, passwordHash, nip);
        }
        if (Lecturer.ROLE.equalsIgnoreCase(role)) {
            return new Lecturer(id, name, email, passwordHash, nip);
        }
        return new Student(id, name, email, passwordHash, nim);
    }

    private static String escapeJson(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private static String extractJsonString(String json, String key) {
        Pattern pattern = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*\"([^\"]*)\"");
        Matcher matcher = pattern.matcher(json);
        return matcher.find() ? matcher.group(1) : "";
    }

    private static int extractJsonInt(String json, String key, int defaultValue) {
        Pattern pattern = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*(\\d+)");
        Matcher matcher = pattern.matcher(json);
        return matcher.find() ? Integer.parseInt(matcher.group(1)) : defaultValue;
    }
}
