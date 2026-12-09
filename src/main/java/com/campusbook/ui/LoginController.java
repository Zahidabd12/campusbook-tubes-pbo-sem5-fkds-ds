package com.campusbook.ui;

import com.campusbook.model.User;
import com.campusbook.service.AuthService;

/**
 * Controller for the CampusBook Login screen.
 * Separates UI event logic from AuthService business logic (Separation of Concerns).
 */
public class LoginController {
    private final AuthService authService;

    public static class LoginResult {
        private final boolean success;
        private final String message;
        private final User user;

        public LoginResult(boolean success, String message, User user) {
            this.success = success;
            this.message = message;
            this.user = user;
        }

        public boolean isSuccess() {
            return success;
        }

        public String getMessage() {
            return message;
        }

        public User getUser() {
            return user;
        }
    }

    public LoginController(AuthService authService) {
        this.authService = authService;
    }

    /**
     * Handles a login attempt from the UI.
     *
     * @param email    email entered by user
     * @param password password entered by user
     * @return LoginResult containing status, feedback message, and authenticated User
     */
    public LoginResult handleLogin(String email, String password) {
        if (email == null || email.isBlank() || password == null || password.isBlank()) {
            return new LoginResult(false, "Email dan password wajib diisi.", null);
        }

        if (!authService.validateCredentials(email, password)) {
            return new LoginResult(false,
                    "Format email tidak valid atau password kurang dari 6 karakter.", null);
        }

        try {
            User user = authService.login(email, password);
            if (user == null) {
                return new LoginResult(false, "Email atau password salah.", null);
            }
            return new LoginResult(true, "Login berhasil sebagai " + user.getRole() + ".", user);
        } catch (RuntimeException ex) {
            return new LoginResult(false, "Terjadi kesalahan koneksi: " + ex.getMessage(), null);
        }
    }

    /**
     * Handles logout action for the active user.
     *
     * @param user currently logged-in user
     */
    public void handleLogout(User user) {
        authService.logout(user);
    }

    public AuthService getAuthService() {
        return authService;
    }
}
